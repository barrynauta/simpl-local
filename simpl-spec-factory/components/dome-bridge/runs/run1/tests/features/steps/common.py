"""Shared assertions and request building."""
import re
import threading
import time

from behave import use_step_matcher

import config
import api
import flows
from api import call, etag

use_step_matcher("re")


def assert_problem(r, status, name=None):
    assert r.status == status, f"expected {status}, got {r!r}"
    ctype = r.headers.get("Content-Type", "")
    assert ctype.startswith("application/problem+json"), f"not a problem body: {ctype} {r!r}"
    p = r.json
    assert isinstance(p, dict), f"problem body is not an object: {r!r}"
    defaults = {400: "badRequest", 401: "unauthorized", 403: "forbidden", 404: "notFound"}
    name = name or defaults.get(status)
    if name:
        assert p.get("type") == config.PROBLEM + name, f"expected type {name}: {r!r}"
    else:
        assert str(p.get("type", "")).startswith(config.PROBLEM), f"unexpected type: {r!r}"
    assert p.get("status") == status and p.get("title"), f"status or title missing: {r!r}"
    if status >= 500:
        for leak in ("Exception", "org.springframework", "java.", "\tat ", "SQL", "jdbc"):
            assert leak not in r.text, f"internal detail in the problem: {r!r}"


def invalid_names(r):
    return [str(p.get("name", "")) for p in (r.json or {}).get("invalidParams") or []]


def assert_invalid(r, field):
    assert_problem(r, 400, "badRequest") if r.status != 422 else assert_problem(r, 422, "mappingFailed")
    names = invalid_names(r)
    assert any(n == field or n.split(".")[-1].split("/")[-1].split("[")[0] == field or field in n for n in names), \
        f"invalidParams does not name {field}: {r!r}"


def actor_for(context, path):
    a = context.s.actor
    if a == "anonymous":
        return None
    if a:
        return a
    if path.startswith("/searches") or path.startswith("/searchScope"):
        return "qma"
    return "publisher" if path.startswith("/offerings") else "fm"


def start_deactivating(context):
    """GIVEN 'the onboarding has state DEACTIVATING': a withdrawal that takes a while keeps it there."""
    s, w = context.s, context.world
    flows.ensure_state(w, "CONNECTED")
    sid = s.sid("svc-slow")
    flows.published(w, sid)
    w.dome.add("retire", delay=flows.HOLD, times=1, sid=sid)
    for name, other in list(s.names.items()):
        if name != "svc-slow" and flows.offering_state(other) in ("PUBLISHED", "FAILED"):
            s.holds[name] = w.dome.add("retire", delay=flows.HOLD, times=1, sid=other)
    flows.expect(call("POST", "/onboarding/deactivation", if_match=flows.onb_etag()), 202, "deactivate")
    assert flows.state() == "DEACTIVATING", f"setup: not DEACTIVATING but {flows.state()}"
    s.data["touched_onboarding"] = True


def onboarding_version():
    r = flows.onboarding()
    return r.json["version"] if r.status == 200 else None


def before_request(context):
    s = context.s
    if s.deactivating:
        start_deactivating(context)
        s.deactivating = False
    if s.declared_version is not None and s.base_version is None:
        s.base_version = onboarding_version() - s.declared_version
    s.data["snapshot"] = flows.onboarding().json if context.world.dome else None
    s.mark = context.world.dome.journal.mark()


def if_match_from(context, tail, path):
    s = context.s
    if "without If-Match" in tail:
        return None
    m = re.search(r'If-Match "(\d+)"', tail)
    if m:
        n = int(m.group(1))
        if path.startswith("/onboarding") and s.base_version is not None:
            n += s.base_version
        return etag(n)
    if "current If-Match" in tail:
        if path.startswith("/discoveryConfiguration"):
            r = flows.discovery()
            return r.headers.get("ETag") or etag(1)
        return flows.onb_etag()
    return None


def body_for(context, method, path, tail):
    s = context.s
    if "with an empty body" in tail:
        return {}
    word = lambda key, pattern=r"(\S+?)": (re.search(rf"\b{key} {pattern}(?:,| and | without |$)", tail) or [None, None])[1]

    if path == "/discoveryConfiguration" and method == "PUT":
        env = word("environment") or "sandbox"
        return {"environment": map_env(context, env)}
    if path == "/onboarding" and method == "POST":
        body = {"environment": word("environment"), "displayName": "Energy Data Space",
                "contactEmail": "support@energy-space.example"}
        m = re.search(r"displayName (?!of)(.+?) and (?:contactEmail|no )", tail)
        if m:
            body["displayName"] = m.group(1)
        if "displayName of 201 characters" in tail:
            body["displayName"] = "n" * 201
        if "contactEmail not-an-address" in tail:
            body["contactEmail"] = "not-an-address"
        if "no contactEmail" in tail:
            del body["contactEmail"]
        return body
    if path == "/onboarding/decision":
        body = {"decision": word("decision")}
        m = re.search(r"\bnote (.+?) and If-Match", tail)
        if m:
            body["note"] = m.group(1)
        return body
    if path == "/onboarding/profileDecision":
        return {"decision": word("decision")}
    if path == "/onboarding/correction":
        if "message of 4001 characters" in tail:
            return {"message": "m" * 4001}
        if "document reference doc-1" in tail:
            return {"message": "Please see the document", "documentRefs": ["doc-1"]}
        return {"message": re.search(r"message (.+)$", tail).group(1)}
    if path == "/onboarding/publicationConnection":
        name = word("credentialsSecretRef")
        if name != "missing-secret" and name not in s.secrets:
            flows.give_secret(context.world, name)
        if name == "missing-secret":
            api.delete_secret(name)
        return {"credentialsSecretRef": name}
    if path == "/onboarding/profile":
        m = re.search(r"displayName (.+?) (?:and|without)", tail)
        if m:
            return {"displayName": m.group(1)}
        return {"contactEmail": word("contactEmail")}
    if path == "/searches":
        body = {}
        m = re.search(r"with text (?!of)([\w-]+)", tail)
        if m:
            body["text"] = m.group(1)
        if "a text of 501 characters" in tail:
            body["text"] = "t" * 501
        for key in ("size", "page"):
            m = re.search(rf"\b{key} (-?\d+)", tail)
            if m:
                body[key] = int(m.group(1))
        if "a filter on colour" in tail:
            body["filters"] = {"colour": "blue"}
        if "filter category equal to AI" in tail:
            body["filters"] = {"category": "AI"}
        return body
    if path == "/offerings" or path.startswith("/offerings/"):
        return offering_body(context, method, path, tail)
    return None


def offering_body(context, method, path, tail):
    s = context.s
    m = re.search(r"\bfor (svc-\d+)|aiServiceId (svc-\d+)", tail)
    name = (m.group(1) or m.group(2)) if m else None
    if path.startswith("/offerings/"):
        sid = path.split("/")[-1]
    else:
        sid = s.sid(name or "svc-1")
    m = re.search(r"(?:aiServiceVersion|version) (\d+\.\d+)", tail)
    version = m.group(1) if m else "1.0"
    body = {"aiServiceVersion": version, "description": flows.description(sid, version)}
    if "description of 1" in tail:
        pass
    if "no description" in tail:
        del body["description"]
    if "without provider" in tail:
        del body["description"]["provider"]
    if method == "POST":
        body["aiServiceId"] = sid
        if "no aiServiceId" in tail:
            del body["aiServiceId"]
        if "an aiServiceId of 201 characters" in tail:
            body["aiServiceId"] = "a" * 201
    s.data["sid"] = sid
    return body


def map_env(context, env):
    """'production' is not declared in the test stack; the second declared environment stands in."""
    if env != "production":
        return env
    declared = flows.environments()
    if "production" in declared:
        return env
    others = [n for n in declared if n != "sandbox"]
    assert others, "the deployment declares only one environment"
    return others[0]


def resolve_path(context, path):
    path = path.replace("/domeBridge/v1", "", 1)
    m = re.match(r"^/offerings/(svc-\d+)$", path)
    if m:
        path = f"/offerings/{context.s.sid(m.group(1))}"
    return path


def send(context, method, path, tail, user=None):
    s = context.s
    path = resolve_path(context, path)
    before_request(context)
    body = body_for(context, method, path, tail) if method in ("POST", "PUT", "PATCH") else None
    if path == "/onboarding/deactivation" or path == "/onboarding/withdrawal":
        body = None
    s.data["last"] = (method, path, body, tail)
    started = time.time()
    s.r = call(method, path, user=user or actor_for(context, path), body=body,
               if_match=if_match_from(context, tail, path))
    s.data["elapsed"] = time.time() - started
    s.data["sent"] = started
    if path.startswith("/onboarding"):
        s.data["touched_onboarding"] = True
    if path.startswith("/offerings/"):
        s.data["sid"] = path.split("/")[-1]
    return s.r


def parallel(*thunks):
    out = [None] * len(thunks)
    barrier = threading.Barrier(len(thunks))

    def run(i, f):
        barrier.wait()
        out[i] = f()
    threads = [threading.Thread(target=run, args=(i, f)) for i, f in enumerate(thunks)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(60)
    return out


def dome_calls(context, op=None, sid=None, wait=0):
    if wait:
        time.sleep(wait)
    return context.world.dome.journal.since(context.s.mark, op, sid)


def current_offering(context, name):
    return flows.offering(context.s.sid(name))
