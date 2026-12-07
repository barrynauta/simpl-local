"""When steps: calls to the Offboarding service API."""
import json
import threading
import time

import requests

from behave import step, when

from lib import config, tokens
from lib import harness as h


# ---- offboardParticipant -------------------------------------------------------------------------------------------
@when("I invoke offboardParticipant for {p:w}")
def offboard(context, p):
    h.offboard(context, p)


@when('I invoke offboardParticipant for {p:w} with reason "{reason}"')
def offboard_reason(context, p, reason):
    h.offboard(context, p, reason=reason)


@when('"{user}" invokes offboardParticipant for {p:w}')
def offboard_as(context, user, p):
    h.offboard(context, p, user=h.user_name(user))


@when("I invoke offboardParticipant for {p:w} without reason")
def offboard_no_reason(context, p):
    h.call(context, "POST", f"/participants/{h.pid(context, p)}/offboardings", body={})


@when("I invoke offboardParticipant for {p:w} with a reason of {n:d} characters")
def offboard_reason_len(context, p, n):
    h.offboard(context, p, reason=("Reason " + context.rid + " " + "x" * n)[:n])


@when("I invoke offboardParticipant for {p:w} with a reason of spaces only")
def offboard_reason_spaces(context, p):
    h.offboard(context, p, reason=" " * 30)


@when("I invoke offboardParticipant for {p:w} with a JSON null body")
def offboard_null(context, p):
    h.call(context, "POST", f"/participants/{h.pid(context, p)}/offboardings", raw="null")


@when("I invoke offboardParticipant for {p:w} with a body with an unknown member")
def offboard_extra(context, p):
    h.call(context, "POST", f"/participants/{h.pid(context, p)}/offboardings",
           body={"reason": h.resolve(context, h.DEFAULT_REASON), "force": True})


@when('I invoke offboardParticipant for {p:w} with content type "{ctype}"')
def offboard_ctype(context, p, ctype):
    reason = h.resolve(context, h.DEFAULT_REASON)
    raw = json.dumps({"reason": reason}) if "json" in ctype else "reason=" + reason
    h.call(context, "POST", f"/participants/{h.pid(context, p)}/offboardings", raw=raw, content_type=ctype)


@when('I invoke offboardParticipant for {p:w} with Accept "{accept}"')
def offboard_accept(context, p, accept):
    h.offboard(context, p, accept=accept)


@when("I invoke offboardParticipant for {p:w} with a body of {n:d} bytes")
def offboard_big(context, p, n):
    reason = h.resolve(context, h.DEFAULT_REASON)
    filler = "x" * max(0, n - len(reason) - 40)
    raw = json.dumps({"reason": reason, "padding": filler})
    h.call(context, "POST", f"/participants/{h.pid(context, p)}/offboardings", raw=raw)


@when('I invoke offboardParticipant with participantId "{raw}"')
def offboard_raw_id(context, raw):
    h.call(context, "POST", f"/participants/{h.resolve(context, raw)}/offboardings",
           body={"reason": h.resolve(context, h.DEFAULT_REASON)})


@when("I invoke offboardParticipant for {p:w} without a token")
def offboard_no_token(context, p):
    h.offboard(context, p, token=None)


@when('I invoke offboardParticipant for {p:w} with a "{kind}" token')
def offboard_forged(context, p, kind):
    h.offboard(context, p, token=tokens.forged_token(kind))


@when("I invoke offboardParticipant for {p:w} with a realm-signed token after its expiry")
def offboard_expired_real(context, p):
    token = tokens.expired_realm_token()
    h.sync(context)
    context.started = time.time()
    h.offboard(context, p, token=token)


@when("I invoke offboardParticipant for {p:w} on the second instance")
def offboard_second(context, p):
    h.offboard(context, p, base=config.SHORT_EXPIRY_API_URL)


@when("I invoke offboardParticipant for {p:w} on the backend without its store")
def offboard_store_down(context, p):
    h.offboard(context, p, base=config.STORE_DOWN_API_URL)


@when('I start offboardParticipant for {p:w} in the background as "{name}"')
def offboard_background(context, p, name):
    h.background_offboard(context, p, name)
    time.sleep(1.0)


@when('"{name}" has answered')
def background_done(context, name):
    t = context.background[name]
    t.join(timeout=config.HTTP_TIMEOUT + 5)
    assert "resp" in t.box, f"{name}: no answer ({t.box.get('error')})"
    context.resp = t.box["resp"]
    context.resp_elapsed = t.box["done"] - t.box["sent"]
    context.sent_at = t.box["sent"]
    h.remember(context, context.resp)


@when("two calls to offboardParticipant for {p:w} arrive at the same moment on two instances")
def offboard_race(context, p):
    h.sync(context)
    reason = h.resolve(context, h.DEFAULT_REASON)
    hdr = h.headers_for(context)
    results = [None, None]
    barrier = threading.Barrier(2)

    def go(i, base):
        barrier.wait()
        results[i] = requests.post(h.url(context, f"/participants/{h.pid(context, p)}/offboardings", base),
                                   headers=hdr, data=json.dumps({"reason": reason}), timeout=config.HTTP_TIMEOUT)

    threads = [threading.Thread(target=go, args=(0, config.API_URL)),
               threading.Thread(target=go, args=(1, config.SHORT_EXPIRY_API_URL))]
    for t in threads:
        t.start()
    for t in threads:
        t.join(timeout=config.HTTP_TIMEOUT + 5)
    context.race = results


# ---- getOffboarding ---------------------------------------------------------------------------------------------------
@when("I invoke getOffboarding for the last attempt of {p:w}")
def get_last(context, p):
    oid = context.attempts["last"]["id"]
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{oid}", content_type=None)


@when('I invoke getOffboarding for attempt "{name}" of {p:w}')
def get_named(context, name, p):
    oid = context.attempts[name]["id"]
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{oid}", content_type=None)


@when('"{user}" invokes getOffboarding for the last attempt of {p:w}')
def get_last_as(context, user, p):
    oid = context.attempts["last"]["id"]
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{oid}", content_type=None,
           user=h.user_name(user))


@when("I invoke getOffboarding for the last attempt of {p:w} without a token")
def get_last_no_token(context, p):
    oid = context.attempts["last"]["id"]
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{oid}", content_type=None, token=None)


@when('I invoke getOffboarding for the last attempt of {p:w} with Accept "{accept}"')
def get_last_accept(context, p, accept):
    oid = context.attempts["last"]["id"]
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{oid}", content_type=None, accept=accept)


@when("I invoke getOffboarding for {p:w} with an offboardingId that does not exist")
def get_unknown(context, p):
    import uuid
    h.call(context, "GET", f"/participants/{h.pid(context, p)}/offboardings/{uuid.uuid4()}", content_type=None)


@when('I invoke getOffboarding with participantId "{pid}" and offboardingId "{oid}"')
def get_raw(context, pid, oid):
    oid = h.resolve(context, oid).replace("{last}", context.attempts.get("last", {}).get("id", ""))
    h.call(context, "GET", f"/participants/{h.resolve(context, pid)}/offboardings/{oid}", content_type=None)


@when("I invoke getOffboarding for an offboardingId on the backend without its store")
def get_store_down(context):
    import uuid
    h.call(context, "GET", f"/participants/{uuid.uuid4()}/offboardings/{uuid.uuid4()}", content_type=None,
           base=config.STORE_DOWN_API_URL)


@when("I read the Location header of the last answer and GET it")
def get_location(context):
    loc = context.resp.headers.get("Location")
    assert loc, "no Location header"
    context.location = loc
    target = loc if loc.startswith("http") else context.base_url + loc
    h.sync(context)
    context.resp = requests.get(target, headers=h.headers_for(context, content_type=None), timeout=30)


@step('I remember the last attempt as "{name}"')
def remember_attempt(context, name):
    context.attempts[name] = context.attempts["last"]


# ---- forced off-boarding requests ----------------------------------------------------------------------------------
def _forced_path(context, p, rest=""):
    return f"/participants/{h.pid(context, p)}/forcedOffboardingRequests{rest}"


@when('"{user}" invokes createForcedOffboardingRequest for {p:w}')
def create_forced(context, user, p):
    reason = h.resolve(context, "The agent of the participant is gone; contracts ended, case GA-{RID}.")
    context.forced_reason = reason
    h.call(context, "POST", _forced_path(context, p), body={"reason": reason}, user=h.user_name(user))


@when('"{user}" invokes createForcedOffboardingRequest for {p:w} with a reason of {n:d} characters')
def create_forced_len(context, user, p, n):
    h.call(context, "POST", _forced_path(context, p), body={"reason": ("Forced " + context.rid + "x" * n)[:n]},
           user=h.user_name(user))


@when('"{user}" invokes createForcedOffboardingRequest for {p:w} with a reason of spaces only')
def create_forced_spaces(context, user, p):
    h.call(context, "POST", _forced_path(context, p), body={"reason": " " * 30}, user=h.user_name(user))


@when('"{user}" invokes createForcedOffboardingRequest for {p:w} without reason')
def create_forced_none(context, user, p):
    h.call(context, "POST", _forced_path(context, p), body={}, user=h.user_name(user))


@when('"{user}" invokes createForcedOffboardingRequest for {p:w} with content type "{ctype}"')
def create_forced_ctype(context, user, p, ctype):
    h.call(context, "POST", _forced_path(context, p), raw="reason=" + "y" * 30, content_type=ctype,
           user=h.user_name(user))


@when("createForcedOffboardingRequest for {p:w} is invoked without a token")
def create_forced_no_token(context, p):
    h.call(context, "POST", _forced_path(context, p), body={"reason": "x" * 30}, token=None)


@when('createForcedOffboardingRequest for {p:w} is invoked with a "{kind}" token')
def create_forced_forged(context, p, kind):
    h.call(context, "POST", _forced_path(context, p), body={"reason": "x" * 30}, token=tokens.forged_token(kind))


@when('"{user}" invokes listForcedOffboardingRequests for {p:w}')
def list_forced(context, user, p):
    h.call(context, "GET", _forced_path(context, p), content_type=None, user=h.user_name(user))


@when('"{user}" invokes listForcedOffboardingRequests for {p:w} with states "{states}"')
def list_forced_states(context, user, p, states):
    q = "&".join("states=" + s.strip() for s in states.split(","))
    h.call(context, "GET", _forced_path(context, p, "?" + q), content_type=None, user=h.user_name(user))


@when("listForcedOffboardingRequests for {p:w} is invoked without a token")
def list_forced_no_token(context, p):
    h.call(context, "GET", _forced_path(context, p), content_type=None, token=None)


def _request_id(context, p):
    return context.requests[p]["id"]


@when('"{user}" confirms the forced request of {p:w}')
def confirm_forced(context, user, p):
    h.call(context, "POST", _forced_path(context, p, f"/{_request_id(context, p)}/confirmation"),
           content_type=None, user=h.user_name(user))


@when('"{user}" confirms the forced request of {p:w} on the second instance')
def confirm_forced_second(context, user, p):
    h.call(context, "POST", _forced_path(context, p, f"/{_request_id(context, p)}/confirmation"),
           content_type=None, user=h.user_name(user), base=config.SHORT_EXPIRY_API_URL)


@when("the confirmation of the forced request of {p:w} is invoked without a token")
def confirm_forced_no_token(context, p):
    h.call(context, "POST", _forced_path(context, p, f"/{_request_id(context, p)}/confirmation"),
           content_type=None, token=None)


@when('"{user}" cancels the forced request of {p:w}')
def cancel_forced(context, user, p):
    h.call(context, "POST", _forced_path(context, p, f"/{_request_id(context, p)}/cancellation"),
           content_type=None, user=h.user_name(user))


@when("the cancellation of the forced request of {p:w} is invoked without a token")
def cancel_forced_no_token(context, p):
    h.call(context, "POST", _forced_path(context, p, f"/{_request_id(context, p)}/cancellation"),
           content_type=None, token=None)
