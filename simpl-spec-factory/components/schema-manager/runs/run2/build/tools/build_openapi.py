"""Builds the decided OpenAPI of the Schema Manager from the input contract.

Applies the decisions that change the contract: scope (D2), GET /schemas/{schemaName} (D16),
PATCH 409 (D10), 401 on every operation (D27), nullable next (D31), 404 types (D47).
Inlines the common components so one file is served at GET /v1/openapi.yaml.
"""
import copy
import sys
from pathlib import Path

import yaml

build = Path(sys.argv[1])
src = build / "input" / "specs" / "api"
spec = yaml.safe_load((src / "schema_openapi.yaml").read_text())
common = yaml.safe_load((src / "common" / "common-components.yaml").read_text())

OUT_OF_SCOPE = ("/vocabularies", "/metadataQualityProfiles", "/schemas/{schemaName}/qualityProfiles")
spec["paths"] = {p: v for p, v in spec["paths"].items() if not p.startswith(OUT_OF_SCOPE)}


def copy_common_locals(node):
    """A component copied from the common file may point at other common components: copy those too."""
    if isinstance(node, dict):
        ref = node.get("$ref")
        if isinstance(ref, str) and ref.startswith("#/components/"):
            kind, name = ref[len("#/components/"):].split("/")
            target = spec["components"].setdefault(kind, {})
            if name not in target and name in common["components"].get(kind, {}):
                target[name] = copy.deepcopy(common["components"][kind][name])
                copy_common_locals(target[name])
                inline_external(target[name])
        for value in list(node.values()):
            copy_common_locals(value)
    elif isinstance(node, list):
        for value in node:
            copy_common_locals(value)


def inline_external(node):
    """Copy every ./common/common-components.yaml#/components/<kind>/<name> into this document."""
    if isinstance(node, dict):
        ref = node.get("$ref")
        if isinstance(ref, str) and ref.startswith("./common/common-components.yaml#/components/"):
            kind, name = ref.split("#/components/")[1].split("/")
            target = spec["components"].setdefault(kind, {})
            if name not in target or "$ref" in target[name]:
                target[name] = copy.deepcopy(common["components"][kind][name])
                inline_external(target[name])
                copy_common_locals(target[name])
            node["$ref"] = f"#/components/{kind}/{name}"
        for value in list(node.values()):
            inline_external(value)
    elif isinstance(node, list):
        for value in node:
            inline_external(value)


inline_external(spec)

# A local component that only points at the inlined copy of itself is replaced by the copy.
for kind, items in spec["components"].items():
    for name, value in list(items.items()):
        if isinstance(value, dict) and value.get("$ref") == f"#/components/{kind}/{name}":
            items[name] = copy.deepcopy(common["components"][kind][name])
            inline_external(items[name])
            copy_common_locals(items[name])

schemas = spec["components"]["schemas"]
schemas["GetAllSchemasResponsePayload"]["properties"]["next"]["nullable"] = True
versions = schemas.get("GetSchemaVersionsResponsePayload", {})
if "properties" in versions and "next" in versions["properties"]:
    versions["properties"]["next"]["nullable"] = True

responses = spec["components"]["responses"]
responses["IanaNotFoundResponse"] = {
    "description": "Not Found",
    "content": {
        "application/problem+json": {
            "schema": {"$ref": "#/components/schemas/Problem"},
            "example": {
                "type": "urn:problem-type:iana:notFound",
                "href": "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404",
                "title": "Not Found",
                "status": 404,
                "detail": "Schema with name 'DataOffering' was not found",
                "instance": "urn:uuid:123e4567-e89b-12d3-a456-426614174000",
            },
        }
    },
}

item = spec["paths"]["/schemas/{schemaName}"]
patch = item["patch"]
params = [p for p in patch.get("parameters", [])]
item["get"] = {
    "tags": ["Schema management"],
    "summary": "Get the content of the latest version of a schema (D16).",
    "description": "Returns the Turtle of the latest version, whatever the schema status. "
    "The Location and Content-Location headers point at the version.",
    "parameters": copy.deepcopy(params),
    "responses": {
        "200": {
            "description": "OK",
            "headers": {
                "Location": {"description": "URL of the returned version.", "schema": {"type": "string", "format": "uri"}},
                "Content-Location": {"description": "URL of the returned version.", "schema": {"type": "string", "format": "uri"}},
            },
            "content": {"text/turtle": {"schema": {"type": "string"}}},
        },
        "400": {"$ref": "#/components/responses/SchemaValidationBadRequestResponse"},
        "403": {"$ref": "#/components/responses/ForbiddenResponse"},
        "404": {"$ref": "#/components/responses/IanaNotFoundResponse"},
        "406": {"$ref": "#/components/responses/NotAcceptableResponse"},
        "500": {"$ref": "#/components/responses/InternalServerErrorResponse"},
    },
}
patch["responses"].setdefault("409", {
    "description": "Conflict",
    "content": {
        "application/problem+json": {
            "schema": {"$ref": "#/components/schemas/Problem"},
            "example": {
                "type": "urn:problem-type:simpl:conflict",
                "href": "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/409",
                "title": "Conflict",
                "status": 409,
                "detail": "Schema is already in status REVOKED",
                "instance": "urn:uuid:123e4567-e89b-12d3-a456-426614174000",
            },
        }
    },
})

version_get = spec["paths"]["/schemas/{schemaName}/{version}"]["get"]
version_get["responses"]["404"] = {"$ref": "#/components/responses/IanaNotFoundResponse"}

for path, ops in spec["paths"].items():
    for method, op in ops.items():
        if method in ("get", "post", "patch", "delete", "put"):
            op["responses"].setdefault("401", {"$ref": "#/components/responses/UnauthorizedErrorResponse"})
            op["responses"] = dict(sorted(op["responses"].items()))

spec["servers"] = [{"url": "/v1", "description": "This Schema Manager"}]
spec["info"]["version"] = "1.36.3-decided"
spec["info"]["description"] = (
    spec["info"]["description"]
    + "\n\nThis is the decided contract of this build: the input contract limited to the decided scope (D2) "
    "and changed by the decisions D10, D16, D27, D31 and D47."
)


def refs(node, found):
    if isinstance(node, dict):
        ref = node.get("$ref")
        if isinstance(ref, str) and ref.startswith("#/components/"):
            found.add(tuple(ref[len("#/components/"):].split("/")))
        for v in node.values():
            refs(v, found)
    elif isinstance(node, list):
        for v in node:
            refs(v, found)


# Drop components nothing refers to (vocabulary and quality profile payloads), keep security schemes.
while True:
    used = set()
    refs(spec["paths"], used)
    for kind, items in spec["components"].items():
        for name, value in items.items():
            if (kind, name) in used:
                refs(value, used)
    removed = False
    for kind in ("schemas", "responses", "parameters", "examples", "requestBodies"):
        for name in list(spec["components"].get(kind, {})):
            if (kind, name) not in used:
                del spec["components"][kind][name]
                removed = True
    if not removed:
        break

text = yaml.safe_dump(spec, sort_keys=False, allow_unicode=True, width=120)
if "—" in text or "–" in text:
    text = text.replace("—", "-").replace("–", "-")
for target in sys.argv[2:]:
    Path(target).write_text(text)
print("paths:", list(spec["paths"]))
print("schemas:", list(spec["components"]["schemas"]))
