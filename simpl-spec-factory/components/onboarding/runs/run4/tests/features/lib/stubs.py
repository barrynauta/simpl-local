"""WireMock control for the neighbours the scenarios need to steer: the external validation service (D22) and
failures of the Identity Provider on approval (D17). Every canned answer is checked against the neighbour's
published contract before it is registered (contracts.py)."""
import json
import os

import requests

from . import config as C
from . import contracts
from .api import Failure

FIXTURES = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "stubs")


def fixture(name):
    with open(os.path.join(FIXTURES, name)) as f:
        return json.load(f)


def admin(method, path, body=None):
    r = requests.request(method, C.STUBS_URL + "/__admin" + path, json=body, timeout=C.HTTP_TIMEOUT)
    if r.status_code >= 300:
        raise Failure(f"WireMock admin {method} {path}: {r.status_code} {r.text[:300]}")
    return r.json() if r.text.strip() else {}


def register(context, mapping):
    created = admin("POST", "/mappings", mapping)
    context.cleanup.append(("mapping", created["id"]))
    return created["id"]


def remove(mapping_id):
    try:
        requests.delete(C.STUBS_URL + "/__admin/mappings/" + mapping_id, timeout=C.HTTP_TIMEOUT)
    except requests.RequestException:
        pass


# ---------------------------------------------------------------- Document Validation API v1 (D22)

VALIDATOR_ANSWERS = ("success", "rejected", "fault", "bad-gateway", "slow-success", "slow-fault",
                     "rejected-without-errors", "timeout")
# D22: read timeout 10 s; the 'timeout' answer comes later than that.
TIMEOUT_DELAY_MS = 12000


def validator_path(context, rule_name):
    return f"/validator/{context.rid}-{rule_name}"


def validator_uri(context, rule_name):
    return C.STUBS_INTERNAL_URL + validator_path(context, rule_name)


def set_validator(context, rule_name, answer, document_name="document"):
    """POST {validationUri}/v1/validate answers as asked when a bearer token is sent, and 401 without one
    (D22: the build authenticates with client credentials of onboarding-sa; the stub checks it)."""
    if answer not in VALIDATOR_ANSWERS:
        raise Failure(f"unknown validator answer {answer}")
    path = validator_path(context, rule_name) + "/v1/validate"
    for mid in context.validator_mappings.pop(rule_name, []):
        remove(mid)
    if answer.endswith("success"):
        response = {"status": 204}
    elif answer == "rejected":
        body = fixture("validator-400-rejected.json")
        body["errors"][0]["documentName"] = document_name
        contracts.check_validator_answer(400, body)
        response = {"status": 400, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    elif answer == "rejected-without-errors":
        # D22: a 400 without errors is FAULT. The contract makes errors optional (ValidationErrorResponse).
        body = {k: v for k, v in fixture("validator-400-rejected.json").items() if k != "errors"}
        contracts.check_validator_schema(400, body)
        response = {"status": 400, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    elif answer == "timeout":
        response = {"status": 204, "fixedDelayMilliseconds": TIMEOUT_DELAY_MS}
    elif answer == "bad-gateway":
        body = fixture("validator-502.json")
        contracts.check_validator_answer(502, body)
        response = {"status": 502, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    else:
        body = fixture("validator-500.json")
        contracts.check_validator_answer(500, body)
        response = {"status": 500, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    if answer.startswith("slow"):
        response["fixedDelayMilliseconds"] = C.SLOW_VALIDATOR_MS
    unauth = fixture("validator-401.json")
    contracts.check_validator_answer(401, unauth)
    ids = [
        register(context, {"priority": 1, "request": {"method": "POST", "urlPath": path,
                                                      "headers": {"Authorization": {"matches": "Bearer .+"}}},
                           "response": response}),
        register(context, {"priority": 2, "request": {"method": "POST", "urlPath": path},
                           "response": {"status": 401, "headers": {"Content-Type": "application/json"},
                                        "jsonBody": unauth}}),
    ]
    context.validator_mappings[rule_name] = ids


def validator_calls(context, rule_name):
    found = admin("POST", "/requests/find", {"method": "POST",
                                             "urlPath": validator_path(context, rule_name) + "/v1/validate"})
    return found.get("requests", [])


# ---------------------------------------------------------------- Identity Provider tier 1 v2, createParticipant (D17)

def fail_participant_creation(context, organization, how):
    """A higher priority mapping for POST .../participants whose body names this scenario's organisation only."""
    request = {"method": "POST", "urlPathPattern": ".*/participants",
               "bodyPatterns": [{"matchesJsonPath": {"expression": "$.organization", "equalTo": organization}}]}
    if how == "unreachable":
        response = {"fault": "CONNECTION_RESET_BY_PEER"}
    else:
        status = int(how)
        body = fixture("idp-500.json") if status == 500 else fixture("idp-500.json") | {"status": status}
        contracts.check_idp_problem(status, body)
        response = {"status": status, "headers": {"Content-Type": "application/problem+json"}, "jsonBody": body}
    register(context, {"priority": 1, "request": request, "response": response})


# ---------------------------------------------------------------- reading what the stack's own stubs answer

def mappings():
    return admin("GET", "/mappings?limit=2000").get("mappings", [])


def _codes(obj, out):
    if isinstance(obj, dict):
        if isinstance(obj.get("code"), str) and obj["code"]:
            out.append(obj["code"])
        for v in obj.values():
            _codes(v, out)
    elif isinstance(obj, list):
        for v in obj:
            _codes(v, out)


def identity_attribute_codes():
    """Codes the Security Attributes Provider stub offers: from VALID_IDENTITY_ATTRIBUTE_CODES, else from the
    WireMock mappings whose URL names identity attributes (body inline, or fetched from the stub itself)."""
    if C.VALID_IDENTITY_ATTRIBUTE_CODES:
        return list(C.VALID_IDENTITY_ATTRIBUTE_CODES)
    codes = []
    for m in mappings():
        req = m.get("request", {})
        url = req.get("url") or req.get("urlPath") or req.get("urlPattern") or req.get("urlPathPattern") or ""
        if "ttribute" not in url or req.get("method", "GET") not in ("GET", "ANY"):
            continue
        resp = m.get("response", {})
        body = resp.get("jsonBody")
        if body is None and resp.get("body"):
            try:
                body = json.loads(resp["body"])
            except ValueError:
                body = None
        if body is None and (req.get("url") or req.get("urlPath")):
            try:
                r = requests.get(C.STUBS_URL + (req.get("url") or req.get("urlPath")), timeout=C.HTTP_TIMEOUT)
                body = r.json()
            except (requests.RequestException, ValueError):
                body = None
        _codes(body, codes)
    codes = sorted(set(codes))
    if not codes:
        raise Failure("no identity attribute codes found in the WireMock mappings; set VALID_IDENTITY_ATTRIBUTE_CODES")
    return codes
