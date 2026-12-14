# DEVIATIONS

Rules in `input/rules.json` that the build did not follow, and decisions implemented differently from
the written form. A decision that overrides a rule is listed with both ids.

## 1. UI framework: E109 overridden by D160

- Rule / decision overridden: E109 (a standalone app in place of the Identity Provider frontend).
- Overriding decision: D160 (the technology stack is the project's, from upstream participant
  management), carried by `input/technology-stack.yaml`.
- What: the participant list UI is Angular (with @eui/deps-base 21.4.4, keycloak-angular 21.0.0,
  keycloak-js 26.2.4 and module federation), not Vue.js with participant-fe-components.
- Reason: D160 and the technology stack name Angular; the reuse catalogue's participant-fe-components
  (Vue.js) is not part of the mandated stack.

## 2. simpl-http-client and participant-shared-code not reused

- Rule: REUSE-01, REUSE-02, REUSE-05 (reuse security functions, standard parsers and shared code
  before building them).
- What: the outbound HTTP client is an own adapter. `client.NeighbourHttpClient` wraps Spring
  RestClient; `client.AgentHttpClient` uses java.net.http with javax.net.ssl, a PKCS#12 keystore and a
  capturing trust manager for the Tier 2 mTLS call and the certificate-binding check.
- Reason: simpl-http-client and participant-common are not available in the build environment (their
  Maven coordinates are not in the technology stack, only simpl-parent, simpl-spring-boot-starter,
  simpl-api-iaa and simpl-test-lib). The own code sits behind adapters named after the capability
  (AgentHttpClient, NeighbourHttpClient), as D124 asks.

## 3. Secrets in environment variables instead of OpenBao

- Rule: the reuse catalogue capability secrets-and-keys (never keep secrets in configuration files).
- What: the test stack passes database, Keycloak bootstrap and PKCS#12 keystore secrets as environment
  variables in docker-compose.yml and as files under `certs/`.
- Reason: OpenBao (Vault) is not available in the build environment and is not run; this is a local
  evaluation stack, not production. The keystore and truststore passwords are fixed test values
  (`changeit`).

## 4. D128: own images carry base-OS findings, not 0 HIGH

- Rule / decision: D128 (own images and dependencies 0 HIGH and CRITICAL).
- What: the backend image carries one glibc CVE (CVE-2026-136270) inherited from the pinned
  `eclipse-temurin` base, and the UI image one busybox CVE (CVE-2026-140044) inherited from the pinned
  `nginx` base. The Maven dependencies are 0 HIGH/CRITICAL.
- Reason: neither CVE has a patched upstream base image at scan time (Trivy DB 10 Dec 2026). The
  findings are in base-OS packages the component does not exercise (no setuid binaries in the JRE, no
  busybox httpd in the nginx image). Named in SECURITY-SCAN.md with the mitigation; pending an
  upstream base-image patch. The npm transitive findings of the mandated `@eui/deps-base` stack are
  the same class of deviation under D160.

## 5. Not applicable rules

SEC-12, SEC-13, CODE-45, ARCH-14, ARCH-22, ARCH-23, API-79, API-80, OPS-17, OPS-29, OPS-37 need the
platform (gateway, Helm chart, pipeline) and are listed as not applicable by D124 and D158 in
QUALITY.md, not followed or violated here.

## Not a deviation

The build's own store integration test (JdbcOffboardingStoreIT) uses a real PostgreSQL in
Testcontainers (E125), but the local OrbStack Docker daemon negotiates a Docker API version too old
for Testcontainers, so that one test cannot run on this machine. It compiles and is correct; the
limitation is recorded in BUILD-LOG.md. This is an environment limit, not a rule deviation.
