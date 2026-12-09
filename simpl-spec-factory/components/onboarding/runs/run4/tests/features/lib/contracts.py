"""Checks every canned stub answer against the neighbour's published OpenAPI (fixtures/contracts/), so that a
stub never breaks its contract (Off-boarding run 1 lesson): required fields, enums, types."""
import os
from functools import lru_cache

import jsonschema
import yaml

from .api import Failure

CONTRACTS = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "contracts")


@lru_cache(maxsize=None)
def _doc(name):
    with open(os.path.join(CONTRACTS, name)) as f:
        return yaml.safe_load(f)


def _validate(doc_name, schema_ref, value):
    doc = _doc(doc_name)
    schema = {"$ref": schema_ref, "components": doc["components"]}
    try:
        jsonschema.validate(value, schema, cls=jsonschema.Draft7Validator)
    except jsonschema.ValidationError as e:
        raise Failure(f"stub answer breaks {doc_name} {schema_ref}: {e.message}")


def _response_schema(doc_name, path, method, status):
    doc = _doc(doc_name)
    resp = doc["paths"][path][method]["responses"].get(str(status))
    if resp is None:
        return None
    if "$ref" in resp:
        resp = doc["components"]["responses"][resp["$ref"].split("/")[-1]]
    for media in resp.get("content", {}).values():
        return media["schema"]
    return None


def check_validator_schema(status, body):
    """Schema check only (a 400 without errors is valid for the contract; D22 makes it FAULT)."""
    schema = _response_schema("documentvalidator-v1.yaml", "/validate", "post", status)
    if schema is None:
        raise Failure(f"validator status {status} is not declared by documentvalidator-v1.yaml")
    _validate("documentvalidator-v1.yaml", schema["$ref"], body)


def check_validator_answer(status, body):
    """Document Validation API v1, POST /validate. 401 is not declared (the API declares OAuth2 only); its
    body is checked against ProblemDetail."""
    schema = _response_schema("documentvalidator-v1.yaml", "/validate", "post", status)
    if status == 401:
        _validate("documentvalidator-v1.yaml", "#/components/schemas/ProblemDetail", body)
        return
    if schema is None:
        raise Failure(f"validator status {status} is not declared by documentvalidator-v1.yaml")
    _validate("documentvalidator-v1.yaml", schema["$ref"], body)
    if status == 400 and not body.get("errors"):
        raise Failure("a REJECTED answer of the validator needs errors (D22)")


def check_idp_problem(status, body):
    """Identity Provider tier 1 v2, POST /participants error answers."""
    schema = _response_schema("identityprovider-tier1-v2.yaml", "/participants", "post", status)
    if schema is None:
        raise Failure(f"createParticipant does not declare status {status}")
    _validate("identityprovider-tier1-v2.yaml", schema["$ref"], body)


def check_all_fixtures():
    """Used by tools/check_stubs.py before hand-over."""
    import json
    base = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "stubs")

    def load(n):
        with open(os.path.join(base, n)) as f:
            return json.load(f)
    check_validator_answer(400, load("validator-400-rejected.json"))
    check_validator_answer(500, load("validator-500.json"))
    check_validator_answer(502, load("validator-502.json"))
    check_validator_answer(401, load("validator-401.json"))
    check_idp_problem(500, load("idp-500.json"))
    return ["validator-400-rejected.json", "validator-500.json", "validator-502.json", "validator-401.json",
            "idp-500.json"]
