"""Builds the decided OpenAPI of this build from the frozen OpenAPI in input/specs/api.

Keeps the in-scope operations (D2), bundles common-components.yaml, adds GET /schemas/{schemaName} (D16),
401 on every secured operation (D26), 409 on PATCH (D10), 503 for an unavailable store, and the servers entry
of the build profile. Run: python3 tools/make_openapi.py <input/specs/api> <output.yaml>
"""
import copy
import json
import sys

import yaml

src_dir, out = sys.argv[1], sys.argv[2]
main = yaml.safe_load(open(f"{src_dir}/schema_openapi.yaml"))
common = yaml.safe_load(open(f"{src_dir}/common/common-components.yaml"))
EXT = "./common/common-components.yaml#/"


def rewrite(node):
    if isinstance(node, dict):
        return {k: (v.replace(EXT, "#/") if k == "$ref" and isinstance(v, str) else rewrite(v)) for k, v in node.items()}
    if isinstance(node, list):
        return [rewrite(x) for x in node]
    return node


for section, items in common["components"].items():
    target = main["components"].setdefault(section, {})
    for name, value in items.items():
        existing = target.get(name)
        if existing is None or (isinstance(existing, dict) and str(existing.get("$ref", "")).startswith(EXT)):
            target[name] = copy.deepcopy(value)
main = rewrite(main)

keep = {
    "/schemas": ["get", "post"],
    "/schemas/{schemaName}": ["patch"],
    "/schemas/{schemaName}/versions": ["get", "post"],
    "/schemas/{schemaName}/{version}": ["get"],
    "/webhooks": ["get", "post"],
    "/webhooks/{webhookId}": ["delete"],
}
main["paths"] = {p: {m: v for m, v in main["paths"][p].items() if m in keep[p] or not isinstance(v, dict)} for p in keep}
main["servers"] = [{"url": "http://localhost:8296/v1", "description": "Local stack of this build"}]
info = main.setdefault("info", {})
info["description"] = (info.get("description", "") + "\n\nDecided contract of this build: in-scope operations only (D2), with "
                       "GET /schemas/{schemaName} (D16), 401 (D26), 409 on PATCH (D10) and 503 when the store is unavailable.").strip()

R = main["components"]["responses"]
R["UnauthorizedErrorResponse"] = copy.deepcopy(common["components"]["responses"]["unauthorizedErrorResponse"])
R.pop("unauthorizedErrorResponse", None)
R["ServiceUnavailableResponse"] = {
    "description": "Service Unavailable. The schema store cannot be reached.",
    "content": {"application/problem+json": {"schema": {"$ref": "#/components/schemas/Problem"}, "example": {
        "type": "urn:problem-type:simpl:serviceUnavailable",
        "href": "https://www.belgif.be/specification/rest/api-guide/problems/serviceUnavailable.html",
        "title": "Service Unavailable", "status": 503,
        "detail": "The schema store is not available. Please try again later.",
        "instance": "urn:uuid:123e4567-e89b-12d3-a456-426614174000"}}}}
R["SchemaStatusConflictResponse"] = {
    "description": "Conflict. The schema already has the requested status (D10).",
    "content": {"application/problem+json": {"schema": {"$ref": "#/components/schemas/Problem"}, "example": {
        "type": "urn:problem-type:simpl:conflict",
        "href": "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/409",
        "title": "Conflict", "status": 409, "detail": "Schema is already in status REVOKED",
        "instance": "urn:uuid:123e4567-e89b-12d3-a456-426614174000"}}}}
R["ContentNotFoundResponse"] = {
    "description": "Not Found (D47)",
    "content": {"application/problem+json": {"schema": {"$ref": "#/components/schemas/Problem"}, "example": {
        "type": "urn:problem-type:iana:notFound",
        "title": "Not Found", "status": 404, "detail": "Schema with name 'ApplicationShape' was not found",
        "instance": "urn:uuid:123e4567-e89b-12d3-a456-426614174000"}}}}

version_get = main["paths"]["/schemas/{schemaName}/{version}"]["get"]
latest = copy.deepcopy(version_get)
latest["summary"] = "Get the content of the latest version of a schema (D16)"
latest["description"] = ("Returns the stored Turtle content of the latest version of the schema (PUBLISHED or REVOKED) "
                         "and a Location header with the URI of that version.")
latest.pop("operationId", None)
latest["parameters"] = [p for p in latest.get("parameters", [])
                        if p.get("name") in ("schemaName", "schemaType") or "$ref" in p]
latest["responses"]["404"] = {"$ref": "#/components/responses/ContentNotFoundResponse"}
main["paths"]["/schemas/{schemaName}"]["get"] = latest
main["paths"]["/schemas/{schemaName}"] = {"get": latest, "patch": main["paths"]["/schemas/{schemaName}"]["patch"]}
main["paths"]["/schemas/{schemaName}"]["patch"]["responses"]["409"] = {"$ref": "#/components/responses/SchemaStatusConflictResponse"}

# D31: next is null on the last page; the OpenAPI description says so, its schema lacks nullable.
for name in ("GetAllSchemasResponsePayload",):
    nxt = main["components"]["schemas"].get(name, {}).get("properties", {}).get("next")
    if nxt is not None:
        nxt["nullable"] = True

for path, ops in main["paths"].items():
    for method, op in ops.items():
        if not isinstance(op, dict) or "responses" not in op:
            continue
        op["responses"].setdefault("401", {"$ref": "#/components/responses/UnauthorizedErrorResponse"})
        op["responses"].setdefault("503", {"$ref": "#/components/responses/ServiceUnavailableResponse"})
        op["responses"] = dict(sorted(op["responses"].items()))


# Rules BLG-openapi-opid, BLG-opbody-req, BLG-prop-req, API-21, NFR-04, OWT-A05, OWA-API8: complete the contract.
OPERATION_IDS = {
    ("/schemas", "get"): "listSchemas",
    ("/schemas", "post"): "createSchema",
    ("/schemas/{schemaName}", "get"): "getLatestSchemaContent",
    ("/schemas/{schemaName}", "patch"): "revokeSchema",
    ("/schemas/{schemaName}/versions", "get"): "listSchemaVersions",
    ("/schemas/{schemaName}/versions", "post"): "createSchemaVersion",
    ("/schemas/{schemaName}/{version}", "get"): "getSchemaVersionContent",
    ("/webhooks", "get"): "listWebhooks",
    ("/webhooks", "post"): "createWebhook",
    ("/webhooks/{webhookId}", "delete"): "deleteWebhook",
}
for (path, method), op_id in OPERATION_IDS.items():
    op = main["paths"][path][method]
    op["operationId"] = op_id
    if "requestBody" in op:
        op["requestBody"]["required"] = True
    for param in op.get("parameters", []):
        if param.get("name") == "pageSize":
            param["description"] = (param.get("description", "") + " Values above 1000 are served as 1000.").strip()

S = main["components"]["schemas"]
S["GetAllSchemasResponsePayload"]["required"] = ["page", "totalPages", "total", "pageSize", "next", "metadata"]
S["CreateSchemaResponsePayload"]["required"] = ["schemaName", "schemaVersion", "validationWarnings"]
S["CreateNewVersionSchemaResponsePayload"]["required"] = [
    "name", "description", "title", "schemaType", "version", "changelog", "status", "validationWarnings"]
for name in ("CreateSchemaPayload", "CreateNewSchemaVersionPayload"):
    props = S[name]["properties"]
    for field in ("title", "description", "changelog"):
        if field in props:
            props[field]["maxLength"] = 4000
    props["schemaFile"]["description"] = (props["schemaFile"].get("description", "")
                                          + " A Turtle file named *.ttl, at most 5 MB.").strip()
S["CreateSchemaPayload"]["example"] = {
    "name": "ApplicationShape", "title": "Application Shape", "description": "Schema that defines the Application Resource",
    "resourceType": "Application", "schemaType": "RESOURCE", "schemaFile": "(binary Turtle file application-shape.ttl)"}
S["CreateNewSchemaVersionPayload"]["example"] = {
    "changelog": "Added a length constraint.", "schemaType": "RESOURCE", "schemaFile": "(binary Turtle file)"}
S["CreateWebhookRequest"]["example"] = {
    "targetUrl": "https://catalogue.example.com/events/schemas", "events": ["SchemaPublished", "SchemaRevoked"]}

main["paths"]["/openapi.yaml"] = {"get": {
    "operationId": "getOpenApi", "summary": "This contract", "security": [], "tags": ["documentation"],
    "responses": {"200": {"description": "The decided OpenAPI of this build",
                          "content": {"application/yaml": {"schema": {"type": "string"}}}}}}}
info["description"] += ("\n\nTransport: behind the gateway the API is served over HTTPS only; this local build uses plain "
                        "HTTP on 127.0.0.1 (D38). CORS: the API sends no CORS headers; the UI reaches it through its "
                        "own origin (nginx proxy). Limits: upload 5 MB, title, description and changelog 4000 "
                        "characters, pageSize served up to 1000. Schema events are sent to webhook subscriptions as "
                        "described in D24 (see docs/api-notes.md), without a callbacks object (D44).")


def refs(node, acc):
    if isinstance(node, dict):
        for k, v in node.items():
            if k == "$ref" and isinstance(v, str) and v.startswith("#/components/"):
                acc.add(tuple(v[len("#/components/"):].split("/", 1)))
            else:
                refs(v, acc)
    elif isinstance(node, list):
        for x in node:
            refs(x, acc)
    return acc


used = set()
frontier = refs(main["paths"], set()) | refs(main.get("security", []), set())
while frontier:
    used |= frontier
    nxt = set()
    for sec, name in frontier:
        refs(main["components"].get(sec, {}).get(name, {}), nxt)
    frontier = nxt - used
for sec in list(main["components"]):
    if sec == "securitySchemes":
        continue
    main["components"][sec] = {k: v for k, v in main["components"][sec].items() if (sec, k) in used}

yaml.safe_dump(main, open(out, "w"), sort_keys=False, allow_unicode=True, width=120)
print(json.dumps({p: list(o) for p, o in main["paths"].items()}))
