# Installation

## Needs
- PostgreSQL 16 with three roles: an owner role for the schema migration (`offboarding_owner`), the application role `offboarding` (insert only on attempt entries) and `offboarding_retention` (may only run the purge). Create the database owned by the owner role; Liquibase creates the schema at start.
- Keycloak realm `simpl` with the client `offboarding-be` (confidential, service account, token exchange) and the role IATTR_M.
- Kafka with the topic `notifications`.
- The client certificate, key and CA of the Governance Authority for mTLS to participant agents, given as the Spring SSL bundle `agents`.

## Required environment
`OFFBOARDING_DB_URL`, `OFFBOARDING_DB_PASSWORD`, `OFFBOARDING_DB_OWNER_PASSWORD`, `OFFBOARDING_DB_RETENTION_PASSWORD`, `OFFBOARDING_ISSUER`, `OFFBOARDING_JWK_SET_URI`, `OFFBOARDING_TOKEN_URI`, `OFFBOARDING_CLIENT_SECRET`, `OFFBOARDING_IDP_URL`, `OFFBOARDING_CATALOGUE_URL`, `OFFBOARDING_ONBOARDING_URL`, `OFFBOARDING_USERSROLES_URL`, `OFFBOARDING_AGENT_SUFFIXES`, `OFFBOARDING_DATA_SPACE_NAME`, `OFFBOARDING_AUTHORITY_NAME`, `OFFBOARDING_AUTHORITY_CONTACT`, `SPRING_SSL_BUNDLE_PEM_AGENTS_KEYSTORE_CERTIFICATE`, `SPRING_SSL_BUNDLE_PEM_AGENTS_KEYSTORE_PRIVATEKEY`, `SPRING_SSL_BUNDLE_PEM_AGENTS_TRUSTSTORE_CERTIFICATE`.

Optional, with their defaults: `OFFBOARDING_DB_USER` (offboarding), `OFFBOARDING_DB_OWNER` (offboarding_owner), `OFFBOARDING_DB_RETENTION_USER` (offboarding_retention), `OFFBOARDING_KAFKA_BOOTSTRAP` (kafka:9092), `OFFBOARDING_NOTIFICATION_TOPIC` (notifications), `OFFBOARDING_CLIENT_ID` (offboarding-be), `OFFBOARDING_EXCHANGE_AUDIENCE` (identity-provider), `OFFBOARDING_REQUIRED_AUDIENCE` (offboarding-be), `OFFBOARDING_REQUIRED_ROLE` (IATTR_M), `OFFBOARDING_MANAGEMENT_PORT` (8081), `OFFBOARDING_CALL_TIMEOUT` (PT10S), `OFFBOARDING_RETRY_WAITS` (PT1S,PT2S), `OFFBOARDING_CHECKS_DEADLINE` (PT30S), `OFFBOARDING_CALL_DEADLINE` (PT60S), `OFFBOARDING_LOCK_TTL` (PT120S), `OFFBOARDING_BREAKER_FAILURES` (5), `OFFBOARDING_BREAKER_OPEN` (PT60S), `OFFBOARDING_FORCED_REQUEST_EXPIRY` (unset), `OFFBOARDING_TIME_ZONE` (Europe/Brussels), `OFFBOARDING_AUDIT_RETENTION` (P5Y), `OFFBOARDING_JOB_INTERVAL` (PT60S), `OFFBOARDING_RELAY_INTERVAL` (PT5S), `OFFBOARDING_RETENTION_INTERVAL` (PT1H), `OFFBOARDING_JOB_LOCK_AT_MOST_FOR` (PT30S), `OFFBOARDING_OWN_RANGES`, `OFFBOARDING_BLOCKED_RANGES` (private and local ranges), `OFFBOARDING_TEST_CLOCK` (false; never true outside tests).

## Check
`GET :8081/health/readiness` answers 200 when the database is reachable.
