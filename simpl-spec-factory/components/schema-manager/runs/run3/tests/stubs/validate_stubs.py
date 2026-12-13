"""Validate every canned stub answer against the neighbour's published contract.

Checks required fields, types, formats (uuid, email, date-time), enums and
additionalProperties as the contract states them. Exit 1 on the first contract break.

    python3 stubs/validate_stubs.py
"""
import json
import pathlib
import sys

import jsonschema
import yaml

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import stub_server  # noqa: E402


def resolved_schema(contract, path, method="get", status="200"):
    """The response schema as a $ref into the whole contract (it has recursive schemas).

    OpenAPI 3.0 'nullable' is turned into a JSON Schema type list; examples are dropped.
    """
    spec = yaml.safe_load((HERE / "contracts" / contract).read_text())

    def convert(node):
        if isinstance(node, dict):
            out = {k: convert(v) for k, v in node.items() if k not in ("example", "examples", "discriminator", "xml")}
            if out.get("nullable") is True and isinstance(out.get("type"), str):
                out["type"] = [out["type"], "null"]
            out.pop("nullable", None)
            return out
        if isinstance(node, list):
            return [convert(x) for x in node]
        return node

    root = convert(spec)
    pointer = "/".join(["#", "paths", path.replace("~", "~0").replace("/", "~1"), method, "responses", status,
                        "content", "application~1json", "schema"])
    root = {k: v for k, v in root.items() if k in ("paths", "components")}
    root["$ref"] = pointer
    return root


def check(name, instance, schema):
    validator = jsonschema.Draft202012Validator(schema, format_checker=jsonschema.FormatChecker())
    errors = sorted(validator.iter_errors(instance), key=lambda e: list(e.path))
    if errors:
        for e in errors[:5]:
            print(f"FAIL {name}: {list(e.path)} {e.message}")
        return False
    print(f"OK   {name}")
    return True


def main():
    ok = True
    ps = resolved_schema("identityprovider-tier1-v2.yaml", "/participants")
    for page in range(0, 3):
        ok &= check(f"GET /participants page={page} pageSize=2", stub_server.participants_page(page, 2), ps)
    ok &= check("GET /participants default page", stub_server.participants_page(0, 10), ps)
    attrs = resolved_schema("authenticationprovider-tier1-v2.yaml", "/participants/{participantId}/identityAttributes")
    for pid, answer in stub_server.ATTRIBUTES.items():
        ok &= check(f"GET /participants/{pid}/identityAttributes", answer, attrs)
    ids = {p["id"] for p in stub_server.PARTICIPANTS}
    if ids != set(stub_server.ATTRIBUTES):
        print("FAIL every participant needs identity attributes, and only those")
        ok = False
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
