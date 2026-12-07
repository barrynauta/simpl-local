# Offboarding (offboarding-be and UI)

The Offboarding component of the governance authority: it checks that a participant has no active contracts and no active resource descriptions, then suspends and revokes its credentials, disables its Tier 1 accounts, sets it OFFBOARDED and publishes an e-mail notice. A forced off-boarding needs two operators.

- Start: `bash stack.sh up` (from `work/`). API http://localhost:8486/v1, UI http://localhost:4733, OpenAPI http://localhost:8486/v1/openapi.yaml.
- Test users: operator1 (password operator1-pw) and the others of E101.
- Build and tests: `cd backend && mvn verify` (unit and integration tests, JaCoCo report in target/site/jacoco). UI: `cd ui && npm test`.

Documents: [architecture](architecture.md), [API notes](api-notes.md), [glossary](glossary.md), [data model](data-model.md), [threat model](threat-model.md), [operations](operations.md), [AsyncAPI](asyncapi.yaml), [OpenAPI](openapi.yaml).
