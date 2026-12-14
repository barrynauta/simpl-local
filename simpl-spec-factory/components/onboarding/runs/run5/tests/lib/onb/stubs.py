"""WireMock stubs of the services Onboarding calls (build profile 'stubs', decision E6).

The suite loads its own mappings (metadata suite=onboarding-tests) over whatever the build's stack
pre-loads, so every canned answer is the one checked here against the neighbour's published contract
(fixtures/contracts/). Paths match with any prefix ('.*/tier1/v2/...' style), because the base URL the
build gives each neighbour is the build's choice.

Not stubbed here: the eIDAS user-info endpoint of the EIDAS_DEMO integration. Its path is not in the
inputs; the build's stack provides it. Scenarios read what it gave through the Onboarding API.
"""
import copy
import json
import os
import time
import uuid

import requests

from . import config

SUITE = "onboarding-tests"
HERE = os.path.dirname(os.path.abspath(__file__))
CONTRACTS = os.path.join(HERE, "..", "..", "fixtures", "contracts")
STUB_DIR = os.path.join(HERE, "..", "..", "fixtures", "stubs")

IDENTITY_ATTRIBUTE_CODES = ["ONB_TEST_ALPHA", "ONB_TEST_BETA", "ONB_TEST_GAMMA", "ONB_TEST_DELTA"]
PARTICIPANT_ID = "5f0c7a1e-3b9d-4c2a-9e61-0a7d4b2c9f10"
CREDENTIAL_ID = "zPPJ4TbEd8xNJPkdmePpAsamcKEQf8nxAMa7vw58Fc7eEtAzMrRDLA4oWNETGzrpcwsoQ5Gw"[:64]  # the IdP contract example (maxLength 64)
TIMESTAMP = "2026-12-01T10:00:00Z"

CSR_PEM = ("-----BEGIN CERTIFICATE REQUEST-----\n"
           "MIICxTCCAa0CAQAwTDELMAkGA1UEBhMCVVMxCzAJBgNVBAgMAkNBMQ8wDQYDVQQH\n"
           "-----END CERTIFICATE REQUEST-----\n")
CERT_PEM = ("-----BEGIN CERTIFICATE-----\n"
            "MIIBszCCAVmgAwIBAgIUQnVpbGQtdGVzdC1jZXJ0aWZpY2F0ZTAKBggqhkjOPQQD\n"
            "-----END CERTIFICATE-----\n")

# ---------------------------------------------------------------- canned answers (contract-checked)

PARTICIPANT_RESPONSE = {
    "id": PARTICIPANT_ID, "organization": "Onboarding test organisation", "tierOnePublicKey": "MCowBQYDK2VwAyEAtestkey",
    "contactEmail": "contact@example.org", "isAuthority": False,
    "creationTimestamp": TIMESTAMP, "updateTimestamp": TIMESTAMP,
    "credential": {"status": "VALID", "lastStatusChangeDate": TIMESTAMP, "issuanceDate": TIMESTAMP,
                   "expiryDate": "2070-01-23T14:00:00Z", "credentialId": CREDENTIAL_ID, "content": CERT_PEM},
}

_PARTICIPANT_REF = {"id": PARTICIPANT_ID, "organization": "Onboarding test organisation",
                    "tierOnePublicKey": "MCowBQYDK2VwAyEAtestkey", "creationTimestamp": TIMESTAMP,
                    "updateTimestamp": TIMESTAMP}

CREDENTIAL_DETAIL = {"status": "VALID", "lastStatusChangeDate": TIMESTAMP, "issuanceDate": TIMESTAMP,
                     "expiryDate": "2070-01-23T14:00:00Z", "credentialId": CREDENTIAL_ID, "content": CERT_PEM,
                     "participant": _PARTICIPANT_REF}

CSR_RESPONSE = {"commonName": "participant1", "organization": "Onboarding test organisation",
                "organizationalUnit": "IT", "country": "BE", "csr": CSR_PEM}

CREDENTIALS_PAGE_NO_CSR = {"self": "/participants/" + PARTICIPANT_ID + "/credentials?page=0&pageSize=10",
                           "pageSize": 10, "page": 0, "total": 0, "renew": {"requested": False}, "items": []}
CREDENTIALS_PAGE_WITH_CSR = {**CREDENTIALS_PAGE_NO_CSR, "installedCSR": CSR_RESPONSE}

IDENTITY_ATTRIBUTE_PAGE = {
    "self": "/identityAttributes?enabled=true&unpaged=true", "pageSize": len(IDENTITY_ATTRIBUTE_CODES), "page": 0,
    "total": len(IDENTITY_ATTRIBUTE_CODES),
    "items": [{"id": str(uuid.uuid5(uuid.NAMESPACE_URL, "onb-ia-" + c)), "code": c, "name": c.replace("_", " ").title(),
               "assignableToRoles": False, "enabled": True, "public": True, "federable": False,
               "creationTimestamp": TIMESTAMP, "updateTimestamp": TIMESTAMP, "used": False, "right": False,
               "builtIn": False} for c in IDENTITY_ATTRIBUTE_CODES],
}

VALIDATOR_REJECTED = {"type": "/error/invalid-document", "title": "Uploaded document is invalid", "status": 400,
                      "errors": [{"code": "DOC_CONTENT_INVALID", "documentName": "document",
                                  "message": "Rejected by the validation stub"}]}
VALIDATOR_BAD_REQUEST = {"type": "/error/bad-request", "title": "Bad request", "status": 400}
VALIDATOR_ERROR = {"type": "/error/internal-server-error",
                   "title": "An unknown error occurred while validating the document", "status": 500}
VALIDATOR_BAD_GATEWAY = {"type": "/error/gateway-timeout", "title": "Validation service did not respond",
                         "status": 502}
VALIDATOR_UNAUTHORIZED = {"type": "/error/unauthorized", "title": "Unauthorized", "status": 401}
PROBLEM_CONFLICT = {"type": "urn:problem-type:simpl:conflict", "title": "Conflict", "status": 409,
                    "detail": "Participant already exists"}
PROBLEM_ERROR = {"type": "urn:problem-type:simpl:internalServerError", "title": "Internal Server Error",
                 "status": 500, "detail": "stub failure"}
PROBLEM_NOT_FOUND = {"type": "urn:problem-type:simpl:notFound", "title": "Not Found", "status": 404,
                     "detail": "Participant not found"}

# (contract file, schema name, body) of every canned answer
CANNED = [
    ("identityprovider-tier1-v2.yaml", "ParticipantDetailResponse", PARTICIPANT_RESPONSE),
    ("identityprovider-tier1-v2.yaml", "CredentialDetailResponse", CREDENTIAL_DETAIL),
    ("identityprovider-tier1-v2.yaml", "CsrResponse", CSR_RESPONSE),
    ("identityprovider-tier1-v2.yaml", "CredentialsPagedResponse", CREDENTIALS_PAGE_NO_CSR),
    ("identityprovider-tier1-v2.yaml", "CredentialsPagedResponse", CREDENTIALS_PAGE_WITH_CSR),
    ("securityattributesprovider-tier1-v2.yaml", "IdentityAttributePagedResponse", IDENTITY_ATTRIBUTE_PAGE),
    ("documentvalidator-v1.yaml", "ValidationErrorResponse", VALIDATOR_REJECTED),
    ("documentvalidator-v1.yaml", "ValidationErrorResponse", VALIDATOR_BAD_REQUEST),
    ("documentvalidator-v1.yaml", "ProblemDetail", VALIDATOR_ERROR),
    ("documentvalidator-v1.yaml", "ProblemDetail", VALIDATOR_BAD_GATEWAY),
    ("documentvalidator-v1.yaml", "ProblemDetail", VALIDATOR_UNAUTHORIZED),
    ("identityprovider-tier1-v2.yaml", "Problem", PROBLEM_CONFLICT),
    ("identityprovider-tier1-v2.yaml", "Problem", PROBLEM_ERROR),
    ("securityattributesprovider-tier1-v2.yaml", "Problem", PROBLEM_ERROR),
    ("securityattributesprovider-tier1-v2.yaml", "Problem", PROBLEM_NOT_FOUND),
]


# ---------------------------------------------------------------- contract check of the canned answers

def _load_yaml(name):
    import yaml
    with open(os.path.join(CONTRACTS, name)) as fh:
        return yaml.safe_load(fh)


def _inline(node, spec, depth=0):
    """OpenAPI 3.0 schema to a self-contained JSON schema: inline $ref, map nullable, drop formats."""
    if depth > 40:
        return {}
    if isinstance(node, list):
        return [_inline(x, spec, depth + 1) for x in node]
    if not isinstance(node, dict):
        return node
    if "$ref" in node:
        target = spec
        for part in node["$ref"].lstrip("#/").split("/"):
            target = target[part]
        return _inline(target, spec, depth + 1)
    out = {}
    for key, value in node.items():
        if key in ("example", "examples", "description", "format", "discriminator", "xml", "deprecated",
                   "readOnly", "writeOnly", "x-microcks-refs", "externalDocs"):
            continue
        if key == "nullable":
            continue
        out[key] = _inline(value, spec, depth + 1)
    if node.get("nullable") and "type" in out:
        out["type"] = [out["type"], "null"]
    return out


def contract_schema(contract_file, schema_name):
    spec = _load_yaml(contract_file)
    return _inline(spec["components"]["schemas"][schema_name], spec)


def validate_canned():
    """Every canned answer against its contract schema; returns a list of problems (empty = all valid)."""
    import jsonschema
    problems = []
    for contract_file, schema_name, body in CANNED:
        schema = contract_schema(contract_file, schema_name)
        for err in jsonschema.Draft7Validator(schema).iter_errors(body):
            problems.append(f"{contract_file} {schema_name}: {err.message} at {list(err.path)}")
    return problems


# ---------------------------------------------------------------- WireMock admin

def _admin(method, path, **kw):
    return requests.request(method, config.STUBS_URL + "/__admin" + path, timeout=config.HTTP_TIMEOUT, **kw)


def available():
    try:
        return _admin("GET", "/mappings?limit=1").status_code == 200
    except requests.RequestException:
        return False


def add_mapping(mapping, scenario_tag=None):
    m = copy.deepcopy(mapping)
    meta = m.setdefault("metadata", {})
    meta["suite"] = SUITE
    if scenario_tag:
        meta["scenario"] = scenario_tag
    resp = _admin("POST", "/mappings", json=m)
    if resp.status_code not in (200, 201):
        raise AssertionError(f"WireMock refused a mapping: {resp.status_code} {resp.text[:300]}")
    return resp.json().get("id")


def remove_mapping(mapping_id):
    _admin("DELETE", f"/mappings/{mapping_id}")


def remove_by_metadata(key, value):
    _admin("POST", "/mappings/remove-by-metadata",
           json={"matchesJsonPath": {"expression": f"$.{key}", "equalTo": value}})


def _json_response(status, body, extra=None):
    resp = {"status": status, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    if extra:
        resp.update(extra)
    return resp


def base_mappings():
    """The suite's default answers of the neighbours (priority 5; scenario overrides use priority 1)."""
    return [
        {"priority": 5, "request": {"method": "POST", "urlPathPattern": "(.*)/participants"},
         "response": _json_response(201, PARTICIPANT_RESPONSE)},
        {"priority": 5, "request": {"method": "GET", "urlPathPattern": "(.*)/identityAttributes"},
         "response": _json_response(200, IDENTITY_ATTRIBUTE_PAGE)},
        {"priority": 5, "request": {"method": "PUT", "urlPathPattern": "(.*)/participants/[^/]+/identityAttributes"},
         "response": {"status": 204}},
        {"priority": 5, "scenarioName": "onb-csr", "requiredScenarioState": "Started",
         "request": {"method": "GET", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
         "response": _json_response(200, CREDENTIALS_PAGE_NO_CSR)},
        {"priority": 5, "scenarioName": "onb-csr", "requiredScenarioState": "CSR uploaded",
         "request": {"method": "GET", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
         "response": _json_response(200, CREDENTIALS_PAGE_WITH_CSR)},
        {"priority": 5, "scenarioName": "onb-csr", "newScenarioState": "CSR uploaded",
         "request": {"method": "PUT", "urlPathPattern": "(.*)/participants/[^/]+/csr"},
         "response": _json_response(201, CSR_RESPONSE)},
        {"priority": 5, "request": {"method": "POST", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
         "response": _json_response(200, CREDENTIAL_DETAIL)},
        {"priority": 5, "request": {"method": "GET", "urlPathPattern": "(.*)/credentials/[^/]+"},
         "response": _json_response(200, CREDENTIAL_DETAIL)},
    ]


def install_base():
    remove_by_metadata("suite", SUITE)
    for m in base_mappings():
        add_mapping(m)
    _admin("POST", "/scenarios/reset")


def write_mapping_files():
    """The base mappings as WireMock files too (fixtures/stubs/), for a stack that loads files at start."""
    os.makedirs(STUB_DIR, exist_ok=True)
    for i, m in enumerate(base_mappings()):
        m = copy.deepcopy(m)
        m["metadata"] = {"suite": SUITE}
        with open(os.path.join(STUB_DIR, f"onb-{i:02d}.json"), "w") as fh:
            json.dump(m, fh, indent=2)


# ---------------------------------------------------------------- scenario overrides

def fail_participant_creation(context, status=None, fault=None):
    """Identity Provider participant creation answers an error status, or a connection fault."""
    if fault:
        response = {"fault": fault}
    elif status == 409:
        response = {"status": 409, "headers": {"Content-Type": "application/problem+json"}, "jsonBody": PROBLEM_CONFLICT}
    else:
        response = {"status": status, "headers": {"Content-Type": "application/problem+json"},
                    "jsonBody": {**PROBLEM_ERROR, "status": status}}
    _scenario_mapping(context, {"priority": 1, "request": {"method": "POST", "urlPathPattern": "(.*)/participants"},
                                "response": response})


def fail_attribute_assignment(context, status=None, fault=None):
    if fault:
        response = {"fault": fault}
    else:
        body = PROBLEM_NOT_FOUND if status == 404 else {**PROBLEM_ERROR, "status": status}
        response = {"status": status, "headers": {"Content-Type": "application/problem+json"}, "jsonBody": body}
    _scenario_mapping(context, {"priority": 1, "request": {
        "method": "PUT", "urlPathPattern": "(.*)/participants/[^/]+/identityAttributes"}, "response": response})


def _scenario_mapping(context, mapping):
    mid = add_mapping(mapping, scenario_tag=context.rid)
    context.add_cleanup(remove_mapping, mid)
    return mid


def validation_path(context, key):
    return f"/validation/{context.rid}-{key}"


def validation_uri(context, key):
    return config.STUBS_INTERNAL_URL + validation_path(context, key)


_VALIDATOR_BEHAVIOUR = {
    "ok": (204, None), "success": (204, None),
    "reject": (400, VALIDATOR_REJECTED), "rejected": (400, VALIDATOR_REJECTED),
    "fault": (500, VALIDATOR_ERROR), "error": (500, VALIDATOR_ERROR),
    "badrequest": (400, VALIDATOR_BAD_REQUEST), "gateway": (502, VALIDATOR_BAD_GATEWAY),
}


def set_validator(context, key, status=None, body=None, delay_ms=0, outcome=None):
    """The validation stub at validationUri {VALIDATION:key}: POST .../v1/validate answers as asked.
    Without a bearer token it answers 401 (build profile: the stub checks the client-credentials token, D22)."""
    if outcome:
        status, body = {"SUCCESS": (204, None), "REJECTED": (400, VALIDATOR_REJECTED),
                        "FAULT": (500, VALIDATOR_ERROR)}[outcome.upper()]
    if status is None:
        status, body = _VALIDATOR_BEHAVIOUR.get(key.split("-")[0].lower(), (204, None))
    if status in (400, 500, 502) and body is None:
        body = {400: VALIDATOR_REJECTED, 500: VALIDATOR_ERROR, 502: VALIDATOR_BAD_GATEWAY}[status]
    path = validation_path(context, key) + "/v1/validate"
    old = context.validator_mappings.pop(key, [])
    for mid in old:
        remove_mapping(mid)
    response = {"status": status}
    if body is not None:
        response.update({"headers": {"Content-Type": "application/json"}, "jsonBody": body})
    if delay_ms:
        response["fixedDelayMilliseconds"] = int(delay_ms)
    ids = [
        _scenario_mapping(context, {"priority": 1, "request": {
            "method": "POST", "urlPath": path, "headers": {"Authorization": {"matches": "Bearer .+"}}},
            "response": response}),
        _scenario_mapping(context, {"priority": 2, "request": {"method": "POST", "urlPath": path},
                                    "response": _json_response(401, VALIDATOR_UNAUTHORIZED)}),
    ]
    context.validator_mappings[key] = ids


# ---------------------------------------------------------------- journal

def journal_mark(context):
    """Remember the requests already in the journal, so later checks count only newer calls."""
    resp = _admin("GET", "/requests")
    ids = set()
    if resp.status_code == 200:
        ids = {r.get("id") for r in resp.json().get("requests", [])}
    context.journal_mark = ids


def find_requests(method, url_path_pattern):
    """Serve events of the journal (each has an 'id' and a 'request') for a method and a path regex."""
    import re
    resp = _admin("GET", "/requests")
    if resp.status_code != 200:
        raise AssertionError(f"WireMock journal not readable: {resp.status_code} {resp.text[:200]}")
    rx = re.compile(url_path_pattern)
    out = []
    for event in resp.json().get("requests", []):
        req = event.get("request", {})
        path = (req.get("url") or "").split("?")[0]
        if req.get("method") == method and rx.fullmatch(path):
            out.append(event)
    return out


def calls_since_mark(context, method, url_path_pattern, wait=2.0, expect_some=True):
    """Calls after the mark. Polls up to `wait` seconds, because parallel calls reach the journal late."""
    mark = getattr(context, "journal_mark", None)
    if mark is None:
        raise AssertionError("no journal mark set in this scenario")
    deadline = time.time() + wait
    while True:
        found = [r for r in find_requests(method, url_path_pattern) if r.get("id") not in mark]
        if (found and expect_some) or time.time() >= deadline:
            return found
        time.sleep(0.25)
