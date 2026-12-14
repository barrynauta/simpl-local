"""When steps: calls to the Offboarding API."""
import json
import time
import re
import uuid

import requests
from behave import step, when, use_step_matcher

from lib import config, helpers, tokens
from lib.helpers import participant

use_step_matcher("re")
P = r"(?P<name>[PQG])"
USER = r'(?:I|"(?P<user>[\w-]+)")'


@when(USER + r" off-boards? " + P + r"(?: again)?")
def off_board(context, name, user=None):
    helpers.offboard(context, name, user=user)


@when(r'I off-board ' + P + r' with reason "(?P<reason>.*)"')
def off_board_reason(context, name, reason):
    helpers.offboard(context, name, reason=helpers.resolve(context, reason))


@when(r"I off-board " + P + r" with a reason of (?P<n>\d+) characters")
def off_board_len(context, name, n):
    helpers.offboard(context, name, reason="r" * int(n))


@when(r"I off-board participant id \"(?P<pid>[^\"]+)\"")
def off_board_id(context, pid):
    helpers.call(context, "POST", f"/participants/{pid}/offboardings",
                 json_body={"reason": helpers.DEFAULT_REASON})


def body_post(context, name, kind, raw, content_type):
    pid = participant(context, name).id
    suffix = "offboardings" if kind == "off-boarding" else "forcedOffboardingRequests"
    headers = {"Content-Type": content_type} if content_type else {}
    helpers.call(context, "POST", f"/participants/{pid}/{suffix}", headers=headers, data=raw)
    context.subject_of_resp = name
    helpers.sync(context)


KIND = r"(?P<kind>off-boarding|forced request)"


@when(r"I send an? " + KIND + r" of " + P + r" with the body '(?P<raw>.*)'")
def send_body(context, kind, name, raw):
    body_post(context, name, kind, helpers.resolve(context, raw), "application/json")


@when(r"I send an? " + KIND + r" of " + P + r" with a reason of (?P<n>\d+) spaces")
def send_spaces(context, kind, name, n):
    body_post(context, name, kind, json.dumps({"reason": " " * int(n)}), "application/json")


@when(r"I send an? " + KIND + r" of " + P + r" with a reason of (?P<n>\d+) characters")
def send_len(context, kind, name, n):
    body_post(context, name, kind, json.dumps({"reason": "r" * int(n)}), "application/json")


@when(r"I send an? " + KIND + r" of " + P + r" with no body")
def send_nothing(context, kind, name):
    body_post(context, name, kind, None, None)


@when(r"I send an? " + KIND + r" of " + P + r' with a valid reason as content type "(?P<ct>[^"]*)"')
def send_type(context, kind, name, ct):
    body_post(context, name, kind, json.dumps({"reason": helpers.DEFAULT_REASON}), ct)


@when(r"I send an? " + KIND + r" of " + P + r" with a body of (?P<n>\d+) bytes")
def send_big(context, kind, name, n):
    head = '{"reason": "' + helpers.DEFAULT_REASON + '"'
    raw = head + " " * (int(n) - len(head) - 1) + "}"
    body_post(context, name, kind, raw, "application/json")


@when(r'I off-board ' + P + r' with the Accept header "(?P<accept>[^"]+)"')
def off_board_accept(context, name, accept):
    helpers.offboard(context, name, headers={"Accept": accept})


def auth_of(context, kind):
    """The Authorization header value for the kinds of caller the criteria name."""
    if kind == "no token":
        return None
    if kind == "a token that is not a JWT":
        return "not-a-token"
    if kind == "a token with an invalid signature":
        return tokens.tampered("operator1")
    if kind == "an expired token":
        value = tokens.fetch("operator1", client=config.SHORT_TOKEN_CLIENT)
        wait = tokens.claims(value)["exp"] - time.time() + 2
        assert wait < 30, "the short-lived test client gives tokens that live too long"
        time.sleep(max(wait, 0))
        return value
    if kind == "a token of another issuer":
        return tokens.fetch("operator1", url=config.OTHER_ISSUER_TOKEN_URL)
    if kind == "a token for another audience":
        return tokens.fetch("operator1", client=config.OTHER_AUDIENCE_CLIENT)
    if kind.startswith("the token of "):
        return tokens.token(kind.split('"')[1])
    raise AssertionError(f"unknown caller {kind}")


OPERATIONS = {
    "offboardParticipant": ("POST", "/participants/{p}/offboardings", True),
    "getOffboarding": ("GET", "/participants/{p}/offboardings/{o}", False),
    "createForcedOffboardingRequest": ("POST", "/participants/{p}/forcedOffboardingRequests", True),
    "listForcedOffboardingRequests": ("GET", "/participants/{p}/forcedOffboardingRequests", False),
    "confirmForcedOffboardingRequest": ("POST", "/participants/{p}/forcedOffboardingRequests/{r}/confirmation", False),
    "cancelForcedOffboardingRequest": ("POST", "/participants/{p}/forcedOffboardingRequests/{r}/cancellation", False),
}


def operation_call(context, operation, pid, token="__user__", rid=None, oid=None, headers=None):
    method, path, with_body = OPERATIONS[operation]
    name = getattr(context, "subject_of_resp", None)
    if rid is None:
        rid = (context.requests_of.get(name) or {}).get("id") or str(uuid.uuid4())
    if oid is None:
        oid = (context.attempt or {}).get("id") or str(uuid.uuid4())
    path = path.format(p=pid, o=oid, r=rid)
    kw = {"json_body": {"reason": helpers.DEFAULT_REASON}} if with_body else {}
    return helpers.call(context, method, path, token=token, headers=headers, **kw)


@when(r'(?P<op>\w+OffboardingRequests?|offboardParticipant|getOffboarding) is called for ' + P + r" with "
      r'(?P<kind>no token|a token that is not a JWT|a token with an invalid signature|an expired token|'
      r'a token of another issuer|a token for another audience|the token of "[\w-]+")')
def call_as(context, op, name, kind):
    token = auth_of(context, kind)
    pid = participant(context, name).id
    context.subject_of_resp = name
    operation_call(context, op, pid, token=token)
    context.caller_token = token
    helpers.sync(context)


@when(r'"(?P<user>[\w-]+)" calls (?P<op>\w+) for the participant id "(?P<pid>[^"]+)"')
def call_bad_id(context, user, op, pid):
    operation_call(context, op, helpers.resolve(context, pid), token=tokens.token(user),
                   rid=str(uuid.uuid4()), oid=str(uuid.uuid4()))


@when(r'"(?P<user>[\w-]+)" calls (?P<op>\w+) for a participant that does not exist')
def call_unknown(context, user, op):
    from lib.helpers import new_participant
    p = new_participant(context, "Q")
    p.exists = False
    p.apply()
    context.subject_of_resp = "Q"
    operation_call(context, op, p.id, token=tokens.token(user), rid=str(uuid.uuid4()), oid=str(uuid.uuid4()))


@when(r'I call (?P<op>\w+) for ' + P + r' with the Accept header "(?P<accept>[^"]+)"')
def call_accept(context, op, name, accept):
    context.subject_of_resp = name
    operation_call(context, op, participant(context, name).id, headers={"Accept": accept})
    helpers.sync(context)


@when(r'I call (?P<op>\w+) for ' + P + r"")
def call_plain(context, op, name):
    context.subject_of_resp = name
    operation_call(context, op, participant(context, name).id)
    helpers.sync(context)


@step(r'I send "(?P<method>[A-Z]+)" to "(?P<path>[^"]+)"')
def send_method(context, method, path):
    helpers.call(context, method, helpers.resolve(context, path))


@step(r'I send "(?P<method>[A-Z]+)" to "(?P<path>[^"]+)" with the header "(?P<header>[^"]+)" set to "(?P<value>[^"]*)"')
def send_header(context, method, path, header, value):
    helpers.call(context, method, helpers.resolve(context, path),
                 headers={header: helpers.resolve(context, value)})


@step(r'I send "(?P<method>[A-Z]+)" to "(?P<path>[^"]+)" without a token')
def send_anonymous(context, method, path):
    helpers.call(context, method, helpers.resolve(context, path), token=None)


@step(r'"(?P<user>[\w-]+)" sends "(?P<method>[A-Z]+)" to "(?P<path>[^"]+)" with the content type "(?P<ct>[^"]+)" '
      r"and the body '(?P<raw>.*)'")
def send_raw(context, user, method, path, ct, raw):
    helpers.call(context, method, helpers.resolve(context, path), user=user,
                 headers={"Content-Type": ct}, data=raw)


# ---- reading attempts -------------------------------------------------------
@step(r'I read the attempt "(?P<note>\w+)" of ' + P + r"")
def read_noted(context, note, name):
    p = participant(context, name)
    helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{context.noted[note]['id']}")
    context.subject_of_resp = name


@step(r"I read the attempt of the last off-boarding of " + P + r"")
def read_last(context, name):
    p = participant(context, name)
    helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{context.attempt['id']}")


@step(r"I read the Location of the answer")
def read_location(context):
    location = context.resp.headers.get("Location", "")
    assert location.startswith("/v1/"), f"Location is {location!r}"
    helpers.call(context, "GET", location[3:])


@step(r'I read the attempt "(?P<note>\w+)" under the id of ' + P + r"")
def read_other(context, note, name):
    p = participant(context, name)
    helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{context.noted[note]['id']}")


@step(r"I read an attempt of " + P + r" that does not exist")
def read_none(context, name):
    p = participant(context, name)
    helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{uuid.uuid4()}")


# ---- background and waiting -------------------------------------------------
@step(r"I start the off-boarding of " + P + r" in the background")
def background(context, name):
    helpers.offboard_in_background(context, name)


@step(r"I start the off-boarding of " + P + r" in the background on the lock-test backend")
def background_locktest(context, name):
    helpers.offboard_in_background(context, name, base=config.LOCK_TTL_API_URL)


@step(r"the background call has answered")
def background_done(context):
    r = context.background.result()
    context.resp = r
    context.responses.append(r)
    if r.status_code == 201:
        context.attempt = r.json()
    context.subject_of_resp = context.background_name
    helpers.sync(context)


@step(r"I wait until the Identity Provider has received PUT status (?P<target>OFFBOARDING|OFFBOARDED) for " + P + r"")
def wait_put(context, target, name):
    helpers.wait_until(lambda: helpers.status_puts(context, name, target), 45,
                       f"PUT status {target} for {name} in the Identity Provider journal")


@step(r"I wait until a Contract Manager of " + P + r" has been called")
def wait_agent(context, name):
    helpers.wait_until(lambda: helpers.agent_calls(context, name), 20,
                       f"a call to a Contract Manager of {name}")


@step(r"I wait until the Identity Provider has received a revocation for " + P + r"")
def wait_revoke(context, name):
    helpers.wait_until(lambda: helpers.patches(context, name, "REVOKED"), 45,
                       f"PATCH REVOKED for a credential of {name}")


@step(r"I wait (?P<s>\d+) seconds")
def wait(context, s):
    time.sleep(int(s))


@step(r"I look only at the calls from now on")
def from_now(context):
    helpers.reset_marks(context)


@when(r"two off-boardings of " + P + r" are sent at the same moment to the (?P<where>same backend|two backends)")
def two_at_once(context, name, where):
    second = config.LOCK_TTL_API_URL if where == "two backends" else None
    first = helpers.offboard_in_background(context, name)
    other = helpers.offboard_in_background(context, name, base=second)
    context.parallel = [first.result(), other.result()]
    helpers.sync(context)


@when(r"off-boarding " + P + r" fails (?P<n>\d+) times in a row")
def off_board_times(context, name, n):
    for _ in range(int(n)):
        helpers.expect_status(helpers.offboard(context, name), 201)


# ---- forced requests --------------------------------------------------------
@when(USER + r" requests? a forced off-boarding of " + P + r"")
def request_forced(context, name, user=None):
    helpers.create_request(context, name, user=user)


@when(r'I request a forced off-boarding of ' + P + r' with reason "(?P<reason>.*)"')
def request_forced_reason(context, name, reason):
    helpers.create_request(context, name, reason=helpers.resolve(context, reason))


@when(r'I request a forced off-boarding of ' + P + r' with the Accept header "(?P<accept>[^"]+)"')
def request_forced_accept(context, name, accept):
    helpers.create_request(context, name, headers={"Accept": accept})


@when(USER + r" lists? the forced requests of " + P + r"")
def list_forced(context, name, user=None):
    helpers.list_requests(context, name, user=user)


@when(r'I list the forced requests of ' + P + r' with the states "(?P<states>[\w, ]+)"')
def list_forced_states(context, name, states):
    helpers.list_requests(context, name, states=[s.strip() for s in states.split(",")])


@when(r'I list the forced requests of ' + P + r' with the Accept header "(?P<accept>[^"]+)"')
def list_forced_accept(context, name, accept):
    helpers.list_requests(context, name, headers={"Accept": accept})


@when(r'"(?P<user>[\w-]+)" (?P<verb>confirms|cancels) the forced request of ' + P + r"(?: again)?")
def decide(context, user, verb, name):
    helpers.decide(context, name, "confirmation" if verb == "confirms" else "cancellation", user)


@when(r'"(?P<user>[\w-]+)" (?P<verb>confirms|cancels) the forced request of ' + P
      + r' with the Accept header "(?P<accept>[^"]+)"')
def decide_accept(context, user, verb, name, accept):
    helpers.decide(context, name, "confirmation" if verb == "confirms" else "cancellation", user,
                   headers={"Accept": accept})


@when(r'"(?P<user>[\w-]+)" (?P<verb>confirms|cancels) a forced request of ' + P + r" that does not exist")
def decide_none(context, user, verb, name):
    p = participant(context, name)
    action = "confirmation" if verb == "confirms" else "cancellation"
    helpers.call(context, "POST", f"/participants/{p.id}/forcedOffboardingRequests/{uuid.uuid4()}/{action}",
                 user=user)


@when(r'"(?P<user>[\w-]+)" (?P<verb>confirms|cancels) the forced request with the id "(?P<rid>[^"]+)" of ' + P + r"")
def decide_bad_id(context, user, verb, rid, name):
    p = participant(context, name)
    action = "confirmation" if verb == "confirms" else "cancellation"
    helpers.call(context, "POST", f"/participants/{p.id}/forcedOffboardingRequests/{rid}/{action}", user=user)


@when(r'"(?P<user>[\w-]+)" (?P<verb>confirms|cancels) the forced request of ' + P + r" under the id of (?P<other>[PQ])")
def decide_foreign(context, user, verb, name, other):
    rid = context.requests_of[name]["id"]
    p = participant(context, other)
    action = "confirmation" if verb == "confirms" else "cancellation"
    helpers.call(context, "POST", f"/participants/{p.id}/forcedOffboardingRequests/{rid}/{action}", user=user)
    helpers.sync(context)


# ---- test clock and short expiry (E107, E117) -------------------------------
@step(r'the test clock is set to "(?P<instant>[^"]+)"')
def set_clock(context, instant):
    r = requests.put(config.TEST_CLOCK_URL, json={"instant": instant}, timeout=20)
    assert r.status_code < 300, f"PUT test clock: {r.status_code} {r.text[:300]}"
    context.cleanups.append(lambda: requests.delete(config.TEST_CLOCK_URL, timeout=20))


@step(r"the calls go to the short-expiry backend")
def short_expiry(context):
    context.api_url = config.SHORT_EXPIRY_API_URL


use_step_matcher("parse")

use_step_matcher("re")


@step(r"I read the running attempt of " + P + r"")
def read_running(context, name):
    """The id of a running attempt is in the reason of its credential changes (I6)."""
    def find():
        for _, e in helpers.patches(context, name):
            m = re.search(r"Off-boarding attempt (" + helpers.UUID_RE + ")", (e["json"] or {}).get("reason", ""))
            if m:
                return m.group(1)
    attempt = helpers.wait_until(find, 5, f"a credential change of {name} that names the attempt")
    helpers.call(context, "GET", f"/participants/{participant(context, name).id}/offboardings/{attempt}")


use_step_matcher("parse")

use_step_matcher("re")


@step(r'I send the raw query "(?P<query>[^"]+)" to the forced requests of ' + P + r"")
def raw_query(context, query, name):
    """http.client sends the query exactly as written; requests would repair it."""
    import http.client
    from urllib.parse import urlsplit
    base = urlsplit(context.api_url)
    connection = http.client.HTTPConnection(base.hostname, base.port, timeout=30)
    connection.request("GET", f"{base.path}/participants/{participant(context, name).id}/forcedOffboardingRequests?{query}",
                       headers={"Authorization": "Bearer " + tokens.token(context.user)})
    answer = connection.getresponse()
    context.raw = (answer.status, answer.read().decode("utf-8", "replace"))
    connection.close()


@step(r"the raw answer is 400 invalidInput")
def raw_invalid(context):
    status, text = context.raw
    assert status == 400 and helpers.PROBLEM_PREFIX + "invalidInput" in text, f"{status} {text[:300]}"


use_step_matcher("parse")
