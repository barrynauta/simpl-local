"""Contract validation: every stub answer is checked against the neighbour's schema before it is sent,
and every answer of the component against offboarding-v1.yaml."""
import os

import jsonschema
import yaml

from . import config

DIR = os.path.join(os.path.dirname(__file__), "..", "fixtures", "contracts")
FILES = {
    "offb": "offboarding-v1.yaml",
    "idp": "identityprovider-tier1-v2-offboarding-changes.yaml",
    "idp-pub": "identityprovider-tier1-v2.yaml",
    "catalogue": "catalogue-active-resource-descriptions-v1.yaml",
    "cm": "contractmanager-active-contracts-v1.yaml",
    "users": "usersroles-tier1-v2.yaml",
}
_docs = {}


def doc(key):
    if key not in _docs:
        with open(os.path.join(DIR, FILES[key])) as f:
            _docs[key] = yaml.safe_load(f)
    return _docs[key]


def validate(key, schema, instance, what=None):
    d = doc(key)
    s = {"$ref": "#/components/schemas/" + schema, "components": d["components"]}
    errs = sorted(jsonschema.Draft7Validator(s).iter_errors(instance), key=lambda e: list(e.path))
    if errs:
        e = errs[0]
        raise AssertionError("%s breaks %s/%s: %s at %s" % (what or "body", key, schema, e.message[:300],
                                                            "/".join(str(x) for x in e.path)))


def stub_check(key, schema, body, what):
    if config.VALIDATE_STUBS:
        validate(key, schema, body, "stub answer " + what)
    return body
