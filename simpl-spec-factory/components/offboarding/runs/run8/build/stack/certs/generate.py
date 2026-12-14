"""Generates the test PKI of the stack (E112, E124) and the default stub mappings that need certificate data.

Runs once in the certs container; writes to /out. Nothing here is a production secret: a fresh test CA per run.
"""
import base64
import hashlib
import json
import os
import subprocess

OUT = "/out"
HOSTS = [f"agent-{i:02d}.example" for i in range(1, 61)] + ["agent-default.example", "agent-private.example"]
ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
SMOKE_PARTICIPANT = "5a0e0000-0000-4000-8000-000000000001"


def run(*args):
    subprocess.run(args, check=True, capture_output=True)


def base58(data):
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(cert_path):
    spki = subprocess.run(
        ["sh", "-c", f"openssl x509 -in {cert_path} -noout -pubkey | openssl pkey -pubin -outform DER"],
        check=True, capture_output=True).stdout
    return "z" + base58(b"\x12\x20" + hashlib.sha256(spki).digest())


def ca(name, subject):
    key, crt = f"{OUT}/{name}.key", f"{OUT}/{name}.crt"
    run("openssl", "req", "-x509", "-newkey", "ec", "-pkeyopt", "ec_paramgen_curve:P-256", "-nodes",
        "-keyout", key, "-out", crt, "-days", "30", "-subj", subject)
    return key, crt


def leaf(ca_key, ca_crt, path, cn, sans, client=False):
    run("openssl", "req", "-newkey", "ec", "-pkeyopt", "ec_paramgen_curve:P-256", "-nodes",
        "-keyout", f"{path}.key", "-out", f"{path}.csr", "-subj", f"/CN={cn}")
    ext = f"{path}.ext"
    with open(ext, "w") as f:
        f.write("basicConstraints=CA:FALSE\n")
        f.write("extendedKeyUsage=" + ("clientAuth" if client else "serverAuth") + "\n")
        if sans:
            f.write("subjectAltName=" + ",".join(f"DNS:{s}" for s in sans) + "\n")
    run("openssl", "x509", "-req", "-in", f"{path}.csr", "-CA", ca_crt, "-CAkey", ca_key, "-CAcreateserial",
        "-out", f"{path}.crt", "-days", "30", "-extfile", ext)
    os.remove(f"{path}.csr")
    os.remove(ext)


def write_fixtures(ids):
    """Fixture: the credential id of each agent host, so tests can build participants (E124).

    The same mappings go to 'mappings' (stubs, port 8480) and to 'fixtures' (agents, port 8481,
    which build.yaml names as the home of the credential id fixture).
    """
    os.makedirs(f"{OUT}/fixtures", exist_ok=True)
    for host, cid in ids.items():
        mapping = {"priority": 1, "request": {"method": "GET", "url": f"/test-fixtures/agent-credential-id/{host}"},
                   "response": {"status": 200, "body": cid, "headers": {"Content-Type": "text/plain"}}}
        for sub in ("mappings", "fixtures"):
            with open(f"{OUT}/{sub}/fixture-{host}.json", "w") as f:
                json.dump(mapping, f)
            os.chmod(f"{OUT}/{sub}/fixture-{host}.json", 0o644)


def main():
    if os.path.exists(f"{OUT}/done"):
        # Volumes made by an older generator have no 'fixtures' directory yet.
        if not os.path.isdir(f"{OUT}/fixtures"):
            with open(f"{OUT}/credential-ids.json") as f:
                write_fixtures(json.load(f))
        return
    os.makedirs(f"{OUT}/agents", exist_ok=True)
    os.makedirs(f"{OUT}/mappings", exist_ok=True)
    ca_key, ca_crt = ca("ca", "/CN=Offboarding test CA")
    foreign_key, foreign_crt = ca("foreign-ca", "/CN=Foreign test CA")
    ids = {}
    for host in HOSTS:
        leaf(ca_key, ca_crt, f"{OUT}/agents/{host}", host, [host])
        ids[host] = credential_id(f"{OUT}/agents/{host}.crt")
    leaf(foreign_key, foreign_crt, f"{OUT}/agents/agent-untrusted.example", "agent-untrusted.example",
         ["agent-untrusted.example"])
    ids["agent-untrusted.example"] = credential_id(f"{OUT}/agents/agent-untrusted.example.crt")
    leaf(ca_key, ca_crt, f"{OUT}/ga-client", "governance-authority", [], client=True)
    # PKCS#8 key for the Spring SSL bundle.
    run("openssl", "pkcs8", "-topk8", "-nocrypt", "-in", f"{OUT}/ga-client.key", "-out", f"{OUT}/ga-client.pk8")
    with open(f"{OUT}/credential-ids.json", "w") as f:
        json.dump(ids, f, indent=1)
    write_fixtures(ids)
    participant = {
        "priority": 9,
        "request": {"method": "GET",
                    "urlPathPattern": "/idp/tier1/v2/participants/(5a0e0000|10ad0000)-[0-9a-f-]+"},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"],
                     "jsonBody": {"id": "{{request.pathSegments.[4]}}", "organization": "Smoke Org",
                                  "applicantEmail": "legal@smoke.example", "isAuthority": False, "status": "ACTIVE",
                                  "participantRoles": ["CONSUMER", "PROVIDER"],
                                  "agents": [{"tier2Fqdn": "agent-default.example",
                                              "credentialId": ids["agent-default.example"],
                                              "credentialStatus": "VALID"}]}}}
    with open(f"{OUT}/mappings/default-participant.json", "w") as f:
        json.dump(participant, f)
    for name in os.listdir(OUT):
        p = f"{OUT}/{name}"
        if os.path.isfile(p):
            os.chmod(p, 0o644)
    for name in os.listdir(f"{OUT}/agents"):
        os.chmod(f"{OUT}/agents/{name}", 0o644)
    open(f"{OUT}/done", "w").close()


if __name__ == "__main__":
    main()
