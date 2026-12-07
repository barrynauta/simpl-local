"""Sends C a DSP 0.8 TransferRequestMessage as participant <pid> on agreement <agr>, the way that participant's connector would.
The demo runs with IAA bypassed, so the token is the plain JSON SimplIdentityService writes. Run inside the simpl network:
docker cp dsp_transfer_request.py simpl-real-registry-1:/tmp/ && docker exec simpl-real-registry-1 python /tmp/dsp_transfer_request.py <pid> <agr> <tag>"""
import json, sys, urllib.request
pid, agr = sys.argv[1], sys.argv[2]
token = json.dumps({"region": "eu", "audience": "http://edc-consumer:19194/protocol", "clientId": pid, "identityAttributes": []})
body = {"@context": {"dspace": "https://w3id.org/dspace/v0.8/", "dct": "http://purl.org/dc/terms/"}, "@type": "dspace:TransferRequestMessage",
        "dspace:consumerPid": "urn:uuid:offb31-ac6-" + sys.argv[3], "dspace:agreementId": agr, "dct:format": "HttpData-PULL",
        "dspace:callbackAddress": "http://edc-provider:19194/protocol"}
req = urllib.request.Request("http://edc-consumer:19194/protocol/transfers/request", data=json.dumps(body).encode(), method="POST",
                             headers={"Content-Type": "application/json", "Authorization": token})
try:
    r = urllib.request.urlopen(req, timeout=15); print(r.status, r.read()[:200])
except urllib.error.HTTPError as e:
    print(e.code, e.read()[:300])
