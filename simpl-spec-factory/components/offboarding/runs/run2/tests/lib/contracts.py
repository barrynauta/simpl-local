"""Validation of canned stub answers and of the component's answers against the contract schemas."""
import json, os
from jsonschema import Draft7Validator

_DIR = os.path.join(os.path.dirname(__file__), "..", "fixtures", "contracts")
_defs = {}

def _load(name):
    if name not in _defs:
        defs = json.load(open(os.path.join(_DIR, name + ".json")))["definitions"]
        # an answer never carries a writeOnly member (for example password): it is not required in answers
        for d in defs.values():
            wo = [k for k, v in (d.get("properties") or {}).items() if isinstance(v, dict) and v.get("writeOnly")]
            if wo and "required" in d:
                d["required"] = [r for r in d["required"] if r not in wo]
        _defs[name] = defs
    return _defs[name]

def errors(contract, definition, body):
    schema = {"$ref": "#/definitions/" + definition, "definitions": _load(contract)}
    return [f"{'/'.join(map(str, e.absolute_path))}: {e.message}" for e in Draft7Validator(schema).iter_errors(body)]

def check(contract, definition, body):
    """Raises when a canned answer would break its contract (Off-boarding run 1 lost every scenario to this)."""
    errs = errors(contract, definition, body)
    if errs:
        raise AssertionError(f"stub answer breaks {contract}#{definition}: {errs[:4]} in {json.dumps(body)[:300]}")
    return body

TIER1_USERS = {"type": "object", "required": ["participantId", "userIds", "recordedBy"], "additionalProperties": False,
               "properties": {"participantId": {"type": "string"}, "userIds": {"type": "array", "items": {"type": "string"}},
                              "recordedBy": {"enum": ["ONBOARDING", "BACKFILL"]}}}

def check_tier1_users(body):
    errs = [e.message for e in Draft7Validator(TIER1_USERS).iter_errors(body)]
    if errs:
        raise AssertionError(f"stub answer breaks the Onboarding tier1Users shape: {errs}")
    return body
