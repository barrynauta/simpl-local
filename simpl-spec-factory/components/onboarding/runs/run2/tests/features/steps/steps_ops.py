"""Steps on what a black-box HTTP suite cannot see directly: business and security
logs on stdout (D29, D58), which the operator exposes through LOG_COMMAND, and the
background jobs (D12, D13). Log scenarios are @wip: they run only when LOG_COMMAND
is set, and skip otherwise."""
import json
import os
import subprocess
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from behave import then  # noqa: E402

from lib import config  # noqa: E402
from lib.client import TOKENS  # noqa: E402
from lib.stepsupport import resolve  # noqa: E402


def _log_lines(context):
    if not config.LOG_COMMAND:
        context.scenario.skip("LOG_COMMAND is not set; logs cannot be read from outside")
        return None
    out = subprocess.run(config.LOG_COMMAND, shell=True, capture_output=True, text=True, timeout=60)
    return out.stdout.splitlines()


def _records(lines):
    for line in lines:
        line = line.strip()
        if not line.startswith("{"):
            continue
        try:
            yield json.loads(line)
        except ValueError:
            continue


def _wait_for_record(context, predicate, seconds):
    end = time.time() + seconds
    while time.time() < end:
        lines = _log_lines(context)
        if lines is None:
            return None
        for rec in _records(lines):
            if predicate(rec):
                return rec
        time.sleep(2)
    raise AssertionError("no matching log record within %d seconds" % seconds)


def _find(rec, key):
    """The value of `key` anywhere in a (possibly nested) JSON log record, or None."""
    if isinstance(rec, dict):
        if key in rec:
            return rec[key]
        for value in rec.values():
            found = _find(value, key)
            if found is not None:
                return found
    return None


def _business(operation, **fields):
    """D29, D56: a record of logger_name 'business' whose businessOperation is
    `operation` and whose given fields hold exactly the given values."""
    def match(rec):
        if _find(rec, "logger_name") != "business" or _find(rec, "businessOperation") != operation:
            return False
        return all(str(_find(rec, k)) == str(v) for k, v in fields.items())
    return match


def _keep(context, rec):
    if rec is not None:
        context.vars["log"] = rec


@then('a business log record with the operation "{operation:Q}" names the onboarding request')
def step_business_log(context, operation):
    rid = context.reqs[context.req_alias]["id"]
    _keep(context, _wait_for_record(context, _business(operation, onboardingRequestId=rid), 30))


@then('a business log record with the operation "{operation:Q}" names the account of "{user:Q}"')
def step_business_log_account(context, operation, user):
    name = resolve(context, user)
    sub = context.vars.get("sub:" + name) or TOKENS.claims(name).get("sub", "")
    _keep(context, _wait_for_record(context, _business(operation, deletedUserId=sub), 90))


@then('a business log record with the operation "{operation:Q}" names the actor "{user:Q}"')
def step_business_log_actor(context, operation, user):
    name = resolve(context, user)
    username = TOKENS.claims(name).get("preferred_username", name)
    _keep(context, _wait_for_record(context, _business(operation, actorUsername=username), 30))


@then('a business log record with the operation "{operation:Q}" carries the trace id')
def step_business_log_trace(context, operation):
    trace = context.vars["trace"]
    _keep(context, _wait_for_record(context, _business(operation, traceId=trace), 30))


@then('the log record contains the fields "{fields:Q}"')
def step_log_fields(context, fields):
    rec = context.vars.get("log")
    if rec is None:
        return
    for field in [f.strip() for f in fields.split(",")]:
        assert _find(rec, field) not in (None, ""), "log record lacks %s: %s" % (field, json.dumps(rec)[:500])


@then('the log record field "{field:Q}" is "{value:QE}"')
def step_log_field_is(context, field, value):
    rec = context.vars.get("log")
    if rec is None:
        return
    actual = _find(rec, field)
    assert str(actual) == resolve(context, value), "log field %s is %r: %s" % (field, actual, json.dumps(rec)[:500])


@then('the log record field "{field:Q}" is one of "{values:Q}"')
def step_log_field_one_of(context, field, values):
    rec = context.vars.get("log")
    if rec is None:
        return
    actual = _find(rec, field)
    allowed = [v.strip() for v in resolve(context, values).split(",")]
    assert str(actual) in allowed, "log field %s is %r, expected one of %s" % (field, actual, allowed)


@then('the log record has no field "{field:Q}"')
def step_log_no_field(context, field):
    rec = context.vars.get("log")
    if rec is None:
        return
    assert _find(rec, field) is None, "log record has %s: %s" % (field, json.dumps(rec)[:500])


@then('no log record contains the text "{text:Q}"')
def step_log_absent(context, text):
    lines = _log_lines(context)
    if lines is None:
        return
    text = resolve(context, text)
    hits = [l for l in lines if text in l]
    assert not hits, "logs contain %r: %s" % (text, hits[:3])


@then('a log record contains the trace id')
def step_log_trace(context):
    trace = context.vars["trace"]
    rec = _wait_for_record(context, lambda r: _find(r, "traceId") == trace, 30)
    _keep(context, rec)
