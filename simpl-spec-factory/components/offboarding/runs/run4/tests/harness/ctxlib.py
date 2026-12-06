"""Helpers shared by the step modules (behave loads step files without a package, so they live here)."""
import json
import re
import time
import uuid

from . import api, config, contracts, tokens, world as W


# ---------------------------------------------------------------------------------------------- helpers
def resolve(ctx, text):
    """Every step parameter goes through here before it is sent or compared (lesson of run 1)."""
    if text is None:
        return text
    v = dict(ctx.vars)
    for name, p in ctx.parts.items():
        v[name] = p.pid
    v["RID"] = ctx.world.rid
    v["NEWUUID"] = str(uuid.uuid4())
    out = text
    for key in sorted(v, key=len, reverse=True):
        out = out.replace("{%s}" % key, str(v[key]))
    return out


def part(ctx, name="P"):
    return ctx.parts[name]


def publish_all(ctx):
    for p in ctx.parts.values():
        if not p.published:
            ctx.world.publish(p)


def current_token(ctx):
    mode = ctx.token_mode
    if mode[0] == "none":
        return None
    if mode[0] == "raw":
        return mode[1]
    if mode[0] == "client":
        return tokens.fetch(mode[1], client=mode[2], token_url=mode[3], use_cache=False)
    return tokens.fetch(mode[1])


def mark(ctx):
    ctx.world.mark()


def send(ctx, method, path, body=None, json_body=None, content_type=None, base=None, headers=None, timeout=None, token=...):
    publish_all(ctx)
    h = dict(ctx.extra_headers)
    if headers:
        h.update(headers)
    tok = current_token(ctx) if token is ... else token
    ctx.t0 = time.time()
    resp = api.send(method, resolve(ctx, path), token=tok, headers=h, body=body, json_body=json_body,
                    content_type=content_type, base=base or ctx.base, timeout=timeout)
    ctx.resp = resp
    return resp


def valid_reason(ctx=None):
    return "Participant asked to leave the data space, case GA-2026-114 (%s)." % (ctx.world.rid[:6] if ctx else "x")


def store_attempt(ctx, resp):
    if resp.status_code in (200, 201) and "application/json" in resp.headers.get("Content-Type", ""):
        b = resp.json()
        if isinstance(b, dict) and "result" in b:
            ctx.attempt = b
            ctx.attempts.append(b)
            ctx.vars["A"] = b["id"]
            ctx.vars["A%d" % len(ctx.attempts)] = b["id"]


def offboard(ctx, name="P", reason=None, user=None, base=None, mark_journal=True, timeout=None):
    p = part(ctx, name)
    publish_all(ctx)
    if mark_journal:
        mark(ctx)
    saved = ctx.token_mode
    if user:
        ctx.token_mode = ("user", user)
    try:
        resp = send(ctx, "POST", "/v1/participants/%s/offboardings" % p.pid,
                    json_body={"reason": reason if reason is not None else valid_reason(ctx)}, base=base, timeout=timeout)
    finally:
        ctx.token_mode = saved
    store_attempt(ctx, resp)
    return resp


def attempt(ctx):
    """The last recorded attempt, validated against the contract."""
    assert ctx.attempt is not None, "no attempt body yet; last response: %s %s" % (
        ctx.resp.status_code if ctx.resp is not None else None, (ctx.resp.text[:200] if ctx.resp is not None else ""))
    contracts.validate("offboarding", "Offboarding", ctx.attempt)
    for c in ctx.attempt["checks"]:
        assert ("activeCount" in c) == (c["outcome"] == "FAILED"), "activeCount present exactly when FAILED: %s" % c
        if "activeCount" in c:
            assert c["activeCount"] >= 1
    assert ctx.attempt["requestedAt"] <= ctx.attempt["finishedAt"], "requestedAt is later than finishedAt"
    return ctx.attempt


