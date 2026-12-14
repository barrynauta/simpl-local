# Changelog

All notable changes to the Offboarding service (offboarding-be) and its participant list UI.

The format follows Keep a Changelog, and this project adheres to Semantic Versioning.

## 1.0.0 - 2026-12-11

Initial build of the Offboarding service from the frozen input set of 6 Dec 2026 (simpl-local
9c56a293).

### Added

- Off-board a participant (POST /v1/participants/{participantId}/offboardings) with the checks
  (active contracts, active resource descriptions), credential revocation, Tier 1 account disabling,
  participant status change and e-mail notice outbox.
- Read an off-boarding attempt (GET .../offboardings/{offboardingId}).
- Forced off-boarding requests with four eyes (create, list, cancel, confirm).
- Append-only PostgreSQL store, transactional outbox to Kafka, expiry/recovery/outbox-relay jobs
  under ShedLock.
- RFC 9457 problem details, W3C trace context, structured JSON logs and Prometheus metrics.
- Participant list UI (Angular) with the list, detail, off-boarding and forced-request flows.
- Test stack: Keycloak, Kafka, PostgreSQL, WireMock stubs for the neighbours and per-agent mTLS
  stubs, smoke test and store-down variant.
