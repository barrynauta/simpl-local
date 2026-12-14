#!/usr/bin/env python3
"""Fuzz spot check through the gateway: every documented path gets odd methods, odd ids, odd bodies and odd
query strings. Passes when no response is a 5xx (503 from a stopped dependency excepted, none is stopped here) and
undeclared methods answer 405. Prints a summary and exits 1 on a failure."""
import json
import random
import sys
import uuid

import requests

sys.path.insert(0, __file__.rsplit("/", 1)[0])
from smoke import APP, MGT, token  # noqa: E402

random.seed(7)
PATHS = [
    "/v1/onboardingRequests", "/v1/onboardingRequests/{id}", "/v1/onboardingRequests/{id}/submit",
    "/v1/onboardingRequests/{id}/approve", "/v1/onboardingRequests/{id}/reject",
    "/v1/onboardingRequests/{id}/requestRevision", "/v1/onboardingRequests/{id}/evaluateFaultRules",
    "/v1/onboardingRequests/{id}/comments", "/v1/onboardingRequests/{id}/documents",
    "/v1/onboardingRequests/{id}/documents/{id}", "/v1/onboardingRequests/{id}/documents/{id}/eidasAttributes",
    "/v1/onboardingRequests/{id}/identityAttributes", "/v1/onboardingProcedureTemplates",
    "/v1/onboardingProcedureTemplates/{id}", "/v1/onboardingProcedureTemplates/{id}/validationRules",
    "/v1/onboardingProcedureTemplates/{id}/validationRules/{id}",
    "/v1/onboardingProcedureTemplates/{id}/identityAttributes", "/v1/mimeTypes", "/v1/mimeTypes/{id}",
    "/v1/mimeTypes/supported", "/v1/participantTypes", "/v1/onboardingStatus", "/v1/onboardingStatus/{id}",
    "/v1/eidasAttributes", "/v1/user/onboardingData", "/v1/info/version", "/tier1/v2/onboardingRequests",
    "/tier1/v2/user",
]
IDS = [lambda: str(uuid.uuid4()), lambda: "x", lambda: "-1", lambda: "%00", lambda: "a" * 300,
       lambda: "00000000-0000-0000-0000-000000000000", lambda: "..%2F..", lambda: "1e309"]
BODIES = [None, "{", "[]", "null", "1", '"s"', json.dumps({"organization": "x" * 10000}),
          json.dumps({"page": -1, "status": {"value": 7}, "content": [None]}), json.dumps([{"code": None}]),
          json.dumps({"description": "x", "mimeType": {"id": "nope"}}), "\u0000ÿ", json.dumps({"a": [[[[[]]]]]})]
QUERIES = ["", "?page=-5&size=99999", "?sort=%27;drop", "?sort=organization,sideways", "?status=%",
           "?creationTimestampFrom=yesterday", "?filter.email=a&filter[organization]=b", "?size=1e9&page=NaN"]
METHODS = ["GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS", "TRACE"]


def main():
    tokens = [token("authority", "notary1"), token("authority", "manager1"), token("onboarding", "applicant1"), {}]
    fives, total = [], 0
    for path in PATHS:
        for _ in range(14):
            p = path
            while "{id}" in p:
                p = p.replace("{id}", random.choice(IDS)(), 1)
            base = MGT if random.random() < 0.6 else APP
            method = random.choice(METHODS)
            body = random.choice(BODIES)
            headers = dict(random.choice(tokens))
            headers["Content-Type"] = random.choice(["application/json", "text/plain", "application/xml"])
            if random.random() < 0.2:
                headers["Accept"] = random.choice(["application/xml", "text/html", "*/*"])
            r = requests.request(method, base + p + random.choice(QUERIES), data=body, headers=headers, timeout=30)
            total += 1
            if r.status_code >= 500:
                fives.append((method, base + p, r.status_code, r.text[:200]))
    undeclared = [("PUT", MGT + "/v1/participantTypes"), ("DELETE", MGT + "/v1/onboardingStatus"),
                  ("PATCH", MGT + "/v1/mimeTypes"), ("POST", MGT + "/v1/info/version")]
    wrong405 = []
    for method, url in undeclared:
        r = requests.request(method, url, headers=tokens[1], json={}, timeout=15)
        if r.status_code != 405:
            wrong405.append((method, url, r.status_code))
    print(f"requests: {total}, 5xx: {len(fives)}, undeclared-method checks: {len(undeclared)}, not 405: {len(wrong405)}")
    for f in fives[:20] + wrong405:
        print("  ", f)
    sys.exit(1 if fives or wrong405 else 0)


if __name__ == "__main__":
    main()
