"""Small helpers: ids, polling, hashing, dates, problem checks."""
import datetime as dt
import hashlib
import re
import time
import uuid

from . import config as C

_counter = [0]
RUN_ID = uuid.uuid4().hex[:8]


def next_n():
    _counter[0] += 1
    return _counter[0]


def uid(prefix="id"):
    """An id that matches ^[A-Za-z0-9:-]{1,128}$ and is unique per run and call."""
    return "%s-%s-%d-%s" % (prefix, RUN_ID, next_n(), uuid.uuid4().hex[:6])


def sha256_hex(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def html_for(label):
    return "<table><tr><th>Resource</th><td>%s</td></tr></table>" % label


def now_utc():
    return dt.datetime.now(dt.timezone.utc)


def iso(t):
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def iso_in(seconds):
    return iso(now_utc() + dt.timedelta(seconds=seconds))


RFC3339_Z = re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$")
UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


def parse_dt(s):
    s = s.replace("Z", "+00:00")
    return dt.datetime.fromisoformat(s)


def poll(fn, timeout=None, interval=None, desc="condition"):
    """Call fn until it returns a truthy value; return it. Raise AssertionError on timeout."""
    timeout = C.POLL_TIMEOUT if timeout is None else timeout
    interval = C.POLL_INTERVAL if interval is None else interval
    end = time.time() + timeout
    last = None
    while True:
        try:
            last = fn()
        except Exception as exc:  # a read that fails while polling is tried again
            last = None
            err = exc
        if last:
            return last
        if time.time() >= end:
            raise AssertionError("timed out after %ss waiting for %s" % (timeout, desc))
        time.sleep(interval)


def poll_false(fn, seconds, interval=0.5):
    """Check that fn stays falsy for `seconds` (used for 'not called')."""
    end = time.time() + seconds
    while time.time() < end:
        if fn():
            return False
        time.sleep(interval)
    return not fn()


def lookup(obj, dotted):
    """Read a dotted path out of nested dicts and lists ('a.b.0.c'); returns (found, value)."""
    cur = obj
    for part in dotted.split("."):
        if isinstance(cur, dict) and part in cur:
            cur = cur[part]
        elif isinstance(cur, list) and part.isdigit() and int(part) < len(cur):
            cur = cur[int(part)]
        else:
            return False, None
    return True, cur


def has_null(obj):
    if obj is None:
        return True
    if isinstance(obj, dict):
        return any(has_null(v) for v in obj.values())
    if isinstance(obj, list):
        return any(has_null(v) for v in obj)
    return False
