"""Schema validation of stub answers (before they are installed) and of the service's answers."""
import os
import yaml
from jsonschema import Draft4Validator, FormatChecker

DIR = os.path.join(os.path.dirname(__file__), "..", "fixtures", "contracts")
_docs = {}


def doc(name):
    if name not in _docs:
        with open(os.path.join(DIR, name)) as f:
            _docs[name] = yaml.safe_load(f)
    return _docs[name]


def _inline(node, name, depth=0):
    if depth > 80:
        return {}
    if isinstance(node, list):
        return [_inline(n, name, depth + 1) for n in node]
    if not isinstance(node, dict):
        return node
    if "$ref" in node:
        file, _, pointer = node["$ref"].partition("#")
        target_name = name if not file else os.path.basename(file)
        if not os.path.exists(os.path.join(DIR, target_name)):
            # a changes file that points at the published file
            target_name = "idp-tier1-published.yaml"
        target = doc(target_name)
        for part in pointer.strip("/").split("/"):
            target = target[part]
        return _inline(target, target_name, depth + 1)
    out = {}
    for key, value in node.items():
        if key in ("example", "examples", "description", "discriminator", "xml", "readOnly", "writeOnly", "nullable"):
            continue
        if key == "properties":
            out[key] = {p: _inline(s, name, depth + 1) for p, s in value.items()}
        else:
            out[key] = _inline(value, name, depth + 1)
    write_only = {p for p, s in (node.get("properties") or {}).items() if isinstance(s, dict) and s.get("writeOnly")}
    if write_only and "required" in out:
        out["required"] = [r for r in out["required"] if r not in write_only]
    return out


def validate(body, file, schema_name):
    schema = _inline(doc(file)["components"]["schemas"][schema_name], file)
    errors = sorted(Draft4Validator(schema, format_checker=FormatChecker()).iter_errors(body), key=str)
    if errors:
        raise AssertionError("body breaks %s of %s: %s; body=%s" % (
            schema_name, file, "; ".join(e.message for e in errors[:4]), str(body)[:600]))
    return body


def check_attempt(body):
    return validate(body, "offboarding-api-v1.yaml", "Offboarding")


def check_forced(body):
    return validate(body, "offboarding-api-v1.yaml", "ForcedOffboardingRequest")


def check_forced_list(body):
    return validate(body, "offboarding-api-v1.yaml", "ForcedOffboardingRequestList")
