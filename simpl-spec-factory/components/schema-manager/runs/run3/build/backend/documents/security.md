# Security notes and threat model (SEC-01, OWASP-05)

Method: STRIDE over the data flows of `docs/architecture.md`. Each threat names the control in this build, or
why it is accepted.

## Assets

- Schemas and their versions (integrity matters most: other components build forms and searches from them).
- Webhook subscriptions (target URLs chosen by administrators).
- E-mail addresses of Providers (read at send time, never stored).
- Credentials: Fuseki password, Keycloak admin password (generated into `.env`, never in images or git).

## Trust boundaries

1. Browser or client to backend (`/v1`, bearer token).
2. Backend to Fuseki, Vocabulary Manager, Identity Provider, Authentication Provider, Apprise.
3. Backend to webhook targets (outside the platform, chosen by administrators).

## Threats and controls

| STRIDE | Threat | Control |
|---|---|---|
| Spoofing | Forged or foreign token | RS256 signature from the Keycloak JWK set, issuer and audience `schema-manager` checked (`JwtValidationIntegrationTest`). |
| Spoofing | Token stolen from the UI | Authorization code flow with PKCE S256, tokens in memory only, 15 minute lifetime. |
| Tampering | Changes by a viewer | Role checks per operation (D27): writes need `GA_SCHEMA_ADMIN`; 403 problem otherwise. |
| Tampering | Lost updates under concurrency | Conditional SPARQL updates with read-back tokens (D54, `ConcurrencyIntegrationTest`). |
| Tampering | SPARQL injection through names or content | All literals and IRIs are escaped by one helper (`store.Sparql`); names follow the decided pattern; content is parsed by Jena before storage. |
| Repudiation | Who changed what | Structured JSON logs with user, operation, schema and correlation id for every write. |
| Information disclosure | Stack traces or store details in answers | Problem details only, fixed texts; store errors become 503 without detail. |
| Information disclosure | Store reachable from outside | Fuseki has no host port; basic auth with a generated password. |
| Denial of service | Large uploads or pages | 5 MB file, 6 MB request, page size clamped to 1000, text fields up to 4000 characters. |
| Denial of service | Slow webhook targets block writes | Connect 2 s, read 30 s, 3 attempts; deliveries in parallel on virtual threads; targets dropped after 10 failures. |
| Elevation of privilege | Unknown HTTP methods or paths | 405 for undeclared methods, 404 for unknown paths, strict firewall (encoded semicolons rejected). |

## Accepted risks (decision-backed)

- Webhook targets are not restricted by an allow list (D29), so the backend can be asked to call internal
  addresses (SSRF). Mitigation in a deployment: egress rules in the network layer. Recorded in `DEVIATIONS.md`.
- Plain HTTP inside the stack (D38). TLS is expected at the ingress in a real deployment.
- No signature on webhook payloads (D26 to D29 define none).

## Supply chain

Base images pinned by digest, library versions pinned, Trivy scans of the file system and every image
(`SECURITY-SCAN.md`), CycloneDX SBOMs in `sbom/`.
