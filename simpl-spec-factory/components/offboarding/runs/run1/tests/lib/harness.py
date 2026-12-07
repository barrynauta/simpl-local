"""Helpers shared by the step modules: placeholders, participants, stub sync, API calls, journal filters."""
import json
import re
import threading
import time
import uuid

import requests

from . import config, stubs, tokens

PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"
DEFAULT_REASON = "Participant asked to leave, case GA-{RID}."


# ---- placeholders ------------------------------------------------------------------------------------------------
def resolve(context, text):
    """Every step parameter passes through here before it is sent or compared (lesson of Onboarding run 1)."""
    if text is None:
        return None
    text = text.replace("{RID}", context.rid)
    for alias, spec in context.participants.items():
        text = text.replace("{" + alias + "}", spec.id)
    for alias, uid in context.users.items():
        text = text.replace("{" + alias + "}", uid)
    return text


def user_id(context, alias):
    """Tier 1 user id for an alias such as U1 (a UUID, new per scenario)."""
    if alias not in context.users:
        context.users[alias] = str(uuid.uuid4())
    return context.users[alias]


def user_name(user):
    return config.USER_ALIASES.get(user, user)


# ---- participants and stubs --------------------------------------------------------------------------------------
def participant(context, alias):
    if alias not in context.participants:
        context.participants[alias] = stubs.ParticipantSpec(alias)
    context.dirty.add(alias)
    return context.participants[alias]


def pid(context, alias):
    return context.participants[alias].id


def agent_cred(context):
    return stubs.agent_credential_id(context.agents_wm)


STATUSES = ("VALID", "SUSPENDED", "REVOKED", "EXPIRED")


def add_agent(context, spec, host, status, own=True):
    """Adds an agent; a real agent host gets the credentialId of the agents' server certificate (D104), unless own
    is False (a certificate that is not one of the participant's credentials)."""
    real = host in stubs.REAL_AGENTS
    # Only an agent that is asked (latest credential VALID) needs the certificate's credentialId; the others get
    # their own id, so one credential never sits in two status lists.
    cid = agent_cred(context) if (real and own and status == "VALID") else stubs.random_credential_id()
    spec.agents = [a for a in spec.agents if a.host != host] + [stubs.AgentSpec(host, status, cid)]
    if cid not in spec.credentials[status]:
        spec.credentials[status].insert(0, cid)
    return cid


def set_agent(context, host, answers):
    context.agent_answers[host] = answers if isinstance(answers, list) else [answers]
    context.dirty.add("@agent:" + host)


def sync(context):
    """Installs the stub answers that changed since the last call."""
    for key in sorted(context.dirty):
        if key.startswith("@agent:"):
            host = key[7:]
            for mid in context.agent_mapping_ids.get(host, []):
                context.agents_wm.remove(mid)
            context.agent_mapping_ids[host] = stubs.install_agent(context.agents_wm, host, context.agent_answers[host])
        else:
            spec = context.participants[key]
            if spec.installs and not spec.status_pinned:
                spec.status = status_set_by_service(context, key) or spec.status
            spec.status_pinned = False
            spec.install(context.stubs_wm)
            for a in spec.agents:   # an agent without an answer set answers 404 (D108)
                if a.host in stubs.REAL_AGENTS and a.host not in context.agent_answers:
                    set_agent(context, a.host, "none")
                    context.agent_mapping_ids[a.host] = stubs.install_agent(context.agents_wm, a.host, ["none"])
    context.dirty = set()


def status_set_by_service(context, alias):
    """The last status the Offboarding service set successfully for a participant (D103: the stub follows it)."""
    puts = [c for c in status_puts(context, alias, since=context.scenario_started) if c.status == 200]
    return (puts[-1].json() or {}).get("status") if puts else None


# ---- API calls ---------------------------------------------------------------------------------------------------
def url(context, path, base=None):
    return (base or context.base_url) + config.API_BASE_PATH + path


def headers_for(context, user=None, token="user", accept="application/json, application/problem+json",
                content_type="application/json"):
    h = {}
    if accept is not None:
        h["Accept"] = accept
    if content_type is not None:
        h["Content-Type"] = content_type
    if token == "user":
        h["Authorization"] = "Bearer " + tokens.get_token(user or context.user)
    elif token not in (None, "none"):
        h["Authorization"] = "Bearer " + token
    return h


def call(context, method, path, body=None, raw=None, base=None, **hkw):
    sync(context)
    h = headers_for(context, **hkw)
    data = None
    if raw is not None:
        data = raw if isinstance(raw, (bytes, str)) else json.dumps(raw)
    elif body is not None:
        data = json.dumps(body)
    context.sent_at = time.time()
    try:
        resp = requests.request(method, url(context, path, base), headers=h, data=data, timeout=config.HTTP_TIMEOUT)
    except requests.RequestException as exc:
        raise AssertionError(f"{method} {path}: no answer ({exc})")
    context.resp_elapsed = time.time() - context.sent_at
    context.resp = resp
    remember(context, resp)
    return resp


def remember(context, resp):
    try:
        body = resp.json()
    except ValueError:
        return
    if isinstance(body, dict) and "result" in body and "id" in body:
        context.attempts["last"] = body
    if isinstance(body, dict) and "state" in body and "basedOnOffboardingId" in body:
        context.requests["last"] = body


def offboard(context, alias, reason=None, user=None, base=None, **kw):
    reason = resolve(context, reason if reason is not None else DEFAULT_REASON)
    return call(context, "POST", f"/participants/{pid(context, alias)}/offboardings", body={"reason": reason},
                user=user, base=base, **kw)


def background_offboard(context, alias, name, user=None, base=None):
    sync(context)
    h = headers_for(context, user=user)
    reason = resolve(context, DEFAULT_REASON)
    target = url(context, f"/participants/{pid(context, alias)}/offboardings", base)
    box = {"sent": time.time()}

    def run():
        try:
            r = requests.post(target, headers=h, data=json.dumps({"reason": reason}), timeout=config.HTTP_TIMEOUT)
            box["resp"] = r
        except requests.RequestException as exc:
            box["error"] = exc
        box["done"] = time.time()

    t = threading.Thread(target=run, daemon=True)
    t.box = box
    t.start()
    context.background[name] = t
    return t


def body(context):
    try:
        return context.resp.json()
    except ValueError:
        raise AssertionError(f"answer {context.resp.status_code} has no JSON body: {context.resp.text[:300]}")


def check_problem(resp, status, short_type, prefix=PROBLEM_PREFIX):
    """Status, content type and the exact problem members (OFFB-3/AC8, OFFB-11/AC17, BLG-err-problem)."""
    assert resp.status_code == status, f"expected {status}, got {resp.status_code}: {resp.text[:400]}"
    ctype = resp.headers.get("Content-Type", "")
    assert ctype.split(";")[0].strip() == "application/problem+json", f"content type {ctype!r}"
    p = resp.json()
    assert set(p.keys()) == {"type", "title", "status", "detail", "instance"}, f"members {sorted(p.keys())}"
    if short_type:
        assert p["type"] == prefix + short_type, f"type {p['type']}"
    else:
        assert p["type"].startswith(prefix), f"type {p['type']}"
    assert p["status"] == status, f"problem status {p['status']}"
    assert re.fullmatch(r"urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
                        p["instance"]), f"instance {p['instance']}"
    text = json.dumps(p)
    for leak in ("Exception", "\tat ", ".java:", "org.springframework", "stackTrace", ":5432",
                 "postgres", "wiremock", "stubs:", "backend-1"):
        assert leak not in text, f"problem leaks {leak!r}: {text[:300]}"
    return p


# ---- journal -----------------------------------------------------------------------------------------------------
def mark(context):
    """Starts the journal window of the checks that follow. Waits a moment first so that the last calls of the
    setup attempt or probe (logged a few milliseconds before this step) fall before the mark and are never counted."""
    time.sleep(0.15)
    context.started = time.time()


def stub_calls(context, since=None):
    return context.stubs_wm.requests_since(since or context.started)


def agent_calls(context, host=None, since=None):
    calls = [c for c in context.agents_wm.requests_since(since or context.started)
             if c.path == config.CONTRACT_PATH or c.path.endswith("/activeContractSummary")]
    if host:
        calls = [c for c in calls if c.host == host]
    return calls


def idp_calls(context, alias, since=None):
    spec = context.participants[alias]
    cids = set(spec.all_credential_ids())
    out = []
    for c in stub_calls(context, since):
        if not c.path.startswith(config.IDP_PATH):
            continue
        if spec.id in c.path:
            out.append(c)
        elif "/credentials/" in c.path and c.path.rsplit("/", 1)[-1] in cids:
            out.append(c)
    return out


def status_puts(context, alias, since=None):
    return [c for c in idp_calls(context, alias, since) if c.method == "PUT" and c.path.endswith("/status")]


def credential_patches(context, alias, target=None, since=None):
    out = []
    for c in idp_calls(context, alias, since):
        if c.method == "PATCH" and "/credentials/" in c.path:
            b = c.json() or {}
            if target is None or b.get("status") == target:
                out.append(c)
    return out


def catalogue_calls(context, alias, since=None):
    p = context.participants[alias].id
    return [c for c in stub_calls(context, since) if c.path.startswith(config.CATALOGUE_PATH) and p in c.path]


def onboarding_calls(context, alias, since=None):
    p = context.participants[alias].id
    return [c for c in stub_calls(context, since) if c.path.startswith(config.ONBOARDING_PATH) and p in c.path]


def usersroles_calls(context, since=None):
    return [c for c in stub_calls(context, since) if c.path.startswith(config.USERSROLES_PATH)]


def user_calls(context, uid, method=None, since=None):
    return [c for c in usersroles_calls(context, since) if c.path.endswith("/users/" + uid)
            and (method is None or c.method == method)]


def wait_for(predicate, timeout, interval=0.5):
    end = time.time() + timeout
    while True:
        v = predicate()
        if v or time.time() > end:
            return v
        time.sleep(interval)
