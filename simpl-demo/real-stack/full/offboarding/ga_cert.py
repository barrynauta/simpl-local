#!/usr/bin/env python3
"""Runs inside python:3.13-alpine (openssl, curl installed by ga-cert.sh). Enrolls the client certificate of the Off-boarding service at EJBCA (see ga-cert.sh)."""
import json, subprocess, sys, time, base64, textwrap, os
def sh(*a, **k): return subprocess.run(a, check=True, capture_output=True, text=True, **k).stdout
def pem(b64): return "-----BEGIN CERTIFICATE-----\n" + "\n".join(textwrap.wrap(b64, 64)) + "\n-----END CERTIFICATE-----\n"
os.chdir("/tmp")
sh("openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", "key.pem")
sh("openssl", "pkcs8", "-topk8", "-nocrypt", "-in", "key.pem", "-out", "/out/ga-client.key")
sh("openssl", "req", "-new", "-key", "key.pem", "-subj", "/C=BE/CN=offboarding.ga.auth.simpl.test/O=Governance Authority/OU=Off-boarding service",
   "-addext", "subjectAltName=DNS:offboarding.ga.auth.simpl.test", "-out", "req.csr")
sh("openssl", "pkcs12", "-in", "/ks/keystore.p12", "-passin", "pass:changeit", "-nodes", "-out", "admin.pem")
body = {"certificate_request": open("req.csr").read(), "certificate_profile_name": "Onboarding TLS Profile", "end_entity_profile_name": "Onboarding End Entity",
        "certificate_authority_name": "OnBoardingCA", "username": "offboarding-ga-%d" % time.time(), "password": "x", "include_chain": True}
r = subprocess.run(["curl", "-sk", "--cert", "admin.pem", "-H", "Content-Type: application/json", "-d", json.dumps(body),
                    "https://ejbca-community-helm.auth.simpl.test:8443/ejbca/ejbca-rest-api/v1/certificate/pkcs10enroll"], capture_output=True, text=True).stdout
try: j = json.loads(r)
except Exception: sys.exit("EJBCA answer is not JSON: " + r[:300])
if "certificate" not in j: sys.exit("no certificate in the EJBCA answer: " + r[:300])
leaf = pem(j["certificate"]); chain = [pem(c) for c in j.get("certificate_chain", [])]
print("chain certificates:", len(chain))
for c in chain:
    open("c.pem", "w").write(c); print(" ", sh("openssl", "x509", "-in", "c.pem", "-noout", "-subject").strip())
open("/out/ga-client.pem", "w").write(leaf + chain[0])          # leaf + OnBoardingCA
open("/out/ca.pem", "w").write(chain[-1])                       # SimplCA, the root
print("serial", j.get("serial_number"))
