# Deviations

Where the build does not follow a decision, a rule of `rules.json` or the build profile, and why.

## From decisions

| Decision | What it says | What the build does | Why |
|---|---|---|---|
| D72 | Service account `onboarding-be` gets view-users and query-users plus fine-grained admin permissions limited to the group `applicants` | The service account has the realm-management roles view-users, query-users, query-groups, manage-users and view-realm, without fine-grained permissions | Keycloak 26.8 needs the FGAP v2 admin permissions feature and a permission model per group; setting that up by realm import was not done in this run. view-realm is needed to list the members of the role NOTARY for the notary mails of D71 (`roles/{role}/users`). The client also carries the `kc-admin-api` scope, which Keycloak 26.8 requires on admin API tokens. Test realm only; production should use FGAP. |
| E1 | Service account roles manage-users and view-users | Same as D72 above, plus query-users, query-groups and view-realm | As above. |

## From rules.json

| Rule | Level | Gap | Why |
|---|---|---|---|
| OPS-06, OPS-33, OPS-35, OPS-37 | MUST | No CI pipeline or merge gate | The factory has no repository pipeline. The checks a pipeline would run exist and run locally: `mvn verify` fails on test failures and on Spotless format drift, `npm run build` fails on Prettier drift and type errors, Trivy scans are in `reports/`. |
| CODE-39 | MUST | Public methods do not document every thrown exception with `@throws` | Services throw one unchecked `ApiException` whose problem type is the documented contract answer; the mapping is documented once in `ProblemType` and `docs/api-notes.md`. |
| CODE-11 | MUST | Services depend on concrete classes (stores, integration clients), not interfaces | Each collaborator has one implementation; tests replace dependencies at the HTTP and database boundary (WireMock, Testcontainers), which needs no interfaces. |
| API-39 | MUST | No `Vary: Accept` | The service returns only JSON (or problem JSON for errors); it does not negotiate between representations. |
| OWT-A04, OWASP-03 | MUST | No TLS on the component port; data at rest not encrypted by the component | E5: TLS terminates outside the component. Encryption at rest is a property of the PostgreSQL volume in production. |
| OWT-A07 | MUST | No limit on repeated authentication failures inside the component | Login happens at Keycloak, which has brute-force protection (switched off in the test realm so tests can run fast); token failures are logged as access denied. |
| OWASP-10, OWT-A09 | MUST | Security events are logged; alerting is not configured | No monitoring stack is part of the build. The business log entries (`accessDenied`, admin changes) are structured for an alert rule. |
| ARCH-07 | MUST | One replica in the stack | The service is stateless and jobs take a database lock, so it can run with more replicas; the stack runs one per profile to fit the build limits. |
| NFR-06 | MUST | Availability target and backup only documented and scripted | Q4 targets are in `QUALITY.md`; `scripts/backup-restore.sh` does the dump and restore, and its restore test passed. No production schedule exists in the build. |
| UX-01 | MUST | The Simpl Figma design system is not applied | Not available to this build; the UI follows the strings and routes of the UI digest with Tailwind styling. |
| CODE-03, CODE-04 | MUST | No angular-eslint | Not applicable: the UI is Vue, not Angular. Prettier (CODE-05) is applied. |
| API-65 to API-74, BLG-async-* | MUST | No CloudEvents or Kafka | Not applicable: the component publishes no events (E4). |
| REUSE-02, REUSE-05 (http-client, participant-shared-code, ui-components) | SHOULD/MUST | Catalogue libraries not used | See `REUSE.md`: they are only published inside the programme repositories, which this build may not read. |

## From the build profile

| Item | Deviation | Why |
|---|---|---|
| Base images pinned by digest | The infrastructure images (PostgreSQL, Mailpit, WireMock, socat) are thin local images `FROM` the pinned digests with `apk upgrade` or `apt-get upgrade` on top, and without `gosu` in WireMock and PostgreSQL | To fix the HIGH and CRITICAL findings Trivy reported in the pinned bases. The base stays pinned; the upgrade layer takes the current fixed packages at build time. PostgreSQL runs as the postgres user from the start, so its entrypoint does not need gosu. |
| Keycloak image | Used as published (pinned digest) | It has no package manager to apply fixes; remaining findings are listed in `SECURITY-SCAN.md`. |
| Load test seed and `run.sh load` | Not part of this deliverable | They belong to the test writer's suite (D76). |
