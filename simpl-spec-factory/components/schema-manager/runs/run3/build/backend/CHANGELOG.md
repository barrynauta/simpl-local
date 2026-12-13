# Changelog

All notable changes of the Schema Manager backend. The format follows Keep a Changelog; versions follow
Semantic Versioning.

## [1.0.0] - 2026-12-13

### Added

- Schema operations of the decided contract (openapi/schema_openapi.yaml): list, create, revoke, latest content,
  versions list, new version, version content (D2, D16).
- Webhook subscriptions (POST, GET, DELETE /webhooks) and synchronous schema event delivery with retries (D24).
- Provider e-mails through Apprise for RESOURCE schemas (D25).
- Turtle, semantic (simpl-semantic-validation-sdk) and default property validation (D19 to D23).
- Apache Jena Fuseki store with atomic conditional updates (D54); 503 when the store is unavailable.
- Token validation with Spring Security resource server, roles from realm_access.roles (D26 to D28).
- Health probes, Prometheus metrics, structured JSON logs, CycloneDX SBOM.
