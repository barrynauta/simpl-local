"""Shared helpers of the step definitions."""
import json
import re
import threading
import time
import uuid

import requests
import yaml
from pathlib import Path

from lib import config, tokens, world
from lib.world import Participant

ROOT = Path(__file__).resolve().parent.parent
PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"
UUID_RE = r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
DEFAULT_REASON = "Participant asked to leave the data space, case GA-2026-114."
FORCE_REASON = "The participant closed its business and its agent is gone; contracts ended, confirmed by letter."
LEAKS = ["Exception", "\tat ", "org.springframework", "java.lang", "jdbc:", "postgres:5432", "stubs:8080",
         "keycloak:8180", "SQLException"]

_schema = None


def resolve(context, text):
    """Replace {RID}, {P}, {Q} and the like. Every value that may hold a placeholder passes here."""
    if text is None:
        return text
    text = text.replace("{RID}", context.rid)
    for key, p in context.participants.items():
        text = text.replace("{" + key + "}", p.id)
    return text


def participant(context, name):
    assert name in context.participants, f"participant {name} was not set up in this scenario"
    return context.participants[name]


def new_participant(context, name):
    p = Participant(name, context.owner)
    context.participants[name] = p
    return p


def consumer_that_passes(context, name):
    p = new_participant(context, name)
    p.add_agent("a")
    p.apply()
    return p


def api(context):
    return context.api_url


def call(context, method, path, user=None, token="__user__", headers=None, data=None, json_body="__none__",
         base=None, timeout=100, keep=True):
    """One call to the Offboarding API. path is relative to the base, which already ends in /v1."""
    headers = dict(headers or {})
    user = user or context.user
    if token == "__user__":
        token = tokens.token(user)
    if token:
        headers.setdefault("Authorization", "Bearer " + token)
    correlation = headers.get("X-Correlation-Id")
    if correlation is None:
        correlation = f"corr-{context.rid}-{uuid.uuid4().hex[:10]}"
        headers["X-Correlation-Id"] = correlation
    if json_body != "__none__":
        data = json.dumps(json_body)
        headers.setdefault("Content-Type", "application/json")
    if isinstance(data, str):
        data = data.encode("utf-8")
    started = time.time()
    r = requests.request(method, (base or api(context)) + path, headers=headers, data=data, timeout=timeout,
                         allow_redirects=False)
    r.elapsed_seconds = time.time() - started
    r.correlation_id = correlation
    r.started = started
    if keep:
        context.resp = r
        context.user_of_resp = user
        context.responses.append(r)
    return r


def sync(context):
    time.sleep(0.2)
    for p in context.participants.values():
        p.sync()


def offboard(context, name, user=None, reason=DEFAULT_REASON, **kw):
    pid = participant(context, name).id if name in context.participants else name
    r = call(context, "POST", f"/participants/{pid}/offboardings", user=user,
             json_body={"reason": reason}, **kw)
    context.sent_reason = reason
    context.subject_of_resp = name
    if r.status_code == 201:
        context.attempt = r.json()
    sync(context)
    return r


class Background:
    def __init__(self, fn):
        self.response = None
        self.error = None
        self.thread = threading.Thread(target=self._run, args=(fn,), daemon=True)
        self.thread.start()

    def _run(self, fn):
        try:
            self.response = fn()
        except Exception as exc:  # a killed backend drops the connection
            self.error = exc

    def result(self, seconds=100):
        self.thread.join(seconds)
        assert not self.thread.is_alive(), "the call in the background did not end"
        assert self.response is not None, f"the call in the background failed: {self.error}"
        return self.response


def offboard_in_background(context, name, base=None, user=None):
    pid = participant(context, name).id
    token = tokens.token(user or context.user)
    corr = f"corr-{context.rid}-bg-{uuid.uuid4().hex[:6]}"
    url = (base or api(context)) + f"/participants/{pid}/offboardings"

    def run():
        started = time.time()
        r = requests.post(url, json={"reason": DEFAULT_REASON},
                          headers={"Authorization": "Bearer " + token, "X-Correlation-Id": corr}, timeout=100)
        r.elapsed_seconds = time.time() - started
        r.correlation_id = corr
        return r

    context.background_started = time.time()
    context.background = Background(run)
    context.background_name = name
    return context.background


def wait_until(condition, seconds, what):
    end = time.time() + seconds
    while True:
        value = condition()
        if value:
            return value
        if time.time() > end:
            raise AssertionError(f"not seen within {seconds} s: {what}")
        time.sleep(0.25)


# ---- checks on answers ------------------------------------------------------
def body(context):
    try:
        return context.resp.json()
    except ValueError:
        raise AssertionError(f"answer {context.resp.status_code} has no JSON body: {context.resp.text[:300]}")


def expect_status(response, code):
    assert response.status_code == code, f"expected {code}, got {response.status_code}: {response.text[:600]}"


def expect_problem_form(response, code=None, kind=None):
    if code:
        expect_status(response, code)
    ctype = response.headers.get("Content-Type", "")
    assert ctype.startswith("application/problem+json"), f"content type is {ctype!r}: {response.text[:300]}"
    b = response.json()
    assert set(b) == {"type", "title", "status", "detail", "instance"}, f"problem members are {sorted(b)}"
    assert b["status"] == response.status_code, f"status member {b['status']} differs from {response.status_code}"
    assert re.fullmatch("urn:uuid:" + UUID_RE, b["instance"]), f"instance is {b['instance']!r}"
    assert b["type"].startswith(PROBLEM_PREFIX), f"type is {b['type']!r}"
    if kind:
        assert b["type"] == PROBLEM_PREFIX + kind, f"type is {b['type']!r}, expected ...:{kind}"
    for leak in LEAKS:
        assert leak not in response.text, f"the problem body leaks internals: {leak!r}"
    return b


def schema(name):
    global _schema
    if _schema is None:
        _schema = yaml.safe_load((ROOT / "fixtures/contracts/offboarding-openapi.yaml").read_text())
    return {"$ref": f"#/components/schemas/{name}", "components": _schema["components"]}


def expect_schema(value, name):
    import jsonschema
    errors = sorted(jsonschema.Draft4Validator(schema(name)).iter_errors(value), key=str)
    assert not errors, f"answer does not match the {name} schema: " + "; ".join(e.message for e in errors[:5])


def check_entry(attempt, check):
    found = [c for c in attempt.get("checks", []) if c.get("check") == check]
    assert len(found) == 1, f"checks holds {attempt.get('checks')}, expected one {check}"
    return found[0]


def parse_time(text):
    import datetime
    m = re.fullmatch(r"(\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d)(\.\d+)?(Z|[+-]\d\d:\d\d)", text)
    assert m, f"not an RFC 3339 date-time: {text!r}"
    frac = (m.group(2) or ".0")[1:7].ljust(6, "0")
    offset = "+00:00" if m.group(3) == "Z" else m.group(3)
    return datetime.datetime.fromisoformat(f"{m.group(1)}.{frac}{offset}")


# ---- journal views ----------------------------------------------------------
def stub_calls(context, name):
    return participant(context, name).stub_calls(context.since[0])


def agent_calls(context, name, alias=None):
    return participant(context, name).agent_calls(context.since[1], alias)


def writes(calls):
    return [c for c in calls if c["method"] in ("PUT", "PATCH", "POST", "DELETE")]


def patches(context, name, status=None):
    p = participant(context, name)
    ids = {c.id: c.alias for c in p.credentials.values()}
    out = []
    for e in stub_calls(context, name):
        tail = e["path"].rsplit("/", 1)[-1]
        if e["method"] == "PATCH" and tail in ids:
            if status is None or (e["json"] or {}).get("status") == status:
                out.append((ids[tail], e))
    return out


def status_puts(context, name, target=None):
    p = participant(context, name)
    return [e for e in stub_calls(context, name)
            if e["method"] == "PUT" and e["path"] == f"{world.IDP}/participants/{p.id}/status"
            and (target is None or (e["json"] or {}).get("status") == target)]


def calls_to(context, name, needle, method=None):
    return [e for e in stub_calls(context, name)
            if needle in e["path"] and (method is None or e["method"] == method)]


def catalogue_calls(context, name):
    return calls_to(context, name, "activeResourceDescriptionSummary")


def user_calls(context, name, alias, method=None):
    user = participant(context, name).users[alias]
    return calls_to(context, name, f"/users/{user.id}", method)


def bearer(entry):
    value = entry["headers"].get("authorization", "")
    assert value.lower().startswith("bearer "), f"{entry['method']} {entry['path']} carries no bearer token"
    return value.split(" ", 1)[1]


# ---- logs -------------------------------------------------------------------
def find_key(value, key):
    if isinstance(value, dict):
        if key in value:
            yield value[key]
        for v in value.values():
            yield from find_key(v, key)
    elif isinstance(value, list):
        for v in value:
            yield from find_key(v, key)


def attempt_log_records(context, name):
    """The attempt records logged for the participant since the scenario started (A26)."""
    from lib import docker_ctl
    pid = participant(context, name).id
    out = []
    for value, line in docker_ctl.log_records(context.started):
        if pid not in line:
            continue
        for rec in find_key(value, "offboarding"):
            if isinstance(rec, dict) and (rec.get("participant") or {}).get("id") == pid:
                out.append((rec, value, line))
    return out


def log_lines_with(context, needle):
    from lib import docker_ctl
    return [(v, line) for v, line in docker_ctl.log_records(context.started) if needle in line]


# ---- forced requests --------------------------------------------------------
def create_request(context, name, user=None, reason=FORCE_REASON, **kw):
    pid = participant(context, name).id
    r = call(context, "POST", f"/participants/{pid}/forcedOffboardingRequests", user=user,
             json_body={"reason": reason}, **kw)
    context.subject_of_resp = name
    if r.status_code == 201:
        context.requests_of[name] = r.json()
    return r


def list_requests(context, name, user=None, states=None, **kw):
    pid = participant(context, name).id
    query = "".join(("?" if i == 0 else "&") + "states=" + s for i, s in enumerate(states or []))
    return call(context, "GET", f"/participants/{pid}/forcedOffboardingRequests{query}", user=user, **kw)


def request_items(context, name, states=None):
    r = list_requests(context, name, user="operator1", states=states, keep=False)
    expect_status(r, 200)
    expect_schema(r.json(), "ForcedOffboardingRequestList")
    return r.json()["items"]


def decide(context, name, action, user, **kw):
    pid = participant(context, name).id
    rid = context.requests_of[name]["id"]
    r = call(context, "POST", f"/participants/{pid}/forcedOffboardingRequests/{rid}/{action}", user=user, **kw)
    context.subject_of_resp = name
    if action == "confirmation" and r.status_code == 201:
        context.attempt = r.json()
    sync(context)
    return r


def make_forceable(context, name):
    """P passes into the state the criteria name: its latest attempt stopped on NOT_POSSIBLE only."""
    p = participant(context, name)
    if not p.agents:
        p.add_agent("a")
    for agent in p.agents.values():
        agent.answers = [("status", 404)]
    p.apply()
    r = offboard(context, name, user="operator1", keep=False)
    expect_status(r, 201)
    attempt = r.json()
    outcomes = [c["outcome"] for c in attempt["checks"]]
    assert attempt["result"] == "STOPPED" and "NOT_POSSIBLE" in outcomes and "FAILED" not in outcomes, \
        f"setup did not reach a STOPPED attempt on NOT_POSSIBLE only: {attempt}"
    context.stopped_attempt[name] = attempt
    reset_marks(context)


def reset_marks(context):
    context.since = (world.stubs.mark(), world.agents_server.mark())
