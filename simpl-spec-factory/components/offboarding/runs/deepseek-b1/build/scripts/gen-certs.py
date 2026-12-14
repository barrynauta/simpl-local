#!/usr/bin/env python3
"""Generate the test CA, the participant agent server certificates, the governance authority
client certificate, the PKCS#12 keystores and the credentialId of every agent host (D119, E103,
E112). Also writes the nginx TLS configuration that fronts the agents WireMock with SNI + mTLS.

Idempotent: skips regeneration when the outputs already exist unless --force is given.
"""
import base64
import hashlib
import json
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CERTS = os.path.join(ROOT, "certs")
NGINX = os.path.join(ROOT, "agents", "nginx")

HOSTS = ["agent-%02d.example" % i for i in range(1, 61)] + ["agent-default.example"]
UNTRUSTED = "agent-untrusted.example"
# agent-private.example resolves on the internal network (a private address); no TLS material needed.

B58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def run(args, cwd=None):
    subprocess.run(args, check=True, cwd=cwd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def base58btc(data: bytes) -> str:
    zeros = 0
    while zeros < len(data) and data[zeros] == 0:
        zeros += 1
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = B58_ALPHABET[r] + out
    return "1" * zeros + out


def credential_id(cert_pem_path: str) -> str:
    # SPKI DER: openssl x509 -pubkey -noout then pkey -pubin -outform DER.
    pub = subprocess.run(
        ["openssl", "x509", "-in", cert_pem_path, "-noout", "-pubkey"],
        check=True, stdout=subprocess.PIPE).stdout
    der = subprocess.run(
        ["openssl", "pkey", "-pubin", "-outform", "DER"],
        input=pub, check=True, stdout=subprocess.PIPE).stdout
    digest = hashlib.sha256(der).digest()
    multihash = b"\x12\x20" + digest
    return "z" + base58btc(multihash)


def gen_self_signed(cert_path, key_path, cn, sans):
    args = ["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes",
            "-keyout", key_path, "-out", cert_path, "-days", "3650",
            "-subj", "/CN=%s" % cn]
    if sans:
        san = ",".join("DNS:" + s for s in sans)
        args += ["-addext", "subjectAltName=%s" % san]
    run(args)


def gen_signed(cert_path, key_path, cn, sans, ca_cert, ca_key):
    san = ",".join("DNS:" + s for s in sans)
    csr = cert_path + ".csr"
    run(["openssl", "req", "-new", "-newkey", "rsa:2048", "-nodes",
         "-keyout", key_path, "-out", csr,
         "-subj", "/CN=%s" % cn,
         "-addext", "subjectAltName=%s" % san])
    # Use a small extfile to carry the SAN (openssl -extfile does not read -addext from the CSR).
    ext = cert_path + ".ext"
    with open(ext, "w") as f:
        f.write("subjectAltName=%s\n" % san)
    run(["openssl", "x509", "-req", "-in", csr, "-CA", ca_cert, "-CAkey", ca_key,
         "-CAcreateserial", "-out", cert_path, "-days", "3650", "-extfile", ext])
    os.remove(csr)
    os.remove(ext)


def p12(p12_path, cert_path, key_path, ca_cert, password, name):
    run(["openssl", "pkcs12", "-export", "-out", p12_path, "-inkey", key_path,
         "-in", cert_path, "-certfile", ca_cert, "-passout", "pass:%s" % password,
         "-name", name])


def truststore(p12_path, ca_cert, password, name):
    run(["keytool", "-importcert", "-noprompt", "-alias", name,
         "-file", ca_cert, "-keystore", p12_path,
         "-storepass", password, "-storetype", "PKCS12"])


def write_nginx_conf():
    os.makedirs(NGINX, exist_ok=True)
    servers = []
    for host in HOSTS:
        servers.append(
            "server {\n"
            "  listen 443 ssl;\n"
            "  server_name %s;\n"
            "  ssl_certificate /certs/%s.crt;\n"
            "  ssl_certificate_key /certs/%s.key;\n"
            "  ssl_client_certificate /certs/ca.crt;\n"
            "  ssl_verify_client on;\n"
            "  location / {\n"
            "    resolver 127.0.0.11 valid=10s ipv6=off;\n"
            "    set $upstream http://agents:8080;\n"
            "    proxy_pass $upstream;\n"
            "    proxy_set_header Host $host;\n"
            "    proxy_set_header X-Real-IP $remote_addr;\n"
            "  }\n"
            "}\n" % (host, host, host)
        )
    with open(os.path.join(NGINX, "agents-tls.conf"), "w") as f:
        f.write("\n".join(servers))


def main():
    force = "--force" in sys.argv
    os.makedirs(CERTS, exist_ok=True)
    ca_cert = os.path.join(CERTS, "ca.crt")
    ca_key = os.path.join(CERTS, "ca.key")

    if not force and os.path.exists(ca_cert) and os.path.exists(os.path.join(CERTS, "credential-ids.json")):
        print("certs already generated; use --force to regenerate")
        return

    gen_self_signed(ca_cert, ca_key, "offboarding-test-ca", [])

    credential_ids = {}
    for host in HOSTS:
        cert = os.path.join(CERTS, host + ".crt")
        key = os.path.join(CERTS, host + ".key")
        gen_signed(cert, key, host, [host], ca_cert, ca_key)
        credential_ids[host] = credential_id(cert)

    # Governance authority client certificate (for the backend mTLS).
    gen_signed(
        os.path.join(CERTS, "ga-client.crt"), os.path.join(CERTS, "ga-client.key"),
        "ga-client", ["ga-client.example"], ca_cert, ca_key)

    # Untrusted agent (certificate not from the test CA).
    gen_self_signed(
        os.path.join(CERTS, UNTRUSTED + ".crt"), os.path.join(CERTS, UNTRUSTED + ".key"),
        UNTRUSTED, [UNTRUSTED])

    p12(
        os.path.join(CERTS, "ga-client.p12"), os.path.join(CERTS, "ga-client.crt"),
        os.path.join(CERTS, "ga-client.key"), ca_cert, "changeit", "ga-client")
    truststore(os.path.join(CERTS, "truststore.p12"), ca_cert, "changeit", "offboarding-test-ca")

    with open(os.path.join(CERTS, "credential-ids.json"), "w") as f:
        json.dump(credential_ids, f, indent=2)

    write_nginx_conf()
    print("generated CA, %d agent certs, GA client, untrusted, keystores and credential-ids.json" % len(HOSTS))


if __name__ == "__main__":
    main()
