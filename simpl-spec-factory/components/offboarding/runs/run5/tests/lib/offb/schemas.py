"""Schema checks against the decided contracts (fixtures/contracts, copies of the input files).

Used twice: every canned stub answer is validated against its neighbour's schema before it is handed to
WireMock (lesson of Off-boarding run 1), and the service's answers are validated against offboarding-v1.yaml.
"""
import copy
import os
import warnings

import yaml
from jsonschema import Draft7Validator

from . import config as C

from referencing import Registry, Resource
from referencing.jsonschema import DRAFT7

warnings.filterwarnings("ignore", category=DeprecationWarning)

FILES = {
    "offboarding": "offboarding-v1.openapi.yaml",
    "idp": "identityprovider-tier1-v2-offboarding-changes.yaml",
    "idp_published": "identityprovider-tier1-v2.yaml",
    "usersroles": "usersroles-tier1-v2.yaml",
    "contract": "contractmanager-active-contracts-v1.yaml",
    "catalogue": "catalogue-active-resource-descriptions-v1.yaml",
    "asyncapi": "offboarding-v1.asyncapi.yaml",
}

_docs = {}


def _strip(node, mode):
    """Drop writeOnly members from 'required' in responses (readOnly in requests), as OpenAPI 3.0 says."""
    if isinstance(node, dict):
        props = node.get("properties")
        if isinstance(props, dict) and isinstance(node.get("required"), list):
            flag = "writeOnly" if mode == "response" else "readOnly"
            node["required"] = [r for r in node["required"] if not (props.get(r) or {}).get(flag)]
        for v in node.values():
            _strip(v, mode)
    elif isinstance(node, list):
        for v in node:
            _strip(v, mode)


def doc(key, mode="response"):
    k = (key, mode)
    if k not in _docs:
        with open(os.path.join(C.FIXTURES, "contracts", FILES[key]), encoding="utf-8") as fh:
            d = yaml.safe_load(fh)
        d = _stringify_dates(d)
        d = copy.deepcopy(d)
        _strip(d, mode)
        d["$id"] = f"urn:offb-contract:{key}:{mode}"
        d.pop("$schema", None)
        _docs[k] = d
    return _docs[k]


def _stringify_dates(node):
    import datetime
    if isinstance(node, dict):
        return {k: _stringify_dates(v) for k, v in node.items()}
    if isinstance(node, list):
        return [_stringify_dates(v) for v in node]
    if isinstance(node, (datetime.date, datetime.datetime)):
        return node.isoformat()
    return node


def errors(key, pointer, instance, mode="response"):
    """List of messages; pointer like '#/components/schemas/Offboarding' or a full JSON pointer."""
    d = doc(key, mode)
    uri = d["$id"]
    registry = Registry().with_resource(uri, Resource.from_contents(d, default_specification=DRAFT7))
    schema = {"$ref": uri + pointer}
    validator = Draft7Validator(schema, registry=registry)
    return [f"{'/'.join(str(p) for p in e.absolute_path) or '<root>'}: {e.message}"
            for e in validator.iter_errors(instance)]


def check(key, pointer, instance, what, mode="response"):
    errs = errors(key, pointer, instance, mode)
    if errs:
        raise AssertionError(f"{what} does not match {FILES[key]} {pointer}: " + "; ".join(errs[:8]))


def response_schema_pointer(key, path, method, status):
    """JSON pointer of the application/json schema of a response in the published file."""
    esc = path.replace("~", "~0").replace("/", "~1")
    d = doc(key)
    resp = d["paths"][path][method]["responses"][str(status)]
    if "$ref" in resp:
        base = resp["$ref"]
        return base + "/content/application~1json/schema"
    return f"#/paths/{esc}/{method}/responses/{status}/content/application~1json/schema"
