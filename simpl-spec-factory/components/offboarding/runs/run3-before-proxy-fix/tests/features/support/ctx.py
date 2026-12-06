"""Helpers shared by the steps: scenario context, placeholders, calls, docker."""
import json
import re
import subprocess
import time
import uuid

from . import api, auth, config, contracts, sim, wm

DEFAULT_REASON = "Participant asked to leave the data space, test run %s, case GA-2026-114."


def P(context, name):
    if name not in context.parts:
        raise AssertionError("participant %s is not defined in this scenario" % name)
    return context.parts[name]


def new_participant(context, name, status="ACTIVE"):
    p = sim.Participant(name, context.rid)
    p.status = status
    context.parts[name] = p
    return p


def resolve(context, s):
    """Every step parameter that may hold a placeholder goes through here."""
    if not isinstance(s, str):
        return s

    def rep(m):
        key = m.group(1)
        if key == "RID":
            return context.rid
        if key in context.saved:
            return context.saved[key]
        if "." in key:
            n, attr = key.split(".", 1)
            if n in context.parts:
                p = context.parts[n]
                if attr == "org":
                    return p.org
                if attr == "email":
                    return p.email
        if key in context.parts:
            return context.parts[key].id
        return m.group(0)
    return re.sub(r"\{([A-Za-z0-9_.]+)\}", rep, s).replace("\\r\\n", "\r\n")


def ensure_published(context):
    for p in context.parts.values():
        if p.dirty:
            sim.publish(p)


def reason(context):
    return DEFAULT_REASON % context.rid


def caller_kwargs(context):
    c = context.caller
    kw = {}
    if c.get("no_token"):
        kw["user"] = None
    elif c.get("token"):
        kw["token"] = c["token"]
    else:
        kw["user"] = c.get("user", "operator1")
        if c.get("client"):
            kw["client"] = c["client"]
    return kw


def do_call(context, method, path, json_body=None, **kw):
    """One call to the component. Takes neighbour counters before and after, and reads state back."""
    ensure_published(context)
    path = resolve(context, path)
    req = context.req
    args = dict(caller_kwargs(context))
    args["base"] = context.base
    args["accept"] = req.get("accept", "application/json")
    args["headers"] = dict(req.get("headers", {}))
    if req.get("correlation_id"):
        args["correlation_id"] = req["correlation_id"]
    if "raw" in req:
        args["raw_body"] = req["raw"]
        args["content_type"] = req.get("ctype", "application/json")
    elif req.get("no_body"):
        args["no_body"] = True
        if req.get("ctype"):
            args["headers"]["Content-Type"] = req["ctype"]
    elif json_body is not None or "json" in req:
        args["json_body"] = req["json"] if "json" in req else json_body
        if req.get("ctype"):
            args["content_type"] = req["ctype"]
    args.update(kw)
    for q in context.parts.values():       # journal marks: the checks look at what the last call caused
        if q.published:
            q.mark = len(sim.idp_events(q, since=False))
            q.ur_mark = len(sim.ur_events(q, since=False))
    context.counts_before = sim.snapshot_counts(context.parts)
    context.call_started = time.time()
    resp = api.call(method, path, **args)
    context.call_ended = time.time()
    context.counts_after = sim.snapshot_counts(context.parts)
    context.resp = resp
    context.last_path = path
    if resp.status == 201 and isinstance(resp.json, dict):
        j = resp.json
        if "result" in j and "checks" in j:
            context.saved["ATTEMPT"] = j["id"]
            context.attempts.append(j)
        elif j.get("state") == "PENDING" and "expiresAt" in j:
            context.saved["REQUEST"] = j["id"]
    for p in context.parts.values():
        sim.sync(p)
    context.req = {}
    return resp


def docker(*args, check=False, timeout=120):
    r = subprocess.run(["docker"] + list(args), capture_output=True, text=True, timeout=timeout)
    if check and r.returncode != 0:
        raise AssertionError("docker %s failed: %s" % (" ".join(args), r.stderr[:300]))
    return r


def wait_ready(base, timeout=120):
    end = time.time() + timeout
    import requests
    while time.time() < end:
        try:
            r = requests.get(config.MANAGEMENT_URL + "/health/readiness", timeout=3)
            if r.status_code == 200:
                return True
        except Exception:
            pass
        time.sleep(2)
    raise AssertionError("backend not ready again within %ss" % timeout)


def parse_ts(s):
    from datetime import datetime
    return datetime.fromisoformat(s.replace("Z", "+00:00"))
