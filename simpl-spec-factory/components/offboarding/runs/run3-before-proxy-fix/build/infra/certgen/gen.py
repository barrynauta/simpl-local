"""Computes credential ids and writes the WireMock fixture mappings for the agents stub."""
import hashlib
import json
import os
import subprocess
import sys

ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def b58(data: bytes) -> str:
    n = int.from_bytes(data, "big")
    out = ""
    while n:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(crt: str) -> str:
    pub = subprocess.run(["openssl", "x509", "-in", crt, "-pubkey", "-noout"], check=True, capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "DER"], input=pub, check=True,
                         capture_output=True).stdout
    return "z" + b58(bytes([0x12, 0x20]) + hashlib.sha256(der).digest())


work, hosts = sys.argv[1], sys.argv[2:]
ids = {h: credential_id(os.path.join(work, h + ".crt")) for h in hosts}
for h, v in ids.items():
    assert len(v) <= 48, (h, v)
with open(os.path.join(work, "credential-ids.json"), "w") as f:
    json.dump(ids, f, indent=2)
    f.write("\n")

mdir = os.path.join(work, "wiremock-agents", "mappings")
os.makedirs(mdir)
os.makedirs(os.path.join(work, "wiremock-agents", "__files"))
for h, v in ids.items():
    m = {"priority": 1,
         "request": {"method": "GET", "urlPath": "/test-fixtures/agent-credential-id/" + h},
         "response": {"status": 200, "headers": {"Content-Type": "text/plain"}, "body": v}}
    with open(os.path.join(mdir, "fixture-" + h + ".json"), "w") as f:
        json.dump(m, f, indent=2)
default = {"priority": 5,
           "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                       "headers": {"Host": {"equalTo": "agent-default.example"}}},
           "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                        "body": "{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"{{now}}\"}",
                        "transformers": ["response-template"]}}
with open(os.path.join(mdir, "default-active-contract-summary.json"), "w") as f:
    json.dump(default, f, indent=2)
