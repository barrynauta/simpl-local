"""Checks that the answers of the fakes fit the input contracts. Run: .venv/bin/python fixtures/check_contracts.py"""
import json
import sys
from pathlib import Path

import yaml
from jsonschema import Draft4Validator

here = Path(__file__).parent
sys.path.insert(0, str(here.parent / "lib"))
import fakes  # noqa: E402

tmf = yaml.safe_load((here / "tmf620-productOffering-stub.yaml").read_text())
schema_delta = yaml.safe_load((here / "schema-manager-delta-v1.yaml").read_text())


def validate(doc, name, value):
    Draft4Validator({"$ref": f"#/components/schemas/{name}", "components": doc["components"]}).validate(value)


dome = fakes.FakeDome()
for record in dome.offerings.values():
    validate(tmf, "ProductOffering", record)
created = dome.store({"name": "x", "description": "d", "version": "1.0"})
validate(tmf, "ProductOffering", created)
auth = {"authorization": "Basic Yzpz"}
status, _, token = dome.token(auth, b"grant_type=client_credentials", "/oauth2/token", {})
assert status == 200 and {"access_token", "token_type"} <= set(token)
validate(tmf, "Error", {"code": "400", "reason": "x"})

sm = fakes.FakeSchemaManager()
body = {"type": "DOME_PUBLICATION", "version": "1.1", "fields": [{"name": "provider", "type": "string"}]}
for method, raw, query in (("POST", json.dumps(body).encode(), {}), ("GET", b"", {"type": ["DOME_PUBLICATION"]})):
    status, _, answer = sm.handle(method, "/schemas", query, {"authorization": "Bearer t"}, raw)
    assert status == 200
    validate(schema_delta, "DomeSchema", answer)
print("fake answers fit the contracts")
