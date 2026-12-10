#!/usr/bin/env python3
"""Test PKI and generated mappings of the Offboarding test stack. Idempotent: existing material is kept.
Volumes: /certs (ca, host certs, GA client cert, credential ids), /gen-agents (agents mappings), /gen-stubs (stubs mappings).
credentialId (D119): 'z' + base58btc(0x12 0x20 + SHA-256(DER SubjectPublicKeyInfo))."""
import hashlib, json, os, subprocess, sys

CERTS, GEN_AGENTS, GEN_STUBS, TPL = "/certs", "/gen-agents", "/gen-stubs", "/templates"
HOSTS = ["agent-%02d.example" % i for i in range(1, 61)] + ["agent-default.example", "agent-private.example"]
ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

def b58(data: bytes) -> str:
    n = int.from_bytes(data, "big")
    out = ""
    while n:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    return "1" * (len(data) - len(data.lstrip(b"\0"))) + out

def sh(*a, **kw):
    return subprocess.run(list(a), check=True, capture_output=True, **kw)

def credential_id(cert):
    pub = sh("openssl", "x509", "-in", cert, "-noout", "-pubkey").stdout
    der = sh("openssl", "pkey", "-pubin", "-outform", "DER", input=pub).stdout
    return "z" + b58(bytes([0x12, 0x20]) + hashlib.sha256(der).digest())

def newkey(path):
    sh("openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", path)  # PKCS8 PEM

def issue(name, cn, san, eku, ca=True, days=3650):
    key, crt, csr, ext = (f"{CERTS}/{name}.{x}" for x in ("key", "crt", "csr", "ext"))
    if os.path.exists(crt) and os.path.exists(key):
        return
    newkey(key)
    sh("openssl", "req", "-new", "-key", key, "-subj", f"/CN={cn}/O=Offboarding test stack", "-out", csr)
    lines = ["basicConstraints=CA:FALSE", "keyUsage=digitalSignature", f"extendedKeyUsage={eku}"]
    if san:
        lines.append(f"subjectAltName=DNS:{san}")
    open(ext, "w").write("\n".join(lines) + "\n")
    if ca:
        sh("openssl", "x509", "-req", "-in", csr, "-CA", f"{CERTS}/ca.crt", "-CAkey", f"{CERTS}/ca.key",
           "-CAcreateserial", "-CAserial", f"{CERTS}/ca.srl", "-days", str(days), "-extfile", ext, "-out", crt)
    else:
        sh("openssl", "x509", "-req", "-in", csr, "-signkey", key, "-days", str(days), "-extfile", ext, "-out", crt)
    os.remove(csr); os.remove(ext)

def main():
    os.makedirs(f"{CERTS}/hosts", exist_ok=True)
    os.makedirs(f"{CERTS}/credential-ids", exist_ok=True)
    if not os.path.exists(f"{CERTS}/ca.crt"):
        newkey(f"{CERTS}/ca.key")
        sh("openssl", "req", "-x509", "-new", "-key", f"{CERTS}/ca.key", "-subj", "/CN=Offboarding test CA",
           "-days", "3650", "-addext", "basicConstraints=critical,CA:TRUE", "-addext", "keyUsage=critical,keyCertSign,cRLSign",
           "-out", f"{CERTS}/ca.crt")
    for h in HOSTS:
        issue(f"hosts/{h}", h, h, "serverAuth")
    # untrusted: self-signed, not from the test CA (a separate throwaway key)
    issue("hosts/agent-untrusted.example", "agent-untrusted.example", "agent-untrusted.example", "serverAuth", ca=False)
    issue("ga-client", "governance-authority-agent", None, "clientAuth")
    for h in HOSTS + ["agent-untrusted.example"]:
        cid = credential_id(f"{CERTS}/hosts/{h}.crt")
        open(f"{CERTS}/credential-ids/{h}.txt", "w").write(cid)
    # keep the files simple to read for any container user in this test stack
    for root, _, files in os.walk(CERTS):
        os.chmod(root, 0o755)
        for f in files:
            os.chmod(os.path.join(root, f), 0o644)
    # generated mappings (rewritten every start, so they always match the certificates in the volume)
    os.makedirs(GEN_AGENTS, exist_ok=True)
    os.makedirs(GEN_STUBS, exist_ok=True)
    for h in HOSTS:
        cid = open(f"{CERTS}/credential-ids/{h}.txt").read()
        m = {"name": f"fixture agent-credential-id {h}", "priority": 5,
             "request": {"method": "GET", "urlPath": f"/test-fixtures/agent-credential-id/{h}"},
             "response": {"status": 200, "headers": {"Content-Type": "text/plain"}, "body": cid},
             "metadata": {"owner": "default-stack"}}
        json.dump(m, open(f"{GEN_AGENTS}/fixture-{h}.json", "w"), indent=1)
    default_id = open(f"{CERTS}/credential-ids/agent-default.example.txt").read()
    for fn in sorted(os.listdir(TPL)):
        text = open(f"{TPL}/{fn}").read().replace("@@AGENT_DEFAULT_CREDENTIAL_ID@@", default_id)
        open(f"{GEN_STUBS}/{fn}", "w").write(text)
    for d in (GEN_AGENTS, GEN_STUBS):
        os.chmod(d, 0o755)
        for f in os.listdir(d):
            os.chmod(os.path.join(d, f), 0o644)
    print("certs ready; agent-default credentialId", default_id)

if __name__ == "__main__":
    main()
