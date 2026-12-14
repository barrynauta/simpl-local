"""Steps of area A1 (create, read, list, patch, delete, comments, documents, business log) that the shared
step modules do not already offer. Wording is kept distinct from http_steps.py and domain_steps.py."""
import datetime as _dt
import time

from behave import step

from _shared import R, as_text, config, field, last
from onb import domain, logs
from onb.resolve import random_b58


def _items(context, path):
    data = last(context).json
    items = field(data, R(context, path)) if path else data
    assert isinstance(items, list), f"{path!r} is not a list: {str(data)[:400]}"
    return items


def _parse_ts(text):
    t = str(text).strip().replace(" ", "T", 1)
    if t.endswith("Z"):
        t = t[:-1] + "+00:00"
    value = _dt.datetime.fromisoformat(t)
    if value.tzinfo is None:
        value = value.replace(tzinfo=_dt.timezone.utc)
    return value


# ---------------------------------------------------------------- saved values

@step('a valid credential id is saved as "{name:Q}"')
def save_credential_id(context, name):
    """base58btc of 48 random bytes (D18: the SHA-384 digest length)."""
    context.saved[R(context, name)] = {"value": random_b58(48)}


@step('I keep a snapshot of the request "{name:Q}"')
def keep_snapshot(context, name):
    name = R(context, name)
    context.saved["snapshot:" + name] = domain.read_request(context, name)


@step('the request "{name:Q}" still matches its snapshot in "{fields:Q}"')
def matches_snapshot(context, name, fields):
    """'The system does not change the data': compare a fresh read with the snapshot, field by field."""
    name = R(context, name)
    before = context.saved["snapshot:" + name]
    after = domain.read_request(context, name)
    for f in [x.strip() for x in R(context, fields).split(",") if x.strip()]:
        def value(obj):
            try:
                return as_text(field(obj, f))
            except KeyError:
                return "<absent>"
        assert value(before) == value(after), f"{f} changed: {value(before)!r} -> {value(after)!r}"


# ---------------------------------------------------------------- response checks

@step('the response field "{path:Q}" is a timestamp within {n:d} seconds of now')
def ts_near_now(context, path, n):
    raw = field(last(context).json, R(context, path))
    got = _parse_ts(raw)
    now = _dt.datetime.now(_dt.timezone.utc)
    assert abs((now - got).total_seconds()) <= n, f"{path} is {raw}, now is {now.isoformat()}"


@step('every item of the response list "{path:Q}" has "{fld:Q}" containing "{text:Q}" ignoring case')
def all_items_contain(context, path, fld, text):
    want = R(context, text).lower()
    items = _items(context, path)
    bad = [i for i in items if want not in as_text(field(i, fld) if _has(i, fld) else "").lower()]
    assert not bad, f"{len(bad)} items without {want!r} in {fld}, first: {str(bad[0])[:300]}"


@step('every item of the response list "{path:Q}" has "{fld:Q}" equal to "{value:Q}" ignoring case')
def all_items_equal_ci(context, path, fld, value):
    want = R(context, value).lower()
    items = _items(context, path)
    bad = [i for i in items if not _has(i, fld) or as_text(field(i, fld)).lower() != want]
    assert not bad, f"{len(bad)} items differ in {fld}, first: {str(bad[0])[:300]}"


def _has(item, fld):
    try:
        field(item, fld)
        return True
    except KeyError:
        return False


@step('the response list "{path:Q}" contains the value "{value:Q}"')
def list_contains_value(context, path, value):
    items = _items(context, path)
    want = R(context, value)
    assert want in [as_text(i) for i in items], f"{want!r} not in {items}"


@step('the item of the response list "{path:Q}" with "{key:Q}" "{value:Q}" has "{fld:Q}" "{want:Q}"')
def item_field(context, path, key, value, fld, want):
    items = [i for i in _items(context, path) if _has(i, key) and as_text(field(i, key)) == R(context, value)]
    assert items, f"no item with {key}={R(context, value)}"
    got = as_text(field(items[0], fld)) if _has(items[0], fld) else "<absent>"
    assert got == R(context, want), f"{fld} is {got!r}, expected {R(context, want)!r}"


@step('the request list of {user:U} has no request with the organisation "{org:Q}" within the job wait')
def list_lacks_org_later(context, user, org):
    """A job deletes the request: poll the list (compared client-side) until the organisation is gone."""
    org = R(context, org)
    deadline = time.time() + config.JOB_WAIT
    while True:
        orgs = [r.get("organization") for r in domain.list_requests(user)]
        if org not in orgs or time.time() >= deadline:
            break
        time.sleep(3)
    assert org not in orgs, f"a request with organisation {org} still exists after {config.JOB_WAIT} s"


# ---------------------------------------------------------------- business log (D29, SIMPL-31516, SIMPL-32181)

@step('that business log line contains the creation date of "{name:Q}"')
def log_has_creation_date(context, name):
    created = str(context.saved[R(context, name)].get("creationTimestamp") or "")
    day = created[:10]
    assert day, f"request {name} has no creationTimestamp"
    raw = context.log_line[0]
    assert day in raw, f"creation date {day} missing: {raw[:500]}"


@step('I mark the business log')
def mark_business_log(context):
    context.log_mark = {raw for raw, _ in logs.business_lines()}


@step('a new business log line "{op:Q}" appears since the log mark within the job wait')
def new_log_line(context, op):
    op = R(context, op)
    seen = getattr(context, "log_mark", set())
    deadline = time.time() + config.JOB_WAIT
    while True:
        hits = [(raw, obj) for raw, obj in logs.business_lines() if op in raw and raw not in seen]
        if hits or time.time() >= deadline:
            break
        time.sleep(2)
    assert hits, f"no new business log line {op} within {config.JOB_WAIT} s"
    context.log_line = hits[-1]
