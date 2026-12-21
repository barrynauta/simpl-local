#!/usr/bin/env python3
"""Builds the served OpenAPI 2.0.0 files from the published 1.x files plus decisions D36, D37, D44, D46,
D49, D50, D52, D54, D55, D56 and D57, and the AsyncAPI file of D51. Run from work/:

    python3 tools/openapi_v2.py ../input/specs/api
"""

import copy
import sys

import yaml

SRC = sys.argv[1] if len(sys.argv) > 1 else "../input/specs/api"
ID = "^[A-Za-z0-9:-]{1,128}$"
PARTICIPANT = "^[A-Za-z0-9:.%_-]{1,256}$"
UUID = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
HASH = "^[0-9a-f]{64}$"
TITLES = {
    "400": "Bad Request", "401": "Unauthorized", "403": "Forbidden", "404": "Not Found",
    "405": "Method Not Allowed", "406": "Not Acceptable", "409": "Conflict", "413": "Payload Too Large",
    "415": "Unsupported Media Type", "500": "Internal Server Error",
}


def problem(code):
    return {"description": TITLES[code], "content": {"application/problem+json": {"schema": {"$ref": "#/components/schemas/Problem"}}}}


def ok(schema, code="200", description="OK", media="application/json"):
    return {code: {"description": description, "content": {media: {"schema": schema}}}}


def ref(name):
    return {"$ref": "#/components/schemas/" + name}


def string(pattern=None, fmt=None, max_length=None, enum=None):
    s = {"type": "string"}
    if pattern:
        s["pattern"] = pattern
    if fmt:
        s["format"] = fmt
    if max_length:
        s["maxLength"] = max_length
    if enum:
        s["enum"] = enum
    return s


def obj(props, required=(), additional=False):
    o = {"type": "object", "properties": props, "additionalProperties": additional}
    if required:
        o["required"] = list(required)
    return o


def path_param(name, pattern=ID):
    return {"name": name, "in": "path", "required": True, "schema": string(pattern)}


def query_int(name, minimum, maximum, default):
    return {"name": name, "in": "query", "required": False,
            "schema": {"type": "integer", "minimum": minimum, "maximum": maximum, "default": default}}


CORRELATION = {"name": "X-Correlation-Id", "in": "header", "required": False, "schema": string("^[A-Za-z0-9-]{1,64}$")}


def operation(op_id, summary, params, responses, errors, security, body=None, body_media="application/json"):
    op = {"operationId": op_id, "summary": summary, "parameters": params + [CORRELATION], "security": security,
          "responses": dict(responses)}
    for code in errors:
        op["responses"][code] = problem(code)
    if body is not None:
        op["requestBody"] = {"required": True, "content": {body_media: {"schema": body}}}
    return op


PROBLEM = obj({
    "type": string(), "title": string(), "status": {"type": "integer"}, "detail": string(),
    "instance": {"type": "string", "format": "uri-reference"},
    "correlationId": string(),
    "errors": {"type": "array", "items": obj({"field": string(), "message": string()}, ["field", "message"])},
}, ["type", "title", "status"], additional=True)
HEALTH = {"get": {"operationId": "health", "summary": "Health without credentials or details (D52)", "security": [],
                  "responses": ok(obj({"status": string(enum=["UP", "DOWN"]), "groups": {"type": "array", "items": string()}},
                                      ["status"], True))}}
DATE = string(fmt="date-time")


def manager():
    src = yaml.safe_load(open(SRC + "/contract-manager-be/openapi3-v1.yaml"))
    d = {"openapi": src.get("openapi", "3.0.3"), "info": copy.deepcopy(src["info"]), "servers": src["servers"]}
    d["info"]["version"] = "2.0.0"
    d["info"]["description"] = (d["info"].get("description", "") + "\n\nVersion 2.0.0: the decided contract "
                                "(D36, D49, D57). Every error is application/problem+json (D27).").strip()
    key = [{"ApiKeyAuth": []}]
    bearer = [{"BearerAuth": []}]
    n, a, df = path_param("contractNegotiationId"), path_param("contractAgreementId", UUID), path_param("contractDefinitionId")
    std = ["400", "401", "403", "404", "405", "406", "415", "413", "500"]
    get_errors = ["400", "401", "403", "404", "405", "406", "500"]
    create = obj({
        "contractNegotiationId": string(ID), "assetId": string(ID), "providerId": string(PARTICIPANT),
        "consumerId": string(PARTICIPANT), "contractOfferId": string(ID), "resourceName": string(max_length=256),
        "providerName": string(max_length=256), "consumerName": string(max_length=256),
        "humanReadable": string(max_length=1048576), "hash": string(HASH)},
        ["contractNegotiationId", "assetId", "providerId", "consumerId", "humanReadable", "hash"])
    confirmation = obj({"contractAgreementId": string(), "contractDefinitionId": string(),
                        "status": string(enum=["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"])},
                       ["contractAgreementId", "status"])
    agreement = obj({
        "contractAgreementId": string(), "contractDefinitionId": string(), "contractNegotiationId": string(),
        "assetId": string(), "providerId": string(), "consumerId": string(), "contractOfferId": string(),
        "consumerSignatureDate": DATE, "providerSignatureDate": DATE,
        "status": string(enum=["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"]),
        "lifecycleStatus": string(enum=["PENDING", "ACTIVE", "SUSPENDED", "REVOKED", "TERMINATED"])},
        ["contractAgreementId", "status"])
    initiated = obj({"contractNegotiationId": string(), "status": string(enum=["INITIATED"])},
                    ["contractNegotiationId", "status"])
    usage = obj({
        "contractNegotiationId": string(), "side": string(enum=["PROVIDER", "CONSUMER"]),
        "contractAgreementId": string(), "resourceDescriptionId": string(), "resourceName": string(),
        "consumerId": string(), "consumerName": string(), "providerId": string(), "providerName": string(),
        "lifecycleStatus": string(enum=["PENDING", "ACTIVE", "SUSPENDED", "REVOKED", "TERMINATED"]),
        "processStatus": string(enum=["NONE", "ACCEPTED", "REVOCATION_REQUESTED", "REVOCATION_PENDING",
                                      "REACTIVATION_REQUESTED", "REACTIVATION_PENDING"]),
        "establishmentStatus": string(enum=["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"]),
        "offerStatus": string(enum=["CREATED", "ACCEPTED", "REJECTED"]),
        "expirationDate": DATE, "consumerSignatureDate": DATE, "providerSignatureDate": DATE,
        "validation": obj({"result": string(enum=["PENDING", "SUCCESS", "REJECTED", "FAILED"]),
                           "rejectionReason": string(), "detail": string(), "validatedAt": DATE}),
        "lastRequest": obj({"action": string(), "reason": string(), "requestedBy": string(enum=["SELF", "COUNTERPARTY"]),
                            "requestedDate": DATE}),
        "consentAssertion": obj({"consentAssertionId": string(), "status": string(), "manageUrl": string()}),
        "availableActions": {"type": "array", "items": string()},
        "createdDate": DATE, "lastUpdatedDate": DATE}, ["contractNegotiationId", "availableActions"])
    actions = ["REQUEST_REVOCATION", "ACCEPT_REVOCATION", "REJECT_REVOCATION", "SUSPEND", "REQUEST_REACTIVATION",
               "REACTIVATE", "TERMINATE"]
    page = lambda item: obj({"items": {"type": "array", "items": item}, "page": {"type": "integer"},
                             "size": {"type": "integer"}, "totalItems": {"type": "integer"}},
                            ["items", "page", "size", "totalItems"])
    paths = {
        "/health": HEALTH,
        "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create": {"post": operation(
            "createUsageContractOffer", "Provider creates the usage contract offer (D12, D38)", [a, df],
            ok(confirmation, "201", "Created"), std + ["409"], key, create)},
        "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue": {"post": operation(
            "issueUsageContract", "Provider signs manually; 201 FINALIZING, 409 when already signed (D40, D53)", [a, df],
            ok(confirmation, "201", "Created"), std + ["409"], key,
            {**create, "required": []})},
        "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status": {"patch": operation(
            "updateAgreementStatus", "Consumer confirmation FINALIZED or TERMINATED (D40)", [a, df], ok(confirmation),
            std + ["409"], key, obj({"status": string(enum=["FINALIZED", "TERMINATED"])}, ["status"]))},
        "/agreements/{contractAgreementId}": {"get": operation(
            "getAgreement", "Usage contract by agreement id", [a], ok(agreement), get_errors, key)},
        "/agreements/{contractAgreementId}/file": {"get": operation(
            "getAgreementFile", "The signed usage contract VC (D54)", [a],
            {"200": {"description": "OK", "content": {"application/json": {"schema": {"type": "object"}},
                                                     "text/plain": {"schema": string()}}}}, get_errors, key)},
        "/agreements/{contractNegotiationId}/search": {"post": operation(
            "existenceCheck", "Existence check (D11); records an INITIATED negotiation", [n],
            ok(obj({"activeContractFound": {"type": "boolean"}, "contractAgreementId": string(),
                    "contractDefinitionId": string()}, ["activeContractFound"])), std, key,
            obj({"consumerId": string(PARTICIPANT), "assetId": string(ID), "contractAgreementId": string(UUID),
                 "contractDefinitionId": string(ID), "providerId": string(PARTICIPANT)}, ["consumerId", "assetId"]))},
        "/agreements/search": {"post": operation(
            "billingSearch", "Active usage contracts, paged (D46)",
            [query_int("page", 0, 21474836, 0), query_int("size", 1, 100, 20)], ok(page(agreement)), std, key,
            obj({"contractDefinitionId": string(ID), "assetId": string(ID), "providerId": string(PARTICIPANT),
                 "consumerId": string(PARTICIPANT)}))},
        "/verifications/{contractNegotiationId}": {"put": operation(
            "verifyCredential", "Submit the counter-party's signed VC; validation runs asynchronously (D16, D17)", [n],
            ok(initiated), std + ["409"], key,
            obj({"@context": {}, "type": {}, "issuer": {}, "credentialSubject": {}},
                ["@context", "type", "issuer", "credentialSubject"], True))},
        "/contractOffers/{contractNegotiationId}": {"post": operation(
            "receiveOffer", "Consumer side receives the offer (D12)", [n], ok(initiated), std + ["409"], key,
            obj({"humanReadable": string(max_length=1048576), "hash": string(HASH), "status": string(enum=["CREATED"]),
                 "assetId": string(ID), "providerId": string(PARTICIPANT), "consumerId": string(PARTICIPANT),
                 "contractAgreementId": string(UUID), "resourceName": string(max_length=256),
                 "providerName": string(max_length=256), "consumerName": string(max_length=256)},
                ["humanReadable", "hash"]))},
        "/contractOffers/{contractNegotiationId}/{operation}": {"patch": operation(
            "decideOffer", "Consumer accepts or rejects (D14), called by the UI backend",
            [n, {"name": "operation", "in": "path", "required": True, "schema": string(enum=["accept", "reject"])}],
            ok(initiated), get_errors + ["409"], key)},
        "/usageContracts": {"get": operation(
            "listUsageContracts", "Usage contracts overview (D21)",
            [query_int("page", 0, 21474836, 0), query_int("size", 1, 100, 20)]
            + [{"name": q, "in": "query", "required": False, "schema": string(max_length=256)}
               for q in ["contractNegotiationId", "resourceName", "providerName"]]
            + [{"name": "lifecycleStatus", "in": "query", "required": False,
                "schema": string(enum=["PENDING", "ACTIVE", "SUSPENDED", "REVOKED", "TERMINATED"])},
               {"name": "processStatus", "in": "query", "required": False, "schema": string()}],
            ok(page(usage)), get_errors, bearer)},
        "/usageContracts/{contractNegotiationId}": {"get": operation(
            "getUsageContract", "One usage contract (D21)", [n], ok(usage), get_errors, bearer)},
        "/usageContracts/{contractNegotiationId}/actions": {"post": operation(
            "takeLifecycleAction", "A user's lifecycle action (D7), sent to the counter-party first", [n], ok(usage),
            std + ["409"], bearer, obj({"action": string(enum=actions), "reason": string(max_length=1000)}, ["action"]))},
        "/usageContracts/{contractNegotiationId}/lifecycleMessages": {"post": operation(
            "receiveLifecycleMessage", "The counter-party's lifecycle action (D7, D44)", [n], ok(usage), std + ["409"], key,
            obj({"messageId": string(UUID), "action": string(enum=actions), "reason": string(max_length=1000),
                 "occurredAt": DATE, "senderId": string(PARTICIPANT)}, ["messageId", "action", "senderId"]))},
        "/reporting/contractStatistics": {"get": operation(
            "contractStatistics", "Counts per establishment status (monitoring key)", [],
            ok(obj({"usageContractsByStatus": {"type": "array", "items": obj(
                {"status": string(), "count": {"type": "integer"}}, ["status", "count"])}}, additional=True)),
            get_errors, key)},
        "/contractClauseDocuments": {"post": operation(
            "uploadContractClauseDocument", "PDF, plain text or Word document up to 10 MiB (D25)", [],
            ok(obj({"documentId": string(fmt="uuid"), "documentName": string(), "mediaType": string(),
                    "hash": string(HASH), "hashAlgorithm": string(enum=["SHA-256"]), "documentReference": string()},
                   ["documentId", "hash"]), "201", "Created"),
            std, bearer, obj({"file": string(fmt="binary")}, ["file"]), "multipart/form-data")},
        "/openapi.yaml": {"get": {"operationId": "openapi", "summary": "This document", "security": key,
                                  "responses": {"200": {"description": "OK",
                                                        "content": {"application/yaml": {"schema": string()}}}}}},
    }
    d["paths"] = paths
    d["components"] = {
        "securitySchemes": {
            "ApiKeyAuth": {"type": "apiKey", "in": "header", "name": "X-Api-Key",
                           "description": "One key per calling service with its own scope (D50)"},
            "BearerAuth": {"type": "openIdConnect",
                           "openIdConnectUrl": "/realms/simpl/.well-known/openid-configuration",
                           "description": "Keycloak access token; realm roles CONTRACT_READ and CONTRACT_WRITE (D26)"}},
        "schemas": {"Problem": PROBLEM}}
    d["security"] = key
    return d


def ui():
    src = yaml.safe_load(open(SRC + "/contract-ui-be/openapi3-v1.yaml"))
    d = {"openapi": src.get("openapi", "3.0.3"), "info": copy.deepcopy(src["info"]), "servers": src["servers"]}
    d["info"]["version"] = "2.0.0"
    key = [{"ApiKeyAuth": []}]
    bearer = [{"BearerAuth": []}]
    n = path_param("contractNegotiationId")
    offer = obj({"contractNegotiationId": string(), "humanReadable": string(), "hash": string(HASH),
                 "status": string(enum=["CREATED", "ACCEPTED", "REJECTED", "TERMINATED"]),
                 "createdDate": DATE, "lastUpdatedDate": DATE}, ["contractNegotiationId", "status"])
    get_errors = ["400", "401", "403", "404", "405", "406", "500"]
    d["paths"] = {
        "/health": HEALTH,
        "/contractOffers": {"get": operation(
            "getAllContractOffers", "Offers, paged (D36 13)",
            [query_int("page", 0, 21474836, 0), query_int("size", 1, 100, 20)],
            ok(obj({"items": {"type": "array", "items": offer}, "page": {"type": "integer"}, "size": {"type": "integer"},
                    "totalItems": {"type": "integer"}}, ["items", "page", "size", "totalItems"])),
            get_errors, bearer)},
        "/contractOffers/{contractNegotiationId}": {
            "get": operation("getContractOffer", "One offer", [n], ok(offer), get_errors, bearer),
            "post": operation("createContractOffer", "Stores the offer presentation (D9, D56)", [n],
                              ok(obj({"offerUrl": string()}, ["offerUrl"]), "201", "Created"),
                              get_errors + ["409", "413", "415"], key,
                              obj({"humanReadable": string(max_length=1048576), "hash": string(HASH),
                                   "status": string(enum=["CREATED"])}, ["humanReadable", "hash"]))},
        "/contractOffers/{contractNegotiationId}/{operation}": {"patch": operation(
            "decideContractOffer", "Accept or reject (D14, D54)",
            [n, {"name": "operation", "in": "path", "required": True, "schema": string(enum=["ACCEPTED", "REJECTED"])}],
            ok(obj({"contractNegotiationId": string(), "status": string(enum=["ACCEPTED", "REJECTED"])},
                   ["contractNegotiationId", "status"])), get_errors + ["409"], bearer)},
        "/openapi.yaml": {"get": {"operationId": "openapi", "summary": "This document", "security": key,
                                  "responses": {"200": {"description": "OK",
                                                        "content": {"application/yaml": {"schema": string()}}}}}},
    }
    d["components"] = {
        "securitySchemes": {
            "ApiKeyAuth": {"type": "apiKey", "in": "header", "name": "X-Api-Key"},
            "BearerAuth": {"type": "openIdConnect",
                           "openIdConnectUrl": "/realms/simpl/.well-known/openid-configuration"}},
        "schemas": {"Problem": PROBLEM}}
    d["security"] = bearer
    return d


ASYNC = {
    "asyncapi": "3.0.0",
    "info": {"title": "Contract Manager events", "version": "2.0.0",
             "description": "What the Contract Manager publishes (D51). It consumes no Kafka messages."},
    "channels": {"notifications": {
        "address": "notifications",
        "description": "NOTIFICATION_TOPIC, owned by the Notification Service",
        "messages": {"EmailNotification": {"$ref": "#/components/messages/EmailNotification"}}}},
    "operations": {"publishEmailNotification": {
        "action": "send", "channel": {"$ref": "#/channels/notifications"},
        "summary": "Tells the Consumer that the Provider could not validate its signed offer (D20)"}},
    "components": {"messages": {"EmailNotification": {
        "contentType": "application/json",
        "headers": {"type": "object", "required": ["ce_id", "ce_source", "ce_type", "ce_specversion", "ce_time"],
                    "properties": {"ce_id": {"type": "string", "description": "UUIDv7"},
                                   "ce_source": {"type": "string", "const": "contract-manager"},
                                   "ce_type": {"type": "string"}, "ce_specversion": {"type": "string", "const": "1.0"},
                                   "ce_time": {"type": "string", "format": "date-time"},
                                   "ce_correlationid": {"type": "string"},
                                   "content-type": {"type": "string", "const": "application/json"}}},
        "payload": {"type": "object", "required": ["channel", "to", "subject", "message"],
                    "properties": {"channel": {"type": "string", "const": "EMAIL"},
                                   "to": {"type": "array", "items": {"type": "string", "format": "email"}},
                                   "cc": {"type": "array", "items": {"type": "string"}},
                                   "subject": {"type": "string"}, "message": {"type": "string"}}}}}},
}

if __name__ == "__main__":
    dump = lambda data, path: open(path, "w").write(yaml.safe_dump(data, sort_keys=False, allow_unicode=True, width=120))
    dump(manager(), "contract-manager/src/main/resources/openapi.yaml")
    dump(ui(), "contract-ui/src/main/resources/openapi.yaml")
    dump(ASYNC, "contract-manager/src/main/resources/asyncapi.yaml")
    dump(manager(), "docs/api/contract-manager-openapi.yaml")
    dump(ui(), "docs/api/contract-ui-openapi.yaml")
    dump(ASYNC, "docs/api/contract-manager-asyncapi.yaml")
    print("written")
