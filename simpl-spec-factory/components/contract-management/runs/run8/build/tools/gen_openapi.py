"""Derives the decided 2.0.0 contracts (D49) from the input OpenAPI files.

Run: python3 tools/gen_openapi.py <input-specs-dir>
Writes contract-manager and contract-ui openapi.yaml under src/main/resources/openapi.
"""
import copy
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
SPECS = Path(sys.argv[1])

PROBLEM = {
    "type": "object",
    "description": "RFC 9457 problem details (D27).",
    "required": ["type", "title", "status"],
    "properties": {
        "type": {"type": "string", "example": "urn:problem-type:simpl:badRequest"},
        "title": {"type": "string"},
        "status": {"type": "integer"},
        "detail": {"type": "string"},
        "instance": {"type": "string"},
        "correlationId": {"type": "string"},
        "errors": {"type": "array", "items": {"type": "object", "properties": {
            "field": {"type": "string"}, "message": {"type": "string"}}}},
    },
}
TEXT = {
    "400": "Invalid request (validation error, invalid JSON, unknown or repeated query parameter).",
    "401": "Missing or invalid credentials.",
    "403": "The credentials are valid but not allowed for this operation.",
    "404": "Not found.",
    "405": "Method not allowed; the Allow header lists the allowed methods.",
    "406": "The Accept header asks for a media type this operation cannot produce.",
    "409": "Conflict with the current state.",
    "413": "The request body is too large.",
    "415": "Unsupported or missing Content-Type.",
    "500": "Internal or dependency failure (store, neighbour, open circuit breaker).",
}


def problem(code):
    return {"description": TEXT[code], "content": {"application/problem+json": {
        "schema": {"$ref": "#/components/schemas/Problem"}}}}


def obj(props, required=()):
    s = {"type": "object", "properties": props}
    if required:
        s["required"] = list(required)
    return s


STR = {"type": "string"}
ID = {"type": "string", "pattern": "^[A-Za-z0-9:-]{1,128}$"}
PID = {"type": "string", "pattern": "^[A-Za-z0-9:.%_-]{1,256}$"}
DATE = {"type": "string", "format": "date-time"}
PAGE = lambda item: obj({"items": {"type": "array", "items": item}, "page": {"type": "integer"},
                         "size": {"type": "integer"}, "totalItems": {"type": "integer"}},
                        ["items", "page", "size", "totalItems"])
PAGE_PARAMS = [
    {"name": "page", "in": "query", "schema": {"type": "integer", "minimum": 0, "default": 0}},
    {"name": "size", "in": "query", "schema": {"type": "integer", "minimum": 1, "maximum": 100, "default": 20}},
]


def json_body(schema, required=True):
    return {"required": required, "content": {"application/json": {"schema": schema}}}


def ok(code, schema, description="Success", media="application/json"):
    return {code: {"description": description, "content": {media: {"schema": schema}}}}


def finish(doc, security_default):
    doc["openapi"] = "3.0.3"
    doc["info"]["version"] = "2.0.0"
    doc.setdefault("components", {}).setdefault("schemas", {})["Problem"] = PROBLEM
    for path, ops in doc["paths"].items():
        for method, op in ops.items():
            if method == "parameters":
                continue
            if path == "/health":
                op["security"] = []
                continue
            op.setdefault("security", security_default)
            responses = op.setdefault("responses", {})
            for code in list(responses):
                if code.startswith(("4", "5")):
                    del responses[code]
            codes = ["400", "401", "403", "404", "405", "406", "500"]
            if "requestBody" in op:
                codes += ["413", "415"]
            codes += op.pop("x-extra-codes", [])
            for code in sorted(set(codes)):
                responses[code] = problem(code)
    return doc


def manager():
    doc = yaml.safe_load((SPECS / "contract-manager-be/openapi3-v1.yaml").read_text())
    doc["servers"] = [{"url": "http://localhost:8085/contract/v1", "description": "Contract Manager"}]
    doc["paths"].pop("/contractOffers/{contractNegotiationId}/update", None)
    sc = doc["components"]["securitySchemes"]
    sc["ApiKeyAuth"] = {"type": "apiKey", "in": "header", "name": "X-Api-Key"}
    sc["BearerAuth"] = {"type": "http", "scheme": "bearer", "bearerFormat": "JWT"}
    schemas = doc["components"]["schemas"]
    schemas["ContractAgreementCreate"] = obj({
        "contractNegotiationId": ID, "contractOfferId": STR, "assetId": STR, "resourceName": STR,
        "providerId": PID, "providerName": STR, "consumerId": PID, "consumerName": STR,
        "humanReadable": {"type": "string", "description": "HTML from the allow list (D30)."},
        "hash": {"type": "string", "pattern": "^[0-9a-f]{64}$"}},
        ["contractNegotiationId", "assetId", "providerId", "consumerId", "humanReadable", "hash"])
    doc["paths"]["/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create"]["post"][
        "x-extra-codes"] = ["409"]
    doc["paths"]["/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue"]["post"][
        "x-extra-codes"] = ["409"]
    doc["paths"]["/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status"]["patch"][
        "x-extra-codes"] = ["409"]
    doc["paths"]["/verifications/{contractNegotiationId}"]["put"]["x-extra-codes"] = ["409"]
    doc["paths"]["/contractOffers/{contractNegotiationId}/{operation}"]["patch"]["x-extra-codes"] = ["409"]
    search = doc["paths"]["/agreements/search"]["post"]
    search["parameters"] = [p for p in search.get("parameters", []) if p.get("in") != "query"] + PAGE_PARAMS
    for op in ("/agreements/{contractAgreementId}/file",):
        doc["paths"][op]["get"]["responses"]["200"]["content"].setdefault("text/plain", {"schema": STR})
    neg = {"name": "contractNegotiationId", "in": "path", "required": True, "schema": ID}
    contract = obj({
        "contractNegotiationId": ID, "contractAgreementId": STR, "contractOfferId": STR, "side": STR,
        "assetId": STR, "resourceName": STR, "providerId": STR, "providerName": STR, "consumerId": STR,
        "consumerName": STR, "establishmentStatus": STR, "lifecycleStatus": STR, "processStatus": STR,
        "lastUpdatedDate": DATE, "availableActions": {"type": "array", "items": STR},
        "validation": {"type": "object"}, "lastRequest": {"type": "object"},
        "consentAssertion": {"type": "object"}})
    paths = doc["paths"]
    paths["/usageContracts"] = {"get": {
        "operationId": "listUsageContracts", "tags": ["Usage contracts"],
        "summary": "Lists usage contracts, newest change first (D21).",
        "security": [{"BearerAuth": []}],
        "parameters": [{"name": n, "in": "query", "schema": STR} for n in
                       ("contractNegotiationId", "resourceName", "providerName", "lifecycleStatus",
                        "processStatus")] + PAGE_PARAMS,
        "responses": ok("200", PAGE(contract))}}
    paths["/usageContracts/{contractNegotiationId}"] = {"get": {
        "operationId": "getUsageContract", "tags": ["Usage contracts"], "security": [{"BearerAuth": []}],
        "parameters": [neg], "responses": ok("200", contract)}}
    paths["/usageContracts/{contractNegotiationId}/actions"] = {"post": {
        "operationId": "performLifecycleAction", "tags": ["Usage contracts"],
        "summary": "Requests or answers a lifecycle action; the counter-party is told first (D22).",
        "security": [{"BearerAuth": []}], "parameters": [neg], "x-extra-codes": ["409"],
        "requestBody": json_body(obj({"action": {"type": "string", "enum": [
            "REQUEST_REVOCATION", "ACCEPT_REVOCATION", "REJECT_REVOCATION", "SUSPEND",
            "REQUEST_REACTIVATION", "REACTIVATE", "TERMINATE"]}, "reason": {"type": "string", "maxLength": 1000}}, ["action"])),
        "responses": ok("200", contract)}}
    paths["/usageContracts/{contractNegotiationId}/lifecycleMessages"] = {"post": {
        "operationId": "receiveLifecycleMessage", "tags": ["Usage contracts"],
        "summary": "Receives a lifecycle message from the counter-party; idempotent on messageId (D43).",
        "security": [{"ApiKeyAuth": []}], "parameters": [neg], "x-extra-codes": ["409"],
        "requestBody": json_body(obj({"messageId": {"type": "string", "format": "uuid"}, "senderId": PID,
                                      "action": {"type": "string", "enum": [
                                          "REQUEST_REVOCATION", "ACCEPT_REVOCATION", "REJECT_REVOCATION", "SUSPEND",
                                          "REQUEST_REACTIVATION", "REACTIVATE", "TERMINATE"]},
                                      "reason": STR, "occurredAt": DATE},
                                     ["messageId", "senderId", "action"])),
        "responses": ok("200", contract)}}
    paths["/reporting/contractStatistics"] = {"get": {
        "operationId": "getContractStatistics", "tags": ["Reporting"], "security": [{"ApiKeyAuth": []}],
        "summary": "Counts usage contracts per establishment status (D24).",
        "responses": ok("200", obj({"usageContractsByStatus": {"type": "array", "items": obj(
            {"status": STR, "count": {"type": "integer"}}, ["status", "count"])}, "generatedDate": DATE},
            ["usageContractsByStatus", "generatedDate"]))}}
    paths["/contractClauseDocuments"] = {"post": {
        "operationId": "uploadContractClauseDocument", "tags": ["Contract clause documents"],
        "security": [{"BearerAuth": []}], "summary": "Uploads a pdf, txt or docx file up to 10 MiB (D25).",
        "requestBody": {"required": True, "content": {"multipart/form-data": {"schema": obj(
            {"file": {"type": "string", "format": "binary"}}, ["file"])}}},
        "responses": ok("201", obj({"documentId": STR, "documentName": STR, "mediaType": STR, "hash": STR,
                                    "hashAlgorithm": STR, "documentReference": STR}), "Stored")}}
    return finish(doc, [{"ApiKeyAuth": []}])


def ui():
    doc = yaml.safe_load((SPECS / "contract-ui-be/openapi3-v1.yaml").read_text())
    doc["servers"] = [{"url": "http://localhost:8086/contract-ui/v1", "description": "Contract UI backend"}]
    sc = doc["components"]["securitySchemes"]
    sc["ApiKeyAuth"] = {"type": "apiKey", "in": "header", "name": "X-Api-Key"}
    sc["BearerAuth"] = {"type": "http", "scheme": "bearer", "bearerFormat": "JWT"}
    p = doc["paths"]
    p["/contractOffers/{contractNegotiationId}"]["post"]["security"] = [{"ApiKeyAuth": []}]
    p["/contractOffers/{contractNegotiationId}"]["post"]["x-extra-codes"] = ["409"]
    p["/contractOffers/{contractNegotiationId}"]["post"]["responses"]["201"] = {
        "description": "Offer stored (D56).", "content": {"application/json": {
            "schema": obj({"offerUrl": {"type": "string", "format": "uri"}}, ["offerUrl"])}}}
    p["/contractOffers/{contractNegotiationId}/{operation}"]["patch"]["x-extra-codes"] = ["409"]
    p["/contractOffers/{contractNegotiationId}/{operation}"]["patch"]["responses"]["200"] = {
        "description": "Decision recorded (D54).", "content": {"application/json": {
            "schema": obj({"contractNegotiationId": STR, "status": STR}, ["contractNegotiationId", "status"])}}}
    lst = p["/contractOffers"]["get"]
    lst["parameters"] = [x for x in lst.get("parameters", []) if x.get("in") != "query"] + PAGE_PARAMS
    return finish(doc, [{"BearerAuth": []}])


for name, doc in (("contract-manager", manager()), ("contract-ui", ui())):
    out = ROOT / name / "src/main/resources/openapi/openapi.yaml"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(yaml.safe_dump(doc, sort_keys=False, allow_unicode=True, width=120))
    print("wrote", out)
