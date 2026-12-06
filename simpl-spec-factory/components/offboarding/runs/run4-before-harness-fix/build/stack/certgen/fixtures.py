"""Writes the credentialId fixture mappings for the agents WireMock and the stub mappings that name agent-default."""
import hashlib
import json
import os
import subprocess
import sys

ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def base58(data: bytes) -> str:
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(cert_path: str) -> str:
    """D119: 'z' + base58btc(0x12 0x20 + SHA-256(DER SubjectPublicKeyInfo))."""
    pem = subprocess.run(["openssl", "x509", "-in", cert_path, "-noout", "-pubkey"], check=True, capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "DER"], input=pem, check=True, capture_output=True).stdout
    return "z" + base58(bytes([0x12, 0x20]) + hashlib.sha256(der).digest())


def write(path, obj):
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)


def main():
    out, hosts = sys.argv[1], sys.argv[2:]
    ids = {h: credential_id(os.path.join(out, "agents", h + ".crt")) for h in hosts}
    write(os.path.join(out, "credential-ids.json"), ids)
    for h, cid in ids.items():
        write(os.path.join(out, "agents-wm", "mappings", "fixture-" + h + ".json"), {
            "request": {"method": "GET", "url": "/test-fixtures/agent-credential-id/" + h},
            "response": {"status": 200, "headers": {"Content-Type": "text/plain"}, "body": cid},
            "metadata": {"default": True}})
    write(os.path.join(out, "agents-wm", "mappings", "agent-default-summary.json"), {
        "priority": 10,
        "request": {"method": "GET", "url": "/contract/v1/activeContractSummary",
                    "headers": {"Host": {"matches": "agent-default\\.example(:443)?"}}},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                     "body": "{\"agreements\": 0, \"negotiations\": 0, \"countedAt\": \"{{now}}\"}",
                     "transformers": ["response-template"]},
        "metadata": {"default": True}})
    # The default participant of smoke (5a0e0000-) and load (10ad0000-) ids: ACTIVE, both roles, agent-default.
    participant = ("{\"id\": \"{{request.pathSegments.[4]}}\", \"organization\": \"Default Org {{request.pathSegments.[4]}}\", "
                   "\"tierOnePublicKey\": \"MCowBQYDK2VwAyEA\", \"applicantEmail\": \"applicant@participant.example\", "
                   "\"isAuthority\": false, \"creationTimestamp\": \"2026-01-01T00:00:00Z\", \"updateTimestamp\": \"2026-01-01T00:00:00Z\", "
                   "\"status\": \"ACTIVE\", \"statusChangeTimestamp\": \"2026-01-01T00:00:00Z\", "
                   "\"participantRoles\": [\"CONSUMER\", \"PROVIDER\"], "
                   "\"agents\": [{\"tier2Fqdn\": \"agent-default.example\", \"credentialId\": \"" + ids["agent-default.example"] + "\", "
                   "\"credentialStatus\": \"VALID\", \"registrationTimestamp\": \"2026-01-01T00:00:00Z\"}]}")
    write(os.path.join(out, "stubs-wm", "mappings", "default-participant.json"), {
        "priority": 10,
        "request": {"method": "GET", "urlPathPattern": "/idp/tier1/v2/participants/(5a0e0000-|10ad0000-)[0-9a-fA-F-]+"},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "body": participant,
                     "transformers": ["response-template"]},
        "metadata": {"default": True}})


if __name__ == "__main__":
    main()
