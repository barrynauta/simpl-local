"""Forced off-boarding requests (OFFB-25, OFFB-26) and the working-day expiry rule."""
import datetime as dt
import json
import time
from zoneinfo import ZoneInfo

import requests
from behave import step, given, when, then

from harness import api, config, contracts, tokens
from harness.ctxlib import resolve, part, send, publish_all, mark, store_attempt, valid_reason, current_token, offboard, attempt

BRUSSELS = ZoneInfo("Europe/Brussels")


def parse_ts(s):
    return dt.datetime.fromisoformat(s.replace("Z", "+00:00"))


def expected_expiry(requested_at):
    """3 working days, Monday to Friday, local time of day kept in Europe/Brussels; a weekend request counts from Monday 00:00."""
    local = requested_at.astimezone(BRUSSELS).replace(tzinfo=None)
    if local.weekday() >= 5:
        local = (local + dt.timedelta(days=7 - local.weekday())).replace(hour=0, minute=0, second=0, microsecond=0)
    days = 0
    while days < 3:
        local += dt.timedelta(days=1)
        if local.weekday() < 5:
            days += 1
    return local.replace(tzinfo=BRUSSELS).astimezone(dt.timezone.utc)


def forced_body(ctx):
    b = ctx.resp.json()
    contracts.validate("offboarding", "ForcedOffboardingRequest", b)
    return b


def store_forced(ctx):
    if ctx.resp.status_code in (200, 201) and ctx.resp.headers.get("Content-Type", "").startswith("application/json"):
        b = ctx.resp.json()
        if "state" in b and "basedOnOffboardingId" in b:
            ctx.forced = b
            ctx.vars["R"] = b["id"]


def forced_path(ctx, name="P"):
    return "/v1/participants/%s/forcedOffboardingRequests" % part(ctx, name).pid


# ------------------------------------------------------------------------------------------ setup
@step("a consumer {name:w} whose only agent does not answer, with one VALID credential and one recorded Tier 1 user")
def step_forceable(ctx, name):
    p = ctx.world.part(name, ["CONSUMER"])
    ctx.parts[name] = p
    ctx.vars[name] = p.pid
    ctx.world.agent(p, "a", "VALID", ("none",))
    from harness import world as W
    p.tier1.append(W.new_tier1_user(ctx.world.rid))


@step('the first attempt of {name:w} was stopped because its contract check could not be performed')
def step_first_stopped(ctx, name):
    resp = offboard(ctx, name)
    assert resp.status_code == 201, "setup attempt answered %s %s" % (resp.status_code, resp.text[:200])
    a = ctx.attempt
    assert a["result"] == "STOPPED" and any(c["outcome"] == "NOT_POSSIBLE" for c in a["checks"]) and not any(c["outcome"] == "FAILED" for c in a["checks"]), \
        "setup did not reach a forceable STOPPED attempt: %s" % json.dumps(a)[:400]
    ctx.vars["A0"] = a["id"]


@step('"{user:q}" has requested a forced off-boarding {key:w} of {name:w}')
def step_given_requested(ctx, user, key, name):
    r = send(ctx, "POST", forced_path(ctx, name), json_body={"reason": "Agent gone for good, closed by letter of 2 December 2026, GA-" + ctx.world.rid[:6]},
             token=tokens.fetch(user))
    assert r.status_code == 201, "setup request answered %s %s" % (r.status_code, r.text[:300])
    b = r.json()
    ctx.vars[key] = b["id"]
    ctx.forced = b


@step("the contract manager of agent \"{alias:q}\" of {name:w} now reports {a:d} agreements and {n:d} negotiations")
def step_cm_now(ctx, alias, name, a, n):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("counts", a, n)
    ctx.world.republish_agents(p)


@step("the test clock is set to \"{instant:q}\"")
def step_clock(ctx, instant):
    r = requests.put(config.TEST_CLOCK_URL, json={"instant": instant}, timeout=20)
    assert r.status_code in (200, 204), "test clock refused %s: %s" % (r.status_code, r.text[:200])
    ctx.finalizers.append(lambda: requests.delete(config.TEST_CLOCK_URL, timeout=20))


# ------------------------------------------------------------------------------------------ requests
@when("I request a forced off-boarding of {name:w}")
def step_request(ctx, name):
    publish_all(ctx)
    mark(ctx)
    send(ctx, "POST", forced_path(ctx, name), json_body={"reason": "Agent gone for good, closed by letter of 2 December 2026, GA-" + ctx.world.rid[:6]})
    store_forced(ctx)


@when('I request a forced off-boarding of {name:w} with reason "{reason:q}"')
def step_request_reason(ctx, name, reason):
    publish_all(ctx)
    send(ctx, "POST", forced_path(ctx, name), json_body={"reason": resolve(ctx, reason)})
    store_forced(ctx)


@when("I request a forced off-boarding of {name:w} with a reason of {n:d} characters")
def step_request_len(ctx, name, n):
    publish_all(ctx)
    send(ctx, "POST", forced_path(ctx, name), json_body={"reason": "r" * n})


@when("I request a forced off-boarding of {name:w} with a reason of only spaces")
def step_request_spaces(ctx, name):
    publish_all(ctx)
    send(ctx, "POST", forced_path(ctx, name), json_body={"reason": " " * 30})


@when("I request a forced off-boarding of {name:w} without a reason")
def step_request_noreason(ctx, name):
    publish_all(ctx)
    send(ctx, "POST", forced_path(ctx, name), json_body={})


@when('"{user:q}" confirms the forced request {key:w} of {name:w}')
def step_confirm(ctx, user, key, name):
    publish_all(ctx)
    mark(ctx)
    send(ctx, "POST", "%s/%s/confirmation" % (forced_path(ctx, name), ctx.vars[key]), token=tokens.fetch(user))
    store_attempt(ctx, ctx.resp)


@step('"{user:q}" cancels the forced request {key:w} of {name:w}')
def step_cancel(ctx, user, key, name):
    publish_all(ctx)
    send(ctx, "POST", "%s/%s/cancellation" % (forced_path(ctx, name), ctx.vars[key]), token=tokens.fetch(user))
    store_forced(ctx)


@when("I list the forced requests of {name:w}")
def step_list(ctx, name):
    publish_all(ctx)
    send(ctx, "GET", forced_path(ctx, name))


@when('I list the forced requests of {name:w} with states "{states:q}"')
def step_list_states(ctx, name, states):
    publish_all(ctx)
    qs = "&".join("states=" + s for s in states.split(","))
    send(ctx, "GET", forced_path(ctx, name) + "?" + qs)


@when("I wait {s:d} seconds")
def step_wait(ctx, s):
    time.sleep(s)


# ------------------------------------------------------------------------------------------ checks
@then("the forced request has state {state:w} and was requested by \"{user:q}\"")
def step_forced_state(ctx, state, user):
    b = forced_body(ctx)
    assert b["state"] == state, "state is %s, expected %s" % (b["state"], state)
    assert b["requestedBy"] == tokens.subject(user), "requestedBy is %r" % b["requestedBy"]
    assert b["participantId"] == ctx.parts["P"].pid


@then("the forced request is based on the first attempt and carries my reason")
def step_forced_based(ctx):
    b = forced_body(ctx)
    assert b["basedOnOffboardingId"] == ctx.vars["A0"], "basedOnOffboardingId is %s" % b["basedOnOffboardingId"]
    assert len(b["reason"]) >= 20


@then("the forced request expires 3 working days after it was requested")
def step_expiry(ctx):
    b = forced_body(ctx)
    want = expected_expiry(parse_ts(b["requestedAt"]))
    got = parse_ts(b["expiresAt"])
    assert abs((got - want).total_seconds()) < 2, "expiresAt is %s, expected %s (requestedAt %s)" % (b["expiresAt"], want.isoformat(), b["requestedAt"])


@then('the forced request expires at "{instant:q}"')
def step_expiry_at(ctx, instant):
    b = forced_body(ctx)
    got = parse_ts(b["expiresAt"])
    want = parse_ts(instant)
    assert abs((got - want).total_seconds()) < 2, "expiresAt is %s, expected %s" % (b["expiresAt"], instant)


@then("the forced request member \"{name:q}\" is user \"{user:q}\"")
def step_forced_member_user(ctx, name, user):
    b = forced_body(ctx)
    assert b.get(name) == tokens.subject(user), "%s is %r" % (name, b.get(name))


@then("the forced request member \"{name:q}\" is absent")
def step_forced_member_absent(ctx, name):
    assert name not in forced_body(ctx), name


@then("the forced request member \"offboardingId\" is the id of the attempt")
def step_forced_off_id(ctx):
    assert forced_body(ctx)["offboardingId"] == ctx.attempt["id"]


@then("the list holds the forced request {key:w} with state {state:w}")
def step_list_holds(ctx, key, state):
    b = ctx.resp.json()
    contracts.validate("offboarding", "ForcedOffboardingRequestList", b)
    got = [i for i in b["items"] if i["id"] == ctx.vars[key]]
    assert got and got[0]["state"] == state, "list %s" % [(i["id"], i["state"]) for i in b["items"]]


@then("the list does not hold the forced request {key:w}")
def step_list_not_hold(ctx, key):
    b = ctx.resp.json()
    assert all(i["id"] != ctx.vars[key] for i in b["items"]), "request %s is listed" % ctx.vars[key]


@then("the list is empty")
def step_list_empty(ctx):
    b = ctx.resp.json()
    contracts.validate("offboarding", "ForcedOffboardingRequestList", b)
    assert b["items"] == [], "list holds %s" % b["items"]


@then("the list holds {n:d} requests, newest first")
def step_list_n(ctx, n):
    b = ctx.resp.json()
    assert len(b["items"]) == n, "list holds %d" % len(b["items"])
    times = [i["requestedAt"] for i in b["items"]]
    assert times == sorted(times, reverse=True), "not newest first: %s" % times


@then("the list holds no request for {name:w} after a read without states")
def step_nothing_recorded(ctx, name):
    send(ctx, "GET", forced_path(ctx, name))
    assert ctx.resp.status_code == 200, "list answered %s" % ctx.resp.status_code
    assert ctx.resp.json()["items"] == [], "the list holds %s" % ctx.resp.json()["items"]


@then("the forced request {key:w} of {name:w} reads as {state:w} in the list")
def step_reads_as(ctx, key, name, state):
    send(ctx, "GET", forced_path(ctx, name))
    b = ctx.resp.json()
    got = [i for i in b["items"] if i["id"] == ctx.vars[key]]
    assert got and got[0]["state"] == state, "list %s" % [(i["id"], i["state"]) for i in b["items"]]
    ctx.listed = got[0]


@then("that request has confirmedBy \"{user:q}\" and the id of the forced attempt")
def step_listed_confirmed(ctx, user):
    assert ctx.listed.get("confirmedBy") == tokens.subject(user), ctx.listed
    assert ctx.listed.get("offboardingId") == ctx.attempt["id"], ctx.listed
