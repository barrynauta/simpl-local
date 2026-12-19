#!/usr/bin/env python3
"""Builds the decided OpenAPI files from the published ones (input/specs/api) by applying D36, D49, D50, D54, D55, D57.

Run from work/: python3 api/build_openapi.py. Writes api/*.yaml and copies them into the service resources.
"""
import copy
import os
import shutil
import yaml

HERE = os.path.dirname(os.path.abspath(__file__))
INPUT = os.path.join(HERE, "..", "..", "input", "specs", "api")
ID = r"^[A-Za-z0-9:-]{1,128}$"
PARTICIPANT = r"^[A-Za-z0-9:._%-]{1,128}$"
HASH = r"^[0-9a-f]{64}$"
P = {"$ref": "#/components/schemas/Problem"}
PJ = {"application/problem+json": {"schema": P}}
DT = {"type": "string", "format": "date-time", "description": "UTC, RFC 3339 (D55)."}

MESSAGES = {
    "400": "Bad request: the request does not match the contract. errors names the fields.",
    "401": "Missing or invalid credentials.",
    "403": "The credentials are valid but not allowed for this operation.",
    "404": "Not found.",
    "405": "Method not allowed; the Allow header lists the methods of the path.",
    "406": "The Accept header names no media type this operation produces.",
    "409": "Conflict with the current state.",
    "413": "The request body is too large.",
    "415": "The Content-Type is not supported.",
    "500": "Internal error, store failure (D27) or dependency failure.",
    "503": "Not ready.",
}
CORR = {"X-Correlation-Id": {"description": "Correlation id of the request (D36).", "schema": {"type": "string", "pattern": "^[A-Za-z0-9-]{1,64}$"}}}


def problem(code):
    return {"description": MESSAGES[code], "headers": copy.deepcopy(CORR), "content": copy.deepcopy(PJ)}


def responses(op, codes):
    r = op.setdefault("responses", {})
    for c in codes:
        if c not in r or c not in ("200", "201"):
            r[c] = problem(c)
    for c, v in r.items():
        if c.startswith("2"):
            v.setdefault("headers", {}).update(copy.deepcopy(CORR))
    op["responses"] = dict(sorted(r.items()))


def path_param(name, pattern=ID, fmt=None):
    s = {"type": "string", "pattern": pattern, "maxLength": 128}
    if fmt:
        s = {"type": "string", "format": fmt}
    return {"name": name, "in": "path", "required": True, "schema": s}


def json_body(schema, required=True):
    return {"required": required, "content": {"application/json": {"schema": schema}}}


def ok(schema, code="200", desc="OK", media="application/json"):
    return {code: {"description": desc, "content": {media: {"schema": schema}}}}


def obj(props, required=(), extra=False):
    o = {"type": "object", "properties": props, "additionalProperties": extra}
    if required:
        o["required"] = list(required)
    return o


def s(maxlen=128, pattern=None, enum=None, desc=None):
    o = {"type": "string"}
    if enum:
        o["enum"] = enum
    else:
        o["minLength"] = 1
        o["maxLength"] = maxlen
    if pattern:
        o["pattern"] = pattern
    if desc:
        o["description"] = desc
    return o


def page_of(ref):
    return obj({"items": {"type": "array", "items": ref}, "page": {"type": "integer", "minimum": 0},
                "size": {"type": "integer", "minimum": 1, "maximum": 100}, "totalItems": {"type": "integer", "format": "int64"}},
               ["items", "page", "size", "totalItems"])


PAGE_PARAMS = [
    {"name": "page", "in": "query", "required": False, "schema": {"type": "integer", "minimum": 0, "maximum": 21474836, "default": 0}},
    {"name": "size", "in": "query", "required": False, "schema": {"type": "integer", "minimum": 1, "maximum": 100, "default": 20}},
]
ESTABLISHMENT = ["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"]
LIFECYCLE = ["PENDING", "ACTIVE", "SUSPENDED", "REVOKED", "TERMINATED"]
PROCESS = ["NONE", "ACCEPTED", "REVOCATION_REQUESTED", "REVOCATION_PENDING", "REACTIVATION_REQUESTED", "REACTIVATION_PENDING"]
ACTIONS = ["REQUEST_REVOCATION", "ACCEPT_REVOCATION", "REJECT_REVOCATION", "SUSPEND", "REQUEST_REACTIVATION", "REACTIVATE", "TERMINATE"]
REASONS = ["MISSING_CONTRACT_DATA", "SCHEMA_OR_CONTENT_VALIDATION_FAILURE", "PAYLOAD_INTEGRITY_MISMATCH", "CONTRACT_VALIDITY_ISSUE",
           "CONSUMER_CREDENTIAL_TRUST_ISSUE", "PROVIDER_CREDENTIAL_TRUST_ISSUE", "INVALID_CONSUMER_SIGNATURE", "INVALID_PROVIDER_SIGNATURE",
           "TECHNICAL_VALIDATION_ERROR", "EXISTING_USAGE_CONTRACT", "ESTABLISHMENT_TIMEOUT"]


def common_problem(d):
    pr = d["components"]["schemas"]["Problem"]
    pr["properties"]["type"] = {"type": "string", "description": "urn:problem-type:simpl:<code> (D27)."}
    pr["properties"]["instance"] = {"type": "string", "format": "uri-reference", "description": "Relative URI reference (D57)."}
    pr["properties"]["correlationId"] = {"type": "string"}
    pr["properties"]["errors"] = {"type": "array", "items": obj({"field": {"type": "string"}, "message": {"type": "string"}}, ["field", "message"])}
    d["info"]["version"] = "2.0.0"
    for p, ops in d["paths"].items():
        for m, op in ops.items():
            if m not in ("get", "post", "put", "patch", "delete"):
                continue
            for prm in op.get("parameters", []):
                if prm.get("in") == "path" and prm["name"] in ("contractNegotiationId", "contractDefinitionId"):
                    prm["schema"] = {"type": "string", "pattern": ID, "maxLength": 128}
            op["parameters"] = [x for x in op.get("parameters", []) if x.get("name") != "X-Correlation-Id"] + [
                {"name": "X-Correlation-Id", "in": "header", "required": False, "schema": {"type": "string"},
                 "description": "Kept when it matches ^[A-Za-z0-9-]{1,64}$; any other value is replaced by a new id, never refused."}]


def manager():
    d = yaml.safe_load(open(os.path.join(INPUT, "contract-manager-be", "openapi3-v1.yaml")))
    common_problem(d)
    sch = d["components"]["schemas"]
    d["components"]["securitySchemes"] = {
        "ApiKeyAuth": {"type": "apiKey", "in": "header", "name": "X-Api-Key", "description": "One key per caller (D50)."},
        "BearerAuth": {"type": "http", "scheme": "bearer", "bearerFormat": "JWT", "description": "Keycloak access token; roles CONTRACT_READ, CONTRACT_WRITE in realm_access.roles."},
    }
    paths = d["paths"]
    paths.pop("/contractOffers/{contractNegotiationId}/update", None)  # D37: not built, 405
    paths["/health"]["get"]["security"] = []
    paths["/health"]["get"]["responses"]["200"]["content"] = {"application/vnd.spring-boot.actuator.v3+json": {"schema": {"$ref": "#/components/schemas/HealthResponse"}}}
    paths["/health"]["get"]["responses"]["503"] = {"description": "Store not reachable.", "content": {"application/vnd.spring-boot.actuator.v3+json": {"schema": {"$ref": "#/components/schemas/HealthResponse"}}}}

    sch["ContractSearchConfirmation"] = obj({"activeContractFound": {"type": "boolean"}, "contractAgreementId": s(), "contractDefinitionId": s()}, ["activeContractFound"])
    sch["ContractSearchParams"] = obj({"consumerId": s(pattern=PARTICIPANT), "assetId": s(), "providerId": s(pattern=PARTICIPANT),
                                       "contractAgreementId": s(), "contractDefinitionId": s()}, ["consumerId", "assetId"])
    sch["ContractAgreementCreate"] = obj({
        "contractNegotiationId": s(pattern=ID), "assetId": s(), "providerId": s(pattern=PARTICIPANT), "consumerId": s(pattern=PARTICIPANT),
        "contractOfferId": s(), "humanReadable": s(1048576, desc="HTML of the D30 allow list, at most 1 MiB."), "hash": s(64, HASH),
        "resourceName": s(256), "providerName": s(256), "consumerName": s(256)},
        ["contractNegotiationId", "assetId", "providerId", "consumerId", "humanReadable", "hash"])
    sch["ContractAgreementData"]["properties"]["lifecycleStatus"] = s(enum=LIFECYCLE)
    for f in ("consumerSignatureDate", "providerSignatureDate"):
        sch["ContractAgreementData"]["properties"][f] = DT
    sch["ContractOfferReceipt"] = obj({
        "humanReadable": s(1048576), "hash": s(64, HASH), "status": s(enum=["CREATED"]), "assetId": s(), "providerId": s(pattern=PARTICIPANT),
        "consumerId": s(pattern=PARTICIPANT), "contractAgreementId": s(), "resourceName": s(256), "providerName": s(256), "consumerName": s(256)},
        ["humanReadable", "hash"])
    sch["OfferDecision"] = obj({"contractNegotiationId": s(), "status": s(enum=["APPROVED", "REJECTED"])}, ["contractNegotiationId", "status"])
    sch["AgreementSearchFilter"] = obj({"assetId": s(), "consumerId": s(pattern=PARTICIPANT), "providerId": s(pattern=PARTICIPANT),
                                        "contractDefinitionId": s()})
    for name in ("StatusUpdate", "ContractOfferStatusUpdate"):
        if name in sch:
            sch[name]["additionalProperties"] = False
    sch["ContractSearchResponse"] = page_of({"$ref": "#/components/schemas/ContractSearchItem"})
    sch["UsageContract"] = {"type": "object", "properties": {
        "contractNegotiationId": s(), "side": s(enum=["PROVIDER", "CONSUMER"]), "contractAgreementId": s(), "contractDefinitionId": s(),
        "contractOfferId": s(), "resourceDescriptionId": s(), "resourceName": s(256), "providerId": s(), "providerName": s(256),
        "consumerId": s(), "consumerName": s(256), "establishmentStatus": s(enum=ESTABLISHMENT), "lifecycleStatus": s(enum=LIFECYCLE),
        "processStatus": s(enum=PROCESS), "offerStatus": s(enum=["CREATED", "ACCEPTED", "REJECTED"]),
        "availableActions": {"type": "array", "items": {"type": "string"}},
        "validation": obj({"result": s(enum=["PENDING", "SUCCESS", "REJECTED", "FAILED"]), "rejectionReason": s(enum=REASONS), "detail": s(1000), "validatedAt": DT}),
        "lastRequest": obj({"action": s(enum=ACTIONS), "reason": s(1000), "requestedBy": s(enum=["SELF", "COUNTERPARTY"]), "requestedDate": DT}),
        "consentAssertion": obj({"consentAssertionId": s(), "status": s(), "manageUrl": {"type": "string", "format": "uri"}}),
        "consumerSignatureDate": DT, "providerSignatureDate": DT, "expirationDate": DT, "createdDate": DT, "lastUpdatedDate": DT},
        "required": ["contractNegotiationId", "side", "establishmentStatus", "lifecycleStatus", "processStatus", "createdDate", "lastUpdatedDate"]}
    sch["LifecycleActionRequest"] = obj({"action": s(enum=ACTIONS), "reason": s(1000, desc="Required for five actions (D22).")}, ["action"])
    sch["LifecycleMessage"] = obj({"messageId": {"type": "string", "format": "uuid"}, "action": s(enum=ACTIONS), "reason": s(1000),
                                   "occurredAt": DT, "senderId": s(pattern=PARTICIPANT)}, ["messageId", "action", "senderId"])
    sch["ContractStatistics"] = obj({"usageContractsByStatus": {"type": "array", "items": obj({"status": s(enum=ESTABLISHMENT), "count": {"type": "integer", "format": "int64"}}, ["status", "count"])},
                                     "generatedDate": DT}, ["usageContractsByStatus", "generatedDate"])
    sch["ContractClauseDocument"] = obj({"documentId": {"type": "string", "format": "uuid"}, "documentName": s(256),
                                         "mediaType": s(enum=["application/pdf", "text/plain", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"]),
                                         "hash": s(64, HASH), "hashAlgorithm": s(enum=["SHA-256"]), "documentReference": s(512)},
                                        ["documentId", "documentName", "mediaType", "hash", "hashAlgorithm", "documentReference"])
    reason_rule = [{"properties": {"action": {"enum": ["ACCEPT_REVOCATION", "REACTIVATE"]}}}, {"required": ["reason"]}]
    sch["LifecycleActionRequest"]["anyOf"] = copy.deepcopy(reason_rule)
    sch["LifecycleMessage"]["anyOf"] = copy.deepcopy(reason_rule)
    for name in ("ContractAgreementCreate", "ContractOfferReceipt"):
        sch[name]["description"] = "hash must be the SHA-256 (lower-case hex) of humanReadable; a mismatch answers 400 (D38)."
    sch["Initiated"] = obj({"contractNegotiationId": s(), "status": s(enum=ESTABLISHMENT)}, ["contractNegotiationId", "status"])

    key = [{"ApiKeyAuth": []}]
    base = ["400", "401", "403", "405", "406", "500"]
    body = base + ["413", "415"]

    def op(p, m, caller, codes, **kw):
        o = paths[p][m]
        o["security"] = key
        o["description"] = (o.get("description", "") + f"\n\nCaller: {caller} (D50).").strip()
        o.update(kw)
        responses(o, codes)
        return o

    op("/agreements/{contractNegotiationId}/search", "post", "connector (CM_API_KEY_CONNECTOR)", body,
       requestBody=json_body({"$ref": "#/components/schemas/ContractSearchParams"}),
       responses=ok({"$ref": "#/components/schemas/ContractSearchConfirmation"}))
    o = op("/agreements/search", "post", "connector", body, requestBody=json_body({"$ref": "#/components/schemas/AgreementSearchFilter"}, False),
           responses=ok({"$ref": "#/components/schemas/ContractSearchResponse"}))
    o["parameters"] = [x for x in o.get("parameters", []) if x.get("in") != "query"] + PAGE_PARAMS
    op("/agreements/{contractAgreementId}", "get", "connector", base + ["404"])
    f = op("/agreements/{contractAgreementId}/file", "get", "connector", base + ["404"])
    f["responses"]["200"] = {"description": "The Provider's signed usage contract VC (D54).", "headers": copy.deepcopy(CORR), "content": {
        "application/json": {"schema": {"$ref": "#/components/schemas/VerifiableCredential"}}, "text/plain": {"schema": {"type": "string"}}}}
    op("/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create", "post", "connector", body + ["409"],
       requestBody=json_body({"$ref": "#/components/schemas/ContractAgreementCreate"}),
       responses=ok({"$ref": "#/components/schemas/ConfirmationResponse"}, "201", "Created"))
    op("/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue", "post", "connector", body + ["404", "409"],
       responses=ok({"$ref": "#/components/schemas/ConfirmationResponse"}, "201", "Signed by the Provider; status FINALIZING (D40)."))
    op("/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status", "patch", "connector", body + ["404", "409"])
    op("/verifications/{contractNegotiationId}", "put", "connector", body + ["404", "409"])
    op("/contractOffers/{contractNegotiationId}", "post", "connector", body + ["409"],
       requestBody=json_body({"$ref": "#/components/schemas/ContractOfferReceipt"}))
    op("/contractOffers/{contractNegotiationId}/{operation}", "patch", "Contract UI backend (CM_API_KEY_UI_BACKEND)", base + ["404", "409"],
       responses=ok({"$ref": "#/components/schemas/OfferDecision"}))
    for p in ("/agreements/{contractAgreementId}", "/agreements/{contractAgreementId}/file",
              "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create",
              "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue",
              "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status"):
        for m, o2 in paths[p].items():
            for prm in o2.get("parameters", []):
                if prm["name"] == "contractAgreementId":
                    prm["schema"] = {"type": "string", "format": "uuid"}

    bearer_r = [{"BearerAuth": []}]
    neg = path_param("contractNegotiationId")
    paths["/usageContracts"] = {"get": {"operationId": "listUsageContracts", "tags": ["usage contracts"], "security": bearer_r,
        "description": "Caller: users with CONTRACT_READ or CONTRACT_WRITE (D21, D45).",
        "parameters": [{"name": n, "in": "query", "required": False, "schema": sc} for n, sc in [
            ("contractNegotiationId", s(pattern=ID)), ("resourceName", s(256)), ("providerName", s(256)),
            ("lifecycleStatus", s(enum=LIFECYCLE)), ("processStatus", s(enum=PROCESS))]] + PAGE_PARAMS,
        "responses": ok(page_of({"$ref": "#/components/schemas/UsageContract"}))}}
    responses(paths["/usageContracts"]["get"], base)
    paths["/usageContracts/{contractNegotiationId}"] = {"get": {"operationId": "getUsageContract", "tags": ["usage contracts"], "security": bearer_r,
        "description": "Caller: users with CONTRACT_READ or CONTRACT_WRITE. consentAssertion is read live (D23).",
        "parameters": [neg], "responses": ok({"$ref": "#/components/schemas/UsageContract"})}}
    responses(paths["/usageContracts/{contractNegotiationId}"]["get"], base + ["404"])
    paths["/usageContracts/{contractNegotiationId}/actions"] = {"post": {"operationId": "performLifecycleAction", "tags": ["usage contracts"], "security": bearer_r,
        "description": "Caller: users with CONTRACT_WRITE (D7, D22). The counter-party is told first.",
        "parameters": [neg], "requestBody": json_body({"$ref": "#/components/schemas/LifecycleActionRequest"}),
        "responses": ok({"$ref": "#/components/schemas/UsageContract"})}}
    responses(paths["/usageContracts/{contractNegotiationId}/actions"]["post"], body + ["404", "409"])
    paths["/usageContracts/{contractNegotiationId}/lifecycleMessages"] = {"post": {"operationId": "receiveLifecycleMessage", "tags": ["usage contracts"], "security": key,
        "description": "Caller: connector, relaying the counter-party (D43, D44). Idempotent on messageId.",
        "parameters": [neg], "requestBody": json_body({"$ref": "#/components/schemas/LifecycleMessage"}),
        "responses": ok({"$ref": "#/components/schemas/UsageContract"})}}
    responses(paths["/usageContracts/{contractNegotiationId}/lifecycleMessages"]["post"], body + ["404", "409"])
    paths["/reporting/contractStatistics"] = {"get": {"operationId": "getContractStatistics", "tags": ["reporting"], "security": key,
        "description": "Caller: monitoring (CM_API_KEY_MONITORING).", "responses": ok({"$ref": "#/components/schemas/ContractStatistics"})}}
    responses(paths["/reporting/contractStatistics"]["get"], base)
    paths["/contractClauseDocuments"] = {"post": {"operationId": "uploadContractClauseDocument", "tags": ["documents"], "security": [{"BearerAuth": []}],
        "description": "Caller: users with CONTRACT_WRITE (D25). pdf, txt or docx up to 10 MiB, type checked against the content.",
        "requestBody": {"required": True, "content": {"multipart/form-data": {"schema": obj({"file": {"type": "string", "format": "binary"}}, ["file"])}}},
        "responses": ok({"$ref": "#/components/schemas/ContractClauseDocument"}, "201", "Stored")}}
    responses(paths["/contractClauseDocuments"]["post"], body)
    return d


def ui():
    d = yaml.safe_load(open(os.path.join(INPUT, "contract-ui-be", "openapi3-v1.yaml")))
    common_problem(d)
    sch = d["components"]["schemas"]
    d["components"]["securitySchemes"]["BearerAuth"] = {"type": "http", "scheme": "bearer", "bearerFormat": "JWT"}
    paths = d["paths"]
    paths["/health"]["get"]["security"] = []
    sch["ContractOffer"] = obj({"humanReadable": s(1048576), "hash": s(64, HASH), "status": s(enum=["CREATED"])}, ["humanReadable", "hash"])
    sch["ContractOfferResponse"] = obj({"contractNegotiationId": s(), "humanReadable": {"type": "string"}, "hash": s(64, HASH),
                                        "status": s(enum=["CREATED", "ACCEPTED", "REJECTED", "TERMINATED"]), "createdDate": DT, "lastUpdatedDate": DT},
                                       ["contractNegotiationId", "humanReadable", "hash", "status", "createdDate", "lastUpdatedDate"])
    sch["OfferUrl"] = obj({"offerUrl": {"type": "string", "format": "uri"}}, ["offerUrl"])
    sch["OfferDecision"] = obj({"contractNegotiationId": s(), "status": s(enum=["ACCEPTED", "REJECTED"])}, ["contractNegotiationId", "status"])
    base = ["400", "401", "403", "405", "406", "500"]
    c = paths["/contractOffers/{contractNegotiationId}"]["post"]
    c["security"] = [{"ApiKeyAuth": []}]
    c["description"] = "Caller: Contract Manager (UI_API_KEY)."
    c["requestBody"] = json_body({"$ref": "#/components/schemas/ContractOffer"})
    c["responses"] = ok({"$ref": "#/components/schemas/OfferUrl"}, "201", "Created (D56)")
    responses(c, base + ["409", "413", "415"])
    g = paths["/contractOffers/{contractNegotiationId}"]["get"]
    g["security"] = [{"BearerAuth": []}]
    g["responses"] = ok({"$ref": "#/components/schemas/ContractOfferResponse"})
    responses(g, base + ["404"])
    l = paths["/contractOffers"]["get"]
    l["security"] = [{"BearerAuth": []}]
    l["parameters"] = [x for x in l.get("parameters", []) if x.get("in") != "query"] + PAGE_PARAMS
    l["responses"] = ok(page_of({"$ref": "#/components/schemas/ContractOfferResponse"}))
    responses(l, base)
    pt = paths["/contractOffers/{contractNegotiationId}/{operation}"]["patch"]
    pt["security"] = [{"BearerAuth": []}]
    pt["description"] = "Caller: users with CONTRACT_WRITE. operation is ACCEPTED or REJECTED."
    for prm in pt.get("parameters", []):
        if prm["name"] == "operation":
            prm["schema"] = {"type": "string", "enum": ["ACCEPTED", "REJECTED"]}
    pt.pop("requestBody", None)
    pt["responses"] = ok({"$ref": "#/components/schemas/OfferDecision"})
    responses(pt, base + ["404", "409"])
    return d


PLAIN = r"^[^\x00-\x08\x0B\x0C\x0E-\x1F\x7F-\x9F]*$"
ID_FIELDS = ("assetId", "contractOfferId", "contractDefinitionId", "contractNegotiationId")
TEXT_FIELDS = ("resourceName", "providerName", "consumerName", "reason")


def tighten(d):
    """Field rules the code applies everywhere (D30, D36): id pattern, UUID agreement ids, plain text."""
    def walk(node):
        if isinstance(node, dict):
            props = node.get("properties")
            if isinstance(props, dict):
                for k, v in props.items():
                    if not isinstance(v, dict) or v.get("type") != "string" or "enum" in v:
                        continue
                    if k in ID_FIELDS:
                        v["pattern"] = ID
                    elif k == "contractAgreementId":
                        v.pop("maxLength", None)
                        v.pop("minLength", None)
                        v["format"] = "uuid"
                    elif k in TEXT_FIELDS:
                        v["pattern"] = PLAIN
            for v in node.values():
                walk(v)
        elif isinstance(node, list):
            for v in node:
                walk(v)
    walk(d.get("components", {}).get("schemas", {}))
    for ops in d["paths"].values():
        for op in ops.values():
            if isinstance(op, dict):
                for prm in op.get("parameters", []):
                    if prm.get("in") == "query" and prm["name"] in TEXT_FIELDS:
                        prm["schema"]["pattern"] = PLAIN
                    if prm.get("in") == "query" and prm["name"] in ID_FIELDS:
                        prm["schema"]["pattern"] = ID
    return d


def write(d, name, resource):
    tighten(d)
    out = os.path.join(HERE, name)
    with open(out, "w") as fh:
        yaml.safe_dump(d, fh, sort_keys=False, allow_unicode=True, width=140)
    os.makedirs(os.path.dirname(resource), exist_ok=True)
    shutil.copyfile(out, resource)


if __name__ == "__main__":
    work = os.path.join(HERE, "..")
    write(manager(), "contract-manager-openapi.yaml", os.path.join(work, "contract-manager/src/main/resources/api/openapi.yaml"))
    write(ui(), "contract-ui-openapi.yaml", os.path.join(work, "contract-ui/src/main/resources/api/openapi.yaml"))
    shutil.copyfile(os.path.join(HERE, "contract-manager-asyncapi.yaml"), os.path.join(work, "contract-manager/src/main/resources/api/asyncapi.yaml"))
