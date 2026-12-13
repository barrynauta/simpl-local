# Changelog

## 2.0.0 (10 Dec 2026)

- Schema operations of the decided contract: list, create, revoke, latest content, versions list,
  new version, version content (D2, D16).
- Validation in four stages: file type, Turtle syntax, semantic validation with the Simpl SDK,
  default properties (RESOURCE) or SHACL shapes (SEARCH) (D19, D20, D22, D23).
- Webhook subscriptions and synchronous schema event delivery with retry (D24, D28, D29).
- Provider e-mails through Apprise (D25).
- Token validation and the role table in the component (D26, D27).
- Problem responses per the contract (RFC 9457), decided OpenAPI served at /v1/openapi.yaml.
