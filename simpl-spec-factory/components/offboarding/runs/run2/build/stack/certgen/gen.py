"""Test PKI for the stack (E110, E112, D119): a test CA, the governance authority client certificate, one server
certificate per agent host, an untrusted certificate, the nginx configuration in front of the agents WireMock and
the credentialId fixtures. Runs at stack start; keeps what exists, so restarts keep the same certificates."""
import hashlib
import json
import os
import subprocess
import sys

OUT = sys.argv[1] if len(sys.argv) > 1 else "/pki"
STUBMAPS = os.environ.get("STUB_MAPPINGS_DIR", "/stubmaps")
AGENTMAPS = os.environ.get("AGENT_MAPPINGS_DIR", "/agentmaps")
PREFIX = "(5a0e0000|10ad0000)-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
HOSTS = [f"agent-{i:02d}.example" for i in range(1, 61)] + ["agent-default.example"]
ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def run(*args, inp=None):
    return subprocess.run(args, check=True, capture_output=True, input=inp).stdout


def base58(data: bytes) -> str:
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    for b in data:
        if b != 0:
            break
        out = "1" + out
    return out


def credential_id(cert_path: str) -> str:
    pub = run("openssl", "x509", "-in", cert_path, "-noout", "-pubkey")
    der = run("openssl", "pkey", "-pubin", "-outform", "DER", inp=pub)
    return "z" + base58(b"\x12\x20" + hashlib.sha256(der).digest())


def key(path):
    if not os.path.exists(path):
        run("openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", path)


def signed(name, cn, ext):
    k, c = f"{OUT}/{name}.key", f"{OUT}/{name}.crt"
    if os.path.exists(c):
        return
    key(k)
    csr = run("openssl", "req", "-new", "-key", k, "-subj", f"/CN={cn}/O=Simpl test")
    extfile = f"{OUT}/{name}.ext"
    with open(extfile, "w") as f:
        f.write(ext)
    run("openssl", "x509", "-req", "-CA", f"{OUT}/ca.crt", "-CAkey", f"{OUT}/ca.key", "-CAcreateserial",
        "-days", "825", "-sha256", "-extfile", extfile, "-out", c, inp=csr)
    os.remove(extfile)


def main():
    os.makedirs(f"{OUT}/agents", exist_ok=True)
    if not os.path.exists(f"{OUT}/ca.crt"):
        key(f"{OUT}/ca.key")
        run("openssl", "req", "-x509", "-new", "-key", f"{OUT}/ca.key", "-subj", "/CN=Simpl Test CA/O=Simpl test",
            "-days", "3650", "-sha256", "-addext", "basicConstraints=critical,CA:TRUE",
            "-addext", "keyUsage=critical,keyCertSign,cRLSign", "-out", f"{OUT}/ca.crt")
    signed("ga-client", "governance-authority.example",
           "basicConstraints=CA:FALSE\nkeyUsage=digitalSignature\nextendedKeyUsage=clientAuth\n")
    # PKCS8 key for the backend's PEM SSL bundle
    run("openssl", "pkcs8", "-topk8", "-nocrypt", "-in", f"{OUT}/ga-client.key", "-out", f"{OUT}/ga-client.pk8")
    for host in HOSTS:
        signed(f"agents/{host}", host, "basicConstraints=CA:FALSE\nkeyUsage=digitalSignature\n"
               f"extendedKeyUsage=serverAuth\nsubjectAltName=DNS:{host}\n")
    if not os.path.exists(f"{OUT}/agents/agent-untrusted.example.crt"):
        k = f"{OUT}/agents/agent-untrusted.example.key"
        key(k)
        run("openssl", "req", "-x509", "-new", "-key", k, "-subj", "/CN=agent-untrusted.example", "-days", "825",
            "-addext", "subjectAltName=DNS:agent-untrusted.example", "-out", f"{OUT}/agents/agent-untrusted.example.crt")
    nginx_conf()
    fixtures()
    for top in (OUT, STUBMAPS, AGENTMAPS):
        for root, _, files in os.walk(top):
            for f in files:
                os.chmod(os.path.join(root, f), 0o644)
    print("pki ready")


def server_block(host):
    return f"""
  server {{
    listen 443 ssl;
    server_name {host};
    ssl_certificate /pki/agents/{host}.crt;
    ssl_certificate_key /pki/agents/{host}.key;
    ssl_client_certificate /pki/ca.crt;
    ssl_verify_client on;
    location / {{
      set $upstream http://agents:8080;
      proxy_pass $upstream;
      proxy_set_header Host $host;
      proxy_read_timeout 120s;
    }}
  }}
"""


def nginx_conf():
    blocks = "".join(server_block(h) for h in HOSTS + ["agent-untrusted.example"])
    conf = f"""worker_processes 1;
pid /tmp/nginx.pid;
events {{ worker_connections 1024; }}
http {{
  client_body_temp_path /tmp/client_temp;
  proxy_temp_path /tmp/proxy_temp;
  fastcgi_temp_path /tmp/fastcgi_temp;
  uwsgi_temp_path /tmp/uwsgi_temp;
  scgi_temp_path /tmp/scgi_temp;
  access_log off;
  resolver 127.0.0.11 valid=10s ipv6=off;
  server {{
    listen 8443 default_server;
    location /healthz {{ return 200 'ok'; }}
  }}
{blocks}
}}
"""
    with open(f"{OUT}/agents-nginx.conf", "w") as f:
        f.write(conf)


def write(path, obj):
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)


def stub_defaults():
    """Default participant read and VALID credential list for the smoke and load prefixes (E102, E112)."""
    os.makedirs(STUBMAPS, exist_ok=True)
    cid = credential_id(f"{OUT}/agents/agent-default.example.crt")
    write(f"{STUBMAPS}/idp-participant-default.json", {
        "name": "idp-participant-default", "priority": 5,
        "request": {"method": "GET", "urlPathPattern": f"/idp/tier1/v2/participants/{PREFIX}"},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                     "transformers": ["response-template"],
                     "jsonBody": {"id": "{{request.path.[4]}}", "organization": "Default Test Participant",
                                  "tierOnePublicKey": "stub", "applicantEmail": "contact@participant.example",
                                  "creationTimestamp": "2026-01-05T09:00:00Z", "updateTimestamp": "2026-01-05T09:00:00Z",
                                  "isAuthority": False, "status": "ACTIVE",
                                  "statusChangeTimestamp": "2026-01-05T09:00:00Z",
                                  "participantRoles": ["PROVIDER", "CONSUMER"],
                                  "agents": [{"credentialId": cid, "credentialStatus": "VALID",
                                              "tier2Fqdn": "agent-default.example",
                                              "registrationTimestamp": "2026-01-05T09:00:00Z"}]}}})
    write(f"{STUBMAPS}/idp-credentials-valid.json", {
        "name": "idp-credentials-valid", "priority": 5,
        "request": {"method": "GET", "urlPathPattern": f"/idp/tier1/v2/participants/{PREFIX}/credentials",
                    "queryParameters": {"status": {"equalTo": "VALID"}}},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                     "jsonBody": {"page": 0, "pageSize": 100, "total": 1,
                                  "items": [{"credentialId": cid, "status": "VALID",
                                             "issuanceDate": "2026-01-05T09:00:00Z",
                                             "expiryDate": "2070-01-23T14:00:00Z"}]}}})


def fixtures():
    stub_defaults()
    os.makedirs(AGENTMAPS, exist_ok=True)
    for host in HOSTS + ["agent-untrusted.example"]:
        cid = credential_id(f"{OUT}/agents/{host}.crt")
        mapping = {
            "priority": 1,
            "request": {"method": "GET", "urlPath": f"/test-fixtures/agent-credential-id/{host}"},
            "response": {"status": 200, "body": cid, "headers": {"Content-Type": "text/plain"}},
        }
        write(f"{AGENTMAPS}/fixture-{host}.json", mapping)


if __name__ == "__main__":
    main()
