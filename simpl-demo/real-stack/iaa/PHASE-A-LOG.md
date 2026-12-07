# Phase A log: real Onboarding backends, curl only (7 Dec 2026)

Result: the curl onboarding works end to end from a clean start. `smoke.sh` ends with ALL CHECKS PASSED (31 checks), also after
`down -v`, `up -d`, `smoke.sh` (63 seconds). Nothing in a Simpl image was changed. No UI. Nothing committed or pushed.

Time spent: about 40 minutes of wall clock, from first reading to the clean-start rerun and this log (budget was 8 hours).

## Problems met, in order

1. Pins and registry. Checked tags with `git show v1.9.25:charts/values.yaml` and pulled the five Simpl images (onboarding-be 3.0.4,
   identity-provider-be 3.0.5, security-attributes-provider-be 3.0.5, users-roles-be 3.0.4, tier-1-gateway 3.0.5). All pulled anonymously.
   Keycloak 26.4.7 was already local (quay.io), so feasibility risk R6 (26.4 versus 26.8) did not apply. The gateway image is pulled but not used in phase A.
2. Where the env names live. The backends ship `application.yml` with unresolved `[PLACEHOLDER]` values. The chart supplies them through
   `charts/templates/configmap.yaml` (env) and `spring-configmap.yaml` (a mounted `/config/application.yml`, from `appConfig` in the chart values and
   in `authority-iaa-chart` `charts/templates/application.yaml`). I copied that structure: env for what the configmap sets, mounted files for appConfig.
   Each file and compose line cites its source.
3. Mistake on my side: while reading onboarding-be at tag v3.0.4 I ran `git checkout v3.0.4` in the local clone. I switched back at once
   (`git checkout -`, branch main, clean tree, same as before). All later reads used `git show <tag>:<file>`.
4. Compose: YAML anchors cannot be joined to a path suffix (`*reg/...` fails). Used `${REG:-code.europa.eu:4567/simpl/simpl-open}` substitution.
5. Keycloak healthcheck: a raw HTTP/1.0 request without a Host header makes Keycloak 26.4 throw a NullPointerException in the well-known endpoint. Added HTTP/1.1 with `Host: localhost`.
   Both realms imported cleanly even though the authority realm still contains the custom flows that name the plugin provider (the plugin jar is not loaded).
6. All four backends booted on the first try: no EJBCA, no OpenBao, no Authentication Provider, Redpanda in PLAINTEXT for users-roles,
   dummy keystore and truststore for the Identity Provider (made with keytool from the IdP image). This answers the feasibility stop condition for phase A.
   Boot time about 50 seconds each under emulation.
7. Token claims: with the patched authority realm the `frontend-cli` token carries realm roles in `client-roles`, which is the claim the backends read.
8. Applicant login failed with invalid credentials. Two causes: credentials given in the Keycloak user create call were dropped (password policy path),
   so the password is now set with a second `reset-password` call; and the onboarding realm has `registrationEmailAsUsername`, so the user name is the e-mail.
9. The create-template call ignores `identityAttributes` in the body. They are set with `PUT /v1/onboardingProcedureTemplates/{id}/identityAttributes`.
10. The SAP seeds its nine built-in identity attributes itself (`database-seeding` in its chart values), so no attribute import was needed.
11. Without validation rules on the template, submit goes straight from IN_PROGRESS to IN_REVIEW. No document evaluation step ran, so the mock name `ValidDoc.pdf` is harmless but not exercised.
12. Smoke script: nested command substitution with escaped JSON quotes split the upload body into words, so the upload failed. Fixed with a temporary variable.
13. Applicant approve returns 400 in IN_PROGRESS and 403 in IN_REVIEW. The check expects 403 (the state in which approval matters).
14. Forged token test (not planned): a token with a valid signature but edited `client-roles` was accepted by `approve`, so the backends do not verify signatures.
    Recorded as deviation 2 and as a finding in README.md.

## Deviations from the real deployment

Full table with reasons in README.md ("Deviations from the real deployment", 13 rows). Short list: patched authority realm (built-in login flows, no plugin),
no gateway, no Authentication Provider, OpenBao or EJBCA (dummy keystore), applicant and notary passwords set by seed script, Keycloak in start-dev with localhost hostname,
Kafka PLAINTEXT, mail and tracing off, 256 MB heaps.

## Memory

`docker stats --no-stream`, steady state right after the smoke test, 8 containers: users-roles-be 583 MiB, onboarding-be 587 MiB, security-attributes-provider-be 569 MiB,
identity-provider-be 581 MiB, keycloak 571 MiB, postgres 111 MiB, kafka (Redpanda) 77 MiB, redis 5 MiB. Total about 3.0 GiB. Docker counts page cache, and the Java services sit near
their 640 MiB cap, so the true need is lower. The feasibility estimate for option A was 3.8 GiB including gateway and three UIs.

## What phase B needs

- Tier 1 gateway 3.0.5 (image pulled). Routes and RBAC come from the chart's app-values/tier1-gateway/values.yaml and charts/templates/application.yaml:263-455, with the jwt-configuration for both realms.
  Open point: the gateway builds issuer and jwk URLs from its own host name, while tokens are issued with `http://localhost:51180/auth`, which a container cannot reach (feasibility R2, the router trick of the real stack).
- The three front ends (onboarding-fe 3.0.5, identity-provider-fe 3.0.8, security-attribute-provider-fe 3.0.2) with env.js values (API_URL, KEYCLOAK_URL, KEYCLOAK_REALM, KEYCLOAK_CLIENT_ID) if the UIs are wanted again.
  The Onboarding UI is not needed for now, the notary UI is the Identity Provider UI.
- Browser login for applicant and notary; the applicant registration page needs the realm `Custom registration` flow, which is unchanged in the onboarding realm.
- Decide whether to keep the patched notary login or add a stand-in for the Authentication Provider so the unpatched realm works.
- Gateway also gives the signature check the backends lack.
