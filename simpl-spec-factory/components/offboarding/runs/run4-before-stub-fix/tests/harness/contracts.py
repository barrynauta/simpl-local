"""Validate canned stub answers and service answers against the decided and published contracts."""
import copy
import os

import jsonschema
import yaml

HERE = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "fixtures", "contracts")
_docs = {}


def doc(name):
    if name not in _docs:
        with open(os.path.join(HERE, name + ".yaml")) as fh:
            _docs[name] = yaml.safe_load(fh)
    return _docs[name]


def _strip_write_only_required(node):
    """A response never carries a writeOnly property (published User.password), so it is not required there."""
    if isinstance(node, dict):
        props = node.get("properties", {})
        if "required" in node and isinstance(node["required"], list):
            wo = [k for k, v in props.items() if isinstance(v, dict) and v.get("writeOnly")]
            node["required"] = [k for k in node["required"] if k not in wo]
        for v in node.values():
            _strip_write_only_required(v)
    elif isinstance(node, list):
        for v in node:
            _strip_write_only_required(v)


def validate(contract, schema, instance, response=True):
    """Raise AssertionError when instance does not match components.schemas[schema] of the contract file."""
    d = doc(contract)
    components = copy.deepcopy(d["components"])
    if response:
        _strip_write_only_required(components)
    wrapper = {"$ref": "#/components/schemas/" + schema, "components": components}
    validator = jsonschema.Draft7Validator(wrapper)
    errors = sorted(validator.iter_errors(instance), key=lambda e: list(e.path))
    if errors:
        raise AssertionError(
            "%s/%s: %s (at %s)" % (contract, schema, errors[0].message[:300], "/".join(str(p) for p in errors[0].path))
        )
