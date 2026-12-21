"""The neighbour stubs of decision E6: journal, modes and state controls."""
import json

import requests

from . import config as C


def _url(stub, path):
    return C.STUBS_URL + C.STUB_PREFIXES[stub] + path


def raw_calls(stub):
    r = requests.get(_url(stub, "/__calls"), timeout=15)
    r.raise_for_status()
    data = r.json()
    if isinstance(data, dict):
        for key in ("calls", "items", "requests"):
            if key in data:
                data = data[key]
                break
    return data if isinstance(data, list) else []


def norm(call):
    """One journal entry in a fixed shape: method, path, headers (lower-case keys), body (parsed if JSON)."""
    path = call.get("path") or call.get("url") or call.get("uri") or ""
    body = call.get("body")
    if isinstance(body, str):
        try:
            body = json.loads(body)
        except ValueError:
            pass
    headers = {str(k).lower(): v for k, v in (call.get("headers") or {}).items()}
    return {
        "method": (call.get("method") or "").upper(),
        "path": path.split("?")[0],
        "query": path.split("?", 1)[1] if "?" in path else (call.get("query") or ""),
        "headers": headers,
        "body": body,
        "raw": call,
    }


def calls(stub):
    return [norm(c) for c in raw_calls(stub)]


def reset_calls(stub):
    requests.delete(_url(stub, "/__calls"), timeout=15)


def reset_all():
    for s in C.STUB_PREFIXES:
        try:
            reset_calls(s)
        except requests.RequestException:
            pass


def set_mode(stub, mode):
    r = requests.post(_url(stub, "/__control"), json={"mode": mode}, timeout=15)
    r.raise_for_status()


def post_state(stub, path, body):
    r = requests.post(_url(stub, path), json=body, timeout=15)
    r.raise_for_status()
    return r


def set_credential_status(credential_id, status):
    post_state("vc-issuer", "/__credentialStatus", {"id": credential_id, "status": status})


def set_validation_result(credential_id, result):
    post_state("signer", "/__validationResult", {"credentialId": credential_id, "result": result})


def set_consent(neg, assertion_id, status):
    post_state("consent", "/__consentAssertions",
               {"contractNegotiationId": neg, "consentAssertionId": assertion_id, "status": status})


def set_participant(pid, email):
    post_state("participants", "/__participants", {"id": pid, "email": email})


def with_text(call, needle):
    return needle in json.dumps(call["raw"], default=str)


def connector_events(neg):
    """Everything the connector stub received for one contract negotiation."""
    out = []
    for c in calls("connector"):
        p = c["path"]
        if "/signed/" in p and ("/" + neg + "/") in (p + "/"):
            value = p.rstrip("/").split("/")[-1]
            out.append({"kind": "signed", "value": value, "call": c})
        elif "/notifications/" in p and p.rstrip("/").endswith("/" + neg):
            b = c["body"] if isinstance(c["body"], dict) else {}
            out.append({"kind": "notification", "type": b.get("type"), "payload": b.get("payload"),
                        "body": b, "call": c})
    return out


def notifications(neg, ntype=None):
    return [e for e in connector_events(neg) if e["kind"] == "notification"
            and (ntype is None or e["type"] == ntype)]


def signed_calls(neg, value=None):
    return [e for e in connector_events(neg) if e["kind"] == "signed"
            and (value is None or e["value"] == value)]


def lifecycle_messages(neg):
    out = []
    for c in calls("counterparty"):
        if c["path"].rstrip("/").endswith("/usageContracts/%s/lifecycleMessages" % neg):
            out.append(c)
    return out


def header(call, name):
    return call["headers"].get(name.lower())
