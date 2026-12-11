"""Helpers shared by the step modules. All step parameters pass through resolve() (lesson of Onboarding run 1)."""
import json
import re
import threading
import time
import uuid

import requests

from . import auth, config as C, model as M, schemas as S
from . import journal as J

DEFAULT_REASON = "Participant asked to leave, case GA-2026-114."
FORCED_REASON = "The participant closed its business and its agent is gone, case GA-2026-117."
PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"
BACKENDS = {"main": "API_URL", "second": "SHORT_EXPIRY_API_URL", "short-expiry": "SHORT_EXPIRY_API_URL",
            "lock-test": "LOCK_TTL_API_URL", "store-down": "STORE_DOWN_API_URL"}


# ---------------------------------------------------------------------------------------- participants
def participant(ctx, name, create=False):
    if name not in ctx.participants:
        if not create:
            raise AssertionError(f"participant {name} is not set up in this scenario")
        ctx.participants[name] = M.Participant(name)
    return ctx.participants[name]


def resolve(ctx, text):
    """Replace {RID}, {P}, {P.attempt}, {P.request}, {sub:user} and \\r \\n escapes."""
    if text is None:
        return None

    def repl(m):
        key = m.group(1)
        if key == "RID":
            return ctx.rid
        if key.startswith("sub:"):
            return auth.subject(key[4:])
        if "." in key:
            pname, what = key.split(".", 1)
            p = participant(ctx, pname)
            if what == "id":
                return p.pid
            if what == "attempt":
                return last_attempt(ctx, pname)["id"]
            if what == "request":
                return ctx.notes[f"request:{pname}"]["id"]
            raise AssertionError(f"unknown placeholder {{{key}}}")
        if key in ctx.participants:
            return ctx.participants[key].pid
        if key in ctx.attempts:
            return ctx.attempts[key]["id"]
        if key in ctx.notes and isinstance(ctx.notes[key], dict) and "id" in ctx.notes[key]:
            return ctx.notes[key]["id"]
        if key in ctx.notes and isinstance(ctx.notes[key], str):
            return ctx.notes[key]
        raise AssertionError(f"unknown placeholder {{{key}}}")
    out = re.sub(r"\{([A-Za-z0-9_:.\-]+)\}", repl, text)
    return out.replace("\\r", "\r").replace("\\n", "\n")


def remove_label(ctx, p, label):
    key = f"{p.pid}:{label}"
    items = ctx.labels.pop(key, [])
    if not items:
        raise AssertionError(f"nothing to remove for {label} of {p.name}")
    for target, mid in items:
        (ctx.stubs if target == "stubs" else ctx.agents).delete([mid])


def push_for(ctx, p, mp):
    """Push mappings built for participant p; labels are stored per participant."""
    if mp.stubs:
        ctx.mapping_ids["stubs"] += ctx.stubs.add(mp.stubs)
    if mp.agents:
        ctx.mapping_ids["agents"] += ctx.agents.add(mp.agents)
    for label, items in mp.labels.items():
        ctx.labels.setdefault(f"{p.pid}:{label}", []).extend(items)


def publish_p(ctx, p):
    if p.name in ctx.published:
        return
    mp = M.build(p, ctx.rid)
    push_for(ctx, p, mp)
    ctx.published.add(p.name)


def ensure_published(ctx):
    for p in list(ctx.participants.values()):
        publish_p(ctx, p)
    if ctx.kafka_mark is None and getattr(ctx, "marks", None) is not None:
        ctx.kafka_mark = ctx.notices.mark()


def apply_agent(ctx, p, a):
    """(Re)set the Contract Manager answer of one agent, before or after publishing."""
    if p.name not in ctx.published:
        return
    key = f"{p.pid}:agent:{a.alias}"
    for target, mid in ctx.labels.pop(key, []):
        ctx.agents.delete([mid])
    mp = M.Mappings()
    M.agent_mappings(p, mp, a, ctx.rid)
    push_for(ctx, p, mp)


def apply_catalogue(ctx, p):
    if p.name not in ctx.published:
        return
    for target, mid in ctx.labels.pop(f"{p.pid}:catalogue", []):
        ctx.stubs.delete([mid])
    mp = M.Mappings()
    M.catalogue_mappings(p, mp)
    push_for(ctx, p, mp)


def require_unpublished(ctx, p, what):
    if p.name in ctx.published:
        raise AssertionError(f"'{what}' must come before the first call for {p.name} (stubs already set)")


# ------------------------------------------------------------------------------------------------- HTTP
def token_for(ctx):
    if ctx.anonymous:
        return None
    if ctx.token_override is not None:
        return ctx.token_override
    return auth.token(ctx.user)


def call(ctx, method, path, body=None, raw=None, ctype=None, accept="application/json", headers=None,
         base=None, user=None, timeout=None, store=True):
    url = (base or ctx.backend) + path
    hdrs = {}
    if accept is not None:
        hdrs["Accept"] = accept
    if user is not None:
        tok = auth.token(user)
    else:
        tok = token_for(ctx)
    if tok:
        hdrs["Authorization"] = f"Bearer {tok}"
    hdrs.update(ctx.extra_headers)
    data = None
    if raw is not None:
        data = raw if isinstance(raw, (bytes, bytearray)) else raw.encode("utf-8")
        if ctype is not None:
            hdrs["Content-Type"] = ctype
    elif body is not None:
        data = json.dumps(body).encode("utf-8")
        hdrs["Content-Type"] = ctype or "application/json"
    elif ctype is not None:
        hdrs["Content-Type"] = ctype
    if headers:
        hdrs.update(headers)
    t0 = time.time()
    try:
        resp = requests.request(method, url, data=data, headers=hdrs, timeout=timeout or C.HTTP_TIMEOUT)
    except requests.RequestException as exc:
        raise AssertionError(f"{method} {url} failed: {exc}")
    resp.elapsed_s = time.time() - t0
    if store:
        ctx.resp = resp
        try:
            ctx.body = resp.json()
        except ValueError:
            ctx.body = None
    return resp


def offboard(ctx, p, reason=DEFAULT_REASON, **kw):
    ensure_published(ctx)
    body = kw.pop("body", {"reason": reason})
    resp = call(ctx, "POST", f"/v1/participants/{p.pid}/offboardings", body=body, **kw)
    record_attempt(ctx, p, resp)
    return resp


def record_attempt(ctx, p, resp):
    try:
        body = resp.json()
    except ValueError:
        return
    if resp.status_code == 201 and isinstance(body, dict) and "result" in body:
        ctx.attempts.setdefault(p.name + "#all", {"list": []})["list"].append(body)
        ctx.attempts[f"{p.name}#last"] = body
        body["_location"] = resp.headers.get("Location")


def last_attempt(ctx, pname):
    key = f"{pname}#last"
    if key not in ctx.attempts:
        raise AssertionError(f"no attempt of {pname} answered 201 in this scenario")
    return ctx.attempts[key]


def background(ctx, fn, *args, **kw):
    box = {}

    def run():
        try:
            box["resp"] = fn(*args, **kw)
        except BaseException as exc:  # noqa: BLE001
            box["error"] = exc
    t = threading.Thread(target=run, daemon=True)
    t.start()
    ctx.threads.append(t)
    box["thread"] = t
    return box


# ------------------------------------------------------------------------------------------------ checks
def problem_check(resp, status, ptype=None):
    if resp.status_code != status:
        raise AssertionError(f"expected {status}, got {resp.status_code}: {resp.text[:400]}")
    ctype = resp.headers.get("Content-Type", "")
    assert ctype.split(";")[0].strip() == "application/problem+json", f"content type {ctype!r} is not application/problem+json"
    body = resp.json()
    assert set(body) == {"type", "title", "status", "detail", "instance"}, \
        f"problem members are {sorted(body)}, expected exactly type, title, status, detail, instance"
    assert body["status"] == status, f"problem status {body['status']} differs from HTTP status {status}"
    assert re.fullmatch(r"urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
                        body["instance"]), f"instance {body['instance']!r} is not urn:uuid:<uuid>"
    assert body["type"].startswith(PROBLEM_PREFIX), f"type {body['type']!r} does not start with {PROBLEM_PREFIX}"
    if ptype:
        assert body["type"] == PROBLEM_PREFIX + ptype, f"type is {body['type']!r}, expected {PROBLEM_PREFIX + ptype}"
    S.check("offboarding", "#/components/schemas/Problem", body, "problem answer")
    text = json.dumps(body)
    for leak in ("Exception", "\tat ", ".java:", "stackTrace", "org.springframework", "postgres:", "jdbc:",
                 "stubs:8080", "keycloak:", "backend:"):
        assert leak not in text, f"problem body leaks internal detail {leak!r}: {text[:300]}"
    return body


def events(ctx, p, since=None):
    return J.events(ctx, p, since)


def subject_of(user):
    return auth.subject(user)
