#!/usr/bin/env python3
"""Smoke test through the Tier 1 gateway (finish line of input/build.yaml).

applicant1 creates a request, uploads a document, submits; notary1 lists it and approves it; other1 gets 403 on the
list; no token gets 401; applicant1 uploads a CSR and downloads certificate.pem twice, the second time without a new
credential (D78, the calls the UI makes). Exit code 0 when every check passes.
"""
import base64
import socket
import os
import sys
import time
import uuid

import requests

GW = os.environ.get("GATEWAY_URL", "http://localhost:8396")
APP = GW + "/onboardingApplicantApi"
MGT = GW + "/onboardingManagementApi"
IDP = GW + "/identityApplicantApi"
STUBS = os.environ.get("STUBS_URL", "http://localhost:8390")
OUT = os.environ.get("SMOKE_OUT", "/tmp")
FAILS = []


def token(realm, user):
    r = requests.post(f"{GW}/auth/realms/{realm}/protocol/openid-connect/token",
                      data={"grant_type": "password", "client_id": "onboarding-tests", "username": user,
                            "password": user + "-Pass1!"}, timeout=15)
    r.raise_for_status()
    return {"Authorization": "Bearer " + r.json()["access_token"]}


def check(name, cond, detail=""):
    print(("PASS " if cond else "FAIL ") + name + ("" if cond else f"  ({detail})"))
    if not cond:
        FAILS.append(name)
    return cond


def lan_address():
    """The host's address on its outgoing interface (no packet is sent), or None."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
            sock.connect(("192.0.2.1", 9))
            address = sock.getsockname()[0]
            return None if address.startswith("127.") else address
    except OSError:
        return None


def main():
    run = uuid.uuid4().hex[:8]
    applicant = token("onboarding", "applicant1")
    notary = token("authority", "notary1")
    manager = token("authority", "manager1")
    other = token("authority", "other1")

    # template for CONSUMER with one mandatory PDF document (created once, reused)
    mimes = requests.get(f"{MGT}/v1/mimeTypes", params={"size": 100}, headers=manager, timeout=15).json()["content"]
    pdf = next(m for m in mimes if m["value"] == "application/pdf")
    templates = requests.get(f"{APP}/v1/onboardingProcedureTemplates", headers=applicant, timeout=15).json()
    consumer = next((t for t in templates if t["participantType"]["value"] == "CONSUMER"), None)
    if consumer is None:
        types = requests.get(f"{MGT}/v1/participantTypes", timeout=15).json()
        ptype = next(t for t in types if t["value"] == "CONSUMER")
        r = requests.post(f"{MGT}/v1/onboardingProcedureTemplates", headers=manager, timeout=15, json={
            "participantType": {"id": ptype["id"]}, "description": "Consumer onboarding",
            "documentTemplates": [{"name": "Registration", "description": "Company registration extract",
                                   "mandatory": True, "mimeType": {"id": pdf["id"]}}],
            "identityAttributes": [{"code": "CONSUMER"}], "expirationTimeframe": 30,
            "expirationTimeframeTimeUnit": "DAY", "applicationInstructions": "Upload the registration extract."})
        check("manager1 creates the CONSUMER template", r.status_code == 201, r.text[:200])
        consumer = r.json()

    r = requests.post(f"{APP}/tier1/v2/onboardingRequests", headers=applicant, timeout=15, json={
        "organization": f"Smoke Org {run}", "contactEmail": f"contact-{run}@example.org",
        "onboardingProcedureTemplate": {"id": consumer["id"]}})
    check("applicant1 creates a request (201)", r.status_code == 201, r.text[:300])
    req = r.json()
    rid = req["id"]
    doc = req["documents"][0]
    pdf_bytes = b"%PDF-1.4\n% smoke\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n"
    r = requests.patch(f"{APP}/v1/onboardingRequests/{rid}/documents", headers=applicant, timeout=15, json={
        "id": doc["id"], "filename": "registration.pdf", "content": base64.b64encode(pdf_bytes).decode()})
    check("applicant1 uploads the document (200)", r.status_code == 200 and r.json()["documents"][0]["hasContent"],
          r.text[:300])
    r = requests.post(f"{APP}/v1/onboardingRequests/{rid}/submit", headers=applicant, timeout=15)
    check("applicant1 submits (200)", r.status_code == 200, r.text[:300])
    status = r.json().get("status", {}).get("value")
    for _ in range(30):
        if status == "IN_REVIEW":
            break
        time.sleep(1)
        status = requests.get(f"{APP}/v1/onboardingRequests/{rid}", headers=applicant, timeout=15).json()["status"]["value"]
    check("request is IN_REVIEW", status == "IN_REVIEW", status)

    r = requests.get(f"{MGT}/v1/onboardingRequests", headers=notary, timeout=15,
                     params={"organization": f"Smoke Org {run}", "size": 50})
    check("notary1 lists the request (200)",
          r.status_code == 200 and any(x["id"] == rid for x in r.json()["content"]), r.text[:300])
    r = requests.get(f"{MGT}/v1/onboardingRequests", headers=other, timeout=15)
    check("other1 gets 403 on the list", r.status_code == 403, r.status_code)
    r = requests.get(f"{MGT}/v1/onboardingRequests", timeout=15)
    check("no token gets 401 on the list", r.status_code == 401, r.status_code)
    lan = lan_address()
    if lan:  # threat model S1: the backend port answers on loopback only, never on another interface
        try:
            requests.get(f"http://{lan}:8397/actuator/health", timeout=3)
            reached = True
        except requests.RequestException:
            reached = False
        check(f"backend port not reachable from outside ({lan}:8397)", not reached)

    r = requests.post(f"{MGT}/v1/onboardingRequests/{rid}/approve", headers=notary, timeout=30)
    ok = check("notary1 approves (200, participantId set)",
               r.status_code == 200 and r.json()["status"]["value"] == "APPROVED" and r.json().get("participantId"),
               r.text[:300])
    if not ok:
        return
    pid = r.json()["participantId"]

    # D78: CSR upload, then credential download twice (the second time without a new credential)
    requests.post(f"{STUBS}/__admin/scenarios/reset", timeout=10)
    calls_before = credential_creations()
    r = requests.put(f"{IDP}/tier1/v2/participants/{pid}/csr", headers=applicant, timeout=15,
                     json={"csr": "-----BEGIN CERTIFICATE REQUEST-----\nMIIB\n-----END CERTIFICATE REQUEST-----\n"})
    check("applicant1 uploads a CSR (201)", r.status_code == 201, r.text[:200])
    r = requests.get(f"{IDP}/tier1/v2/participants/{pid}/credentials", headers=applicant, timeout=15)
    check("credentials list shows the installed CSR", r.status_code == 200 and r.json().get("installedCSR"), r.text[:200])
    current = requests.get(f"{APP}/v1/onboardingRequests/{rid}", headers=applicant, timeout=15).json()
    if not current.get("credentialId"):
        r = requests.post(f"{IDP}/tier1/v2/participants/{pid}/credentials", headers=applicant, timeout=15,
                          json={"reason": "Onboarding"})
        check("applicant1 creates the credential (200)", r.status_code == 200, r.text[:200])
        cred = r.json()
        r = requests.patch(f"{APP}/v1/onboardingRequests/{rid}", headers=applicant, timeout=15,
                           json={"credentialId": cred["credentialId"]})
        check("applicant1 links the credential (200)", r.status_code == 200, r.text[:200])
        pem1 = cred["content"]
    else:
        pem1 = None
    with open(os.path.join(OUT, "certificate.pem"), "w") as f:
        f.write(pem1 or "")
    current = requests.get(f"{APP}/v1/onboardingRequests/{rid}", headers=applicant, timeout=15).json()
    r = requests.get(f"{IDP}/tier1/v2/credentials/{current['credentialId']}", headers=applicant, timeout=15)
    pem2 = r.json().get("content") if r.status_code == 200 else None
    with open(os.path.join(OUT, "certificate-2.pem"), "w") as f:
        f.write(pem2 or "")
    check("second download returns the same certificate.pem", pem2 and pem2 == pem1 and "BEGIN CERTIFICATE" in pem2,
          r.text[:200])
    check("no new credential issued on the second download", credential_creations() - calls_before == 1)


def credential_creations():
    r = requests.post(f"{STUBS}/__admin/requests/count", timeout=10,
                      json={"method": "POST", "urlPathPattern": "/tier1/v2/participants/[^/]+/credentials"})
    return r.json().get("count", 0)


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # noqa: BLE001
        FAILS.append(f"exception: {e}")
        print("FAIL exception:", e)
    print("SMOKE " + ("OK" if not FAILS else f"FAILED: {FAILS}"))
    sys.exit(1 if FAILS else 0)
