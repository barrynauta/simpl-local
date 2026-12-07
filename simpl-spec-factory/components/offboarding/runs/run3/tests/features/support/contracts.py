"""Contract schemas of the component and its neighbours, from fixtures/contracts."""
import os
import re

import yaml
from jsonschema import Draft7Validator

_DIR = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "contracts")
_docs = {}
_Loader = getattr(yaml, "CSafeLoader", yaml.SafeLoader)


def doc(name):
    if name not in _docs:
        with open(os.path.join(_DIR, name)) as f:
            _docs[name] = yaml.load(f, Loader=_Loader)
    return _docs[name]


FILES = {
    "offb": "offboarding-v1.yaml",
    "idp": "identityprovider-tier1-v2-offboarding-changes.yaml",
    "idp_pub": "identityprovider-tier1-v2.yaml",
    "ur": "usersroles-tier1-v2.yaml",
    "cat": "catalogue-active-resource-descriptions-v1.yaml",
    "cm": "contractmanager-active-contracts-v1.yaml",
    "async": "asyncapi-offboarding-v1.yaml",
}


def validator(file_key, schema_name):
    d = doc(FILES[file_key])
    root = {"$ref": "#/components/schemas/" + schema_name, "components": d["components"]}
    return Draft7Validator(root)


def errors(file_key, schema_name, instance):
    return sorted(validator(file_key, schema_name).iter_errors(instance), key=lambda e: list(e.path))


def check(file_key, schema_name, instance, what=""):
    errs = errors(file_key, schema_name, instance)
    if errs:
        raise AssertionError("%s does not match %s/%s: %s" % (
            what or "value", file_key, schema_name,
            "; ".join("%s: %s" % ("/".join(str(p) for p in e.path), e.message[:160]) for e in errs[:4])))


UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
