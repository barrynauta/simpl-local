import re

from . import api, auth
from .util import resolve

DEFAULT_REASON = "Participant asked to leave, case GA-2026-114."
PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"


def token_of(ctx, override=None):
    if override is not None:
        return auth.token(override)
    kind = ctx.auth[0]
    if kind == "none":
        return None
    if kind == "user":
        return auth.token(ctx.auth[1])
    return ctx.auth[1]()


def op_of(method, path):
    path = path.split("?")[0]
    m = method.upper()
    if re.search(r"/forcedOffboardingRequests/[^/]+/confirmation$", path) and m == "POST":
        return ("Offboarding", 201)
    if re.search(r"/forcedOffboardingRequests/[^/]+/cancellation$", path) and m == "POST":
        return ("ForcedOffboardingRequest", 200)
    if re.search(r"/forcedOffboardingRequests$", path):
        return ("ForcedOffboardingRequest", 201) if m == "POST" else ("ForcedOffboardingRequestList", 200) if m == "GET" else None
    if re.search(r"/offboardings/[^/]+$", path) and m == "GET":
        return ("Offboarding", 200)
    if re.search(r"/offboardings$", path) and m == "POST":
        return ("Offboarding", 201)
    return None


def sync_all(ctx):
    for p in ctx.pcs.values():
        p.sync()


def do(ctx, method, path, json_body=None, raw=None, headers=None, content_type=None, user=None, base=None, timeout=100):
    sync_all(ctx)
    path = resolve(ctx, path)
    b = base or ctx.base
    if b.endswith("/v1") and (path == "/v1" or path.startswith("/v1/") or path.startswith("/v1?")):
        path = path[3:]  # some features write the full path; the base already ends in /v1 (run 6: /v1/v1 gave 404)
    h = dict(ctx.req_headers)
    if headers:
        h.update({k: resolve(ctx, v) for k, v in headers.items()})
    a = api.send(method, (base or ctx.base) + path, token=token_of(ctx, user), json_body=json_body, raw=raw, headers=h,
                 content_type=content_type, timeout=timeout)
    ctx.answer = a
    if method.upper() != "GET" and a.headers.get("X-Correlation-Id"):
        ctx.vars["CORR_AUTO"] = a.headers.get("X-Correlation-Id")
    ctx.last_op = op_of(method, path)
    ctx.last_path = path
    if a.json and isinstance(a.json, dict):
        if ctx.last_op and ctx.last_op[0] == "Offboarding" and a.status in (200, 201):
            ctx.vars["A"] = a.json.get("id")
        if ctx.last_op and ctx.last_op[0] == "ForcedOffboardingRequest" and a.status in (200, 201) and a.json.get("id"):
            ctx.vars["R"] = a.json["id"]
    return a


def pid(ctx, pn="P"):
    return ctx.pcs[pn].id


def offboard(ctx, pn="P", reason=DEFAULT_REASON, user=None, **kw):
    return do(ctx, "POST", "/participants/%s/offboardings" % pid(ctx, pn), json_body={"reason": reason}, user=user, **kw)


def member(body, path):
    cur = body
    for part in path.split("."):
        if not isinstance(cur, dict) or part not in cur:
            return None
        cur = cur[part]
    return cur


def body_or_fail(ctx):
    a = ctx.answer
    assert a is not None, "no answer yet"
    assert isinstance(a.json, dict), "the answer has no JSON body (status %s): %s" % (a.status, a.text[:200])
    return a.json


