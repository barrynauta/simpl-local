"""Checks of the one error format (decision D4) and of error sanitisation."""
import re

PROBLEM_TYPE_PREFIX = "urn:problem-type:simpl:onboarding:"
MEMBERS = {"type", "title", "status", "detail", "instance"}
INSTANCE_RE = re.compile(r"^urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

# Signs of a leaked internal (D4: no stack trace, class name, SQL or upstream body).
LEAK_PATTERNS = [
    re.compile(r"\bat [a-z]+(\.[a-zA-Z0-9_$]+){2,}\("),     # Java stack frame
    re.compile(r"\b(java|javax|jakarta|org\.springframework|org\.hibernate|com\.fasterxml)\.[a-zA-Z]"),
    re.compile(r"\b[A-Z][A-Za-z]+(Exception|Error)\b"),
    # SQL only in its clear upper-case form, so ordinary words in a detail do not match.
    re.compile(r"\b(SELECT\b.+\bFROM|INSERT INTO|UPDATE\b.+\bSET|DELETE FROM)\b"),
    re.compile(r"\bSQLState\b|\bORA-\d+|\bPSQLException\b|\bpostgres", re.IGNORECASE),
    re.compile(r"__admin|wiremock", re.IGNORECASE),
]


def media_type(resp):
    return resp.headers.get("Content-Type", "").split(";")[0].strip().lower()


def assert_no_leak(text):
    for pattern in LEAK_PATTERNS:
        match = pattern.search(text or "")
        assert not match, f"error body leaks an internal detail ({pattern.pattern!r}): {text[:400]}"


def assert_problem(resp, status, ptype=None, ptypes=None):
    """Status, media type, exact member set, type URN, status member, instance URN."""
    assert resp.status_code == status, (
        f"expected HTTP {status}, got {resp.status_code}: {resp.text[:500]}")
    assert media_type(resp) == "application/problem+json", (
        f"expected application/problem+json, got {resp.headers.get('Content-Type')!r}")
    body = resp.json()
    assert isinstance(body, dict), f"problem body is not an object: {resp.text[:300]}"
    assert set(body.keys()) == MEMBERS, f"problem members {sorted(body.keys())} != {sorted(MEMBERS)}"
    assert body["status"] == status, f"problem status {body['status']!r} != {status}"
    assert isinstance(body["title"], str) and body["title"].strip(), "problem title is empty"
    assert isinstance(body["detail"], str), "problem detail is not a string"
    assert INSTANCE_RE.match(str(body["instance"])), f"instance {body['instance']!r} is not urn:uuid:<uuid>"
    allowed = [ptype] if ptype else list(ptypes or [])
    if allowed:
        expected = [PROBLEM_TYPE_PREFIX + t for t in allowed]
        assert body["type"] in expected, f"problem type {body['type']!r} not in {expected}"
    else:
        assert str(body["type"]).startswith(PROBLEM_TYPE_PREFIX), f"problem type {body['type']!r}"
    assert_no_leak(resp.text)
    return body


def assert_detail_contains(resp, text):
    detail = resp.json().get("detail") or ""
    assert text.lower() in detail.lower(), f"problem detail {detail!r} does not contain {text!r}"
