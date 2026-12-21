"""Problem checks and the operation catalogue shared by the step files."""
import json
import re
import uuid

import flows
import sf

PROBLEM_TYPES = {400: "badRequest", 401: "unauthorized", 403: "forbidden", 404: "notFound",
                 405: "methodNotAllowed", 406: "notAcceptable", 409: "conflict", 413: "payloadTooLarge",
                 415: "unsupportedMediaType", 500: "internalServerError"}


def assert_problem(response, status):
    sf.expect(response, status)
    ctype = response.headers.get("Content-Type", "")
    assert ctype.startswith("application/problem+json"), f"Content-Type is {ctype}: {response.text[:300]}"
    body = response.json()
    assert body.get("type") == "urn:problem-type:simpl:" + PROBLEM_TYPES[status], f"type: {body}"
    assert body.get("status") == status, f"status member: {body}"
    for member in ("title", "detail", "instance", "correlationId"):
        assert body.get(member), f"problem has no {member}: {body}"
    assert "://" not in body["instance"], f"instance is not a relative reference: {body}"
    if status == 401:
        assert body["detail"] == "Missing or invalid credentials", f"401 detail: {body}"
    leaks = re.search(r"Exception|org\.|java\.|\bat [a-z]+\.[a-z]+\.|SELECT |INSERT |jdbc:|postgres", response.text)
    assert not leaks, f"problem leaks internals: {response.text[:500]}"
    return body


# ---------------------------------------------------------------- operation catalogue

def contract_of(context, side="PROVIDER"):
    return context.k or flows.Contract(side)


def operation(context, name):
    """(base, method, path, request kwargs, the caller that is allowed)."""
    k = contract_of(context)
    offer = {"humanReadable": k.html, "hash": k.hash}
    table = {
        "search": (sf.API, "POST", f"/agreements/{k.cnid}/search", {"json": k.search_body()}, "connector-key"),
        "agreements-search": (sf.API, "POST", "/agreements/search", {"json": {"assetId": k.asset}}, "connector-key"),
        "agreement": (sf.API, "GET", k.agreement_path(), {}, "connector-key"),
        "agreement-file": (sf.API, "GET", k.agreement_path("/file"), {}, "connector-key"),
        "create": (sf.API, "POST", k.definition_path("create"), {"json": k.create_body()}, "connector-key"),
        "issue": (sf.API, "POST", k.definition_path("issue"), {"json": k.create_body()}, "connector-key"),
        "status": (sf.API, "PATCH", k.definition_path("status"), {"json": {"status": "TERMINATED"}}, "connector-key"),
        "verification": (sf.API, "PUT", f"/verifications/{k.cnid}",
                         {"json": sf.credential(k.subject(), sf.ISSUER_CONSUMER)}, "connector-key"),
        "offer-receipt": (sf.API, "POST", f"/contractOffers/{k.cnid}", {"json": k.offer_body()}, "connector-key"),
        "lifecycle-message": (sf.API, "POST", f"/usageContracts/{k.cnid}/lifecycleMessages",
                              {"json": {"messageId": str(uuid.uuid4()), "action": "SUSPEND", "reason": "r",
                                        "occurredAt": sf.iso(), "senderId": k.counterparty}}, "connector-key"),
        "cm-decide": (sf.API, "PATCH", f"/contractOffers/{k.cnid}/accept", {}, "ui-backend-key"),
        "statistics": (sf.API, "GET", "/reporting/contractStatistics", {}, "monitoring-key"),
        "list": (sf.API, "GET", "/usageContracts", {}, "cm-writer"),
        "details": (sf.API, "GET", f"/usageContracts/{k.cnid}", {}, "cm-writer"),
        "action": (sf.API, "POST", f"/usageContracts/{k.cnid}/actions",
                   {"json": {"action": "SUSPEND", "reason": "r"}}, "cm-writer"),
        "upload": (sf.API, "POST", "/contractClauseDocuments",
                   {"files": {"file": ("clause.txt", sf.document("txt", k.cnid), "text/plain")}}, "cm-writer"),
        "ui-create": (sf.UI, "POST", f"/contractOffers/{k.cnid}", {"json": offer}, "contract-manager-key"),
        "ui-list": (sf.UI, "GET", "/contractOffers", {}, "cm-writer"),
        "ui-get": (sf.UI, "GET", f"/contractOffers/{k.cnid}", {}, "cm-writer"),
        "ui-decide": (sf.UI, "PATCH", f"/contractOffers/{k.cnid}/ACCEPTED", {}, "cm-writer"),
    }
    return table[name]


def credentials_for(caller):
    """Keyword arguments of sf.call for a named caller."""
    if caller == "nobody":
        return {}
    if caller.endswith("-key"):
        return {"key": caller[:-4]}
    if caller.startswith("cm-"):
        return {"user": caller}
    if caller == "tampered-token":
        head, body, sig = sf.token("cm-writer").split(".")
        sig = ("A" if sig[0] != "A" else "B") + sig[1:]
        return {"bearer": f"{head}.{body}.{sig}"}
    if caller == "unsigned-token":
        body = sf.token("cm-writer").split(".")[1]
        return {"bearer": f"eyJhbGciOiJub25lIiwidHlwIjoiSldUIn0.{body}."}
    raise AssertionError(f"unknown caller {caller}")


def perform(context, caller, name, variant=None):
    base, method, path, kwargs, _ = operation(context, name)
    kwargs = dict(kwargs)
    headers = {}
    body = kwargs.get("json")
    if variant:
        for part in variant.split(" and "):
            if part.startswith("Accept "):
                headers["Accept"] = part[7:]
            elif part == "no Content-Type":
                kwargs.pop("json", None)
                kwargs["data"] = json.dumps(body).encode()
            elif part.startswith("Content-Type "):
                kwargs.pop("json", None)
                kwargs.pop("files", None)
                kwargs.setdefault("data", json.dumps(body or {}).encode())
                headers["Content-Type"] = part[13:]
            elif part == "invalid JSON":
                kwargs.pop("json", None)
                kwargs["data"] = b'{"broken": '
                headers.setdefault("Content-Type", "application/json")
            elif part == "a JSON array as body":
                kwargs["json"] = [body]
            elif part == "an unknown field":
                kwargs["json"] = dict(body, surprise="x")
            elif part == "an unknown query parameter":
                kwargs["params"] = {"surprise": "x"}
            elif part == "a body over 2 MiB":
                kwargs.pop("json", None)
                kwargs["data"] = json.dumps(dict(body, padding="x" * (2 * 1024 * 1024 + 10))).encode()
                headers.setdefault("Content-Type", "application/json")
            else:
                raise AssertionError(f"unknown variant {part}")
    creds = credentials_for(caller)
    context.r = sf.call(method, base + path, headers=headers, **creds, **kwargs)
    return context.r
