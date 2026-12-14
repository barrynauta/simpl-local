"""Shared helpers of the step library. No step definitions here."""
import json
import re
import threading
import time
import uuid

from lib import api, contracts, infra, wire, world

REASON = "Participant asked to leave, case GA-2026-114."
PROBLEM = "urn:problem-type:simpl:offboarding:"
UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


def names(text):
    return [n.strip() for n in text.split(",") if n.strip()]


def part(context, name):
    assert name in context.parts, "participant %s was not set up by this scenario" % name
    return context.parts[name]


def new_participant(context, name, provider=False, agent=True, credential=None, user=True):
    p = world.Participant(name, context.rid)
    if provider:
        p.roles = ["PROVIDER", "CONSUMER"]
    p.since = wire.stubs.mark()
    p.dirty = True
    p.extras = []
    if agent:
        p.add_agent("a")
    elif credential:
        p.add_credential("a", credential)
    if user:
        p.add_user("U1")
    context.parts[name] = p
    return p


def change(context, p):
    """Call before changing the model: keeps what the service changed, then re-installs before the next call."""
    if p.installed and not p.dirty:
        p.sync()
        p.since = wire.stubs.mark()
    p.dirty = True
    return p


def ensure(context):
    for p in context.parts.values():
        if p.dirty:
            p.install()
            for server, mapping in p.extras:
                copy = json.loads(json.dumps(mapping))
                copy["scenarioName"] = "%s-g%d" % (copy["scenarioName"], p.generation)
                server.add(copy, p.owner)
            p.dirty = False


def pid(context, token):
    """P, Q to the participant id; RAND to a fresh UUID; a noted attempt name to its id."""
    if token in context.parts:
        return context.parts[token].id
    if token == "RAND":
        return str(uuid.uuid4())
    if token in context.notes:
        return context.notes[token][1]["id"]
    return token


def resolve(context, path):
    return re.sub(r"\{(\w+)\}", lambda m: pid(context, m.group(1)), path)


def call(context, method, path, user="__me__", **kw):
    ensure(context)
    if user == "__me__":
        user = context.me
    kw.setdefault("base", context.base)
    r = api.call(method, path, user=user, **kw)
    r.user = user
    context.resp = r
    context.calls.append(r)
    return r


def off_path(p):
    return "/participants/%s/offboardings" % p.id


def forced_path(p, rid=None, action=None):
    path = "/participants/%s/forcedOffboardingRequests" % p.id
    if rid:
        path += "/%s/%s" % (rid, action)
    return path


def remember(context, p, r):
    """Check an attempt answer against the contract and keep it."""
    if r.status_code in (200, 201):
        body = contracts.check_attempt(r.json())
        context.attempts.setdefault(p.name, []).append(body)
    return r


def off_board(context, p, user="__me__", reason=REASON, **kw):
    if "raw" not in kw and "body" not in kw and not kw.pop("nobody", False):
        kw["body"] = {"reason": reason}
    return remember(context, p, call(context, "POST", off_path(p), user=user, **kw))


def background(context, fn):
    ensure(context)
    box = {}

    def run():
        try:
            box["resp"] = fn()
        except Exception as e:  # a killed instance closes the connection
            box["error"] = e

    thread = threading.Thread(target=run, daemon=True)
    thread.start()
    context.background = (thread, box)


def join(context):
    thread, box = context.background
    thread.join(150)
    assert not thread.is_alive(), "the background call did not answer"
    assert "resp" in box, "the background call failed: %r" % box.get("error")
    context.resp = box["resp"]
    context.calls.append(context.resp)
    return context.resp


def poll(fn, seconds=2.0, step=0.2):
    """Return fn() as soon as it is truthy, else its last value after the time."""
    end = time.time() + seconds
    while True:
        value = fn()
        if value or time.time() > end:
            return value
        time.sleep(step)


# ---- the stub journals, always read by participant ----

def keys_of(p):
    return ([p.id] + [c.id for c in p.credentials.values()] + [c.id for c in p.bulk]
            + [u.id for u in p.users.values()])


def calls_of(context, p):
    """Requests to the neighbour stubs that concern P, since the scenario's mark, oldest first."""
    keys = keys_of(p)
    return [e for e in wire.stubs.events(context.mark_stubs)
            if any(k in e["url"] or k in (e["body"] or "") for k in keys)]


def agent_calls(context, p, agent=None):
    hosts = [p.agents[agent].host] if agent else [a.host for a in p.agents.values()]
    return [e for e in wire.agents.events(context.mark_agents)
            if e["headers"].get("host", "").split(":")[0] in hosts]


def path_of(e):
    return e["url"].split("?")[0]


def body_of(e):
    try:
        return json.loads(e["body"])
    except (ValueError, TypeError):
        return {}


def writes(context, p):
    return [e for e in calls_of(context, p) if e["method"] in ("PUT", "PATCH", "POST", "DELETE")]


def patches(context, p, status=None):
    found = [e for e in calls_of(context, p)
             if e["method"] == "PATCH" and path_of(e).startswith(world.IDP + "/credentials/")]
    return [e for e in found if status is None or body_of(e).get("status") == status]


def status_puts(context, p, status=None):
    url = "%s/participants/%s/status" % (world.IDP, p.id)
    found = [e for e in calls_of(context, p) if e["method"] == "PUT" and path_of(e) == url]
    return [e for e in found if status is None or body_of(e).get("status") == status]


def user_calls(context, p, method=None):
    found = [e for e in calls_of(context, p) if path_of(e).startswith("/usersroles/")]
    return [e for e in found if method is None or e["method"] == method]


def neighbour_call(p, what):
    """(method, path, PATCH status) of one neighbour call of P, by the name a scenario uses for it."""
    base = "%s/participants/%s" % (world.IDP, p.id)
    cred = "%s/credentials/%s" % (world.IDP, p.credentials["a"].id)
    return {"the credential suspension": ("PATCH", cred, "SUSPENDED"),
            "the credential revocation": ("PATCH", cred, "REVOKED"),
            "the account update": ("PUT", "/usersroles/users/" + p.users["U1"].id, None),
            "the Onboarding read": ("GET", "/onboarding/v1/participants/%s/tier1Users" % p.id, None),
            "the participant read": ("GET", base, None),
            "the credential list": ("GET", base + "/credentials", None),
            "the credential read": ("GET", cred, None)}[what]


def credential_names(p, events):
    by_id = {c.id: n for n, c in p.credentials.items()}
    return sorted({by_id.get(path_of(e).rsplit("/", 1)[1], path_of(e)) for e in events})


def bearer(e):
    value = e["headers"].get("authorization", "")
    return value[7:] if value.lower().startswith("bearer ") else None


def token_claims(e):
    assert bearer(e), "no bearer token on %s %s" % (e["method"], e["url"])
    return api.claims(bearer(e))


# ---- problem answers, attempts, logs, messages ----

def check_problem(context, r, status, kind=None):
    assert r.status_code == status, "expected %s, got %s: %s" % (status, r.status_code, r.text[:600])
    content = r.headers.get("Content-Type", "")
    assert content.startswith("application/problem+json"), "content type %r: %s" % (content, r.text[:300])
    body = r.json()
    assert set(body) == {"type", "title", "status", "detail", "instance"}, "problem members %s" % sorted(body)
    assert body["status"] == status, body
    assert body["type"].startswith(PROBLEM), body["type"]
    if kind:
        assert body["type"] == PROBLEM + kind, "problem type %s, expected %s" % (body["type"], kind)
    assert body["instance"].startswith("urn:uuid:"), body["instance"]
    assert not re.search(r"\bat [\w$.]+\(\w+\.java:\d+\)|Exception:", r.text), "stack trace in %s" % r.text[:400]


def answer(context):
    assert context.resp is not None, "no call was made yet"
    return context.resp.json()


def records(context, p):
    return infra.records(context.log_since, p.id)


def record_ids(context, p):
    return {json.dumps(r.get("id")) for r in records(context, p)}


def flat(value):
    if isinstance(value, dict):
        for v in value.values():
            yield from flat(v)
    elif isinstance(value, list):
        for v in value:
            yield from flat(v)
    else:
        yield value


def log_lines_with(context, needles, status):
    return [line for obj, line in infra.json_logs(context.log_since, ("backend", "locktest"))
            if all(n in line for n in needles) and any(str(v) == str(status) for v in flat(obj))]


def log_line_with(context, needles, status):
    found = log_lines_with(context, needles, status)
    return found[0] if found else None


def keyed(value, key):
    """Every value found under this key, at any depth."""
    if isinstance(value, dict):
        for k, v in value.items():
            if k == key:
                yield v
            yield from keyed(v, key)
    elif isinstance(value, list):
        for v in value:
            yield from keyed(v, key)


def messages(context, p, count=1, seconds=30):
    return context.kafka.wait(p, count, seconds)
