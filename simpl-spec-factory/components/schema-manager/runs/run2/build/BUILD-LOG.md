# Build log: Schema Manager, run 2 (step 50)

## 1. Course of the build

The build ran in two sessions.

1. **First session (9 to 10 Dec 2026, interrupted at about 00:37).** Built the backend (Java 21,
   Spring Boot 3.5.14, Jena 6.3.0, Fuseki), the UI (Vue 3, PrimeVue, Tailwind, nginx), the compose
   stack with Keycloak, Mailpit, Apprise and stubs, the decided OpenAPI (`tools/build_openapi.py`),
   the tests, SBOMs, a first Trivy pass with fixes, README, QUALITY, REUSE and a decision-level
   TRACEABILITY. It stopped before DEVIATIONS.md, BUILD-LOG.md and SECURITY-SCAN.md were written.
2. **Second session (10 Dec 2026, from 06:20).** Checked everything that was there, kept it, fixed
   what failed, and wrote the missing reports. Every number in the reports was measured again in
   this session.

## 2. Checks of the second session

| Check | Result |
|---|---|
| `./mvnw verify` (backend) | Green: 113 tests, 0 failures (112 at the start of the session; one read-error test added from the traceability review). JaCoCo line 97.5% (1661 of 1703), branch 87.7%; gate 80%. Spotless check passes. |
| `npx vitest run --coverage` (UI) | Green: 77 tests in 7 files, line coverage 98.6% (485 of 492). Prettier check clean. |
| Clean start | `docker compose down -v` (volume removed), then `bash stack.sh up`: all 7 containers healthy in 49 s, UI e2e checks pass. |
| `smoke.sh` | Passes (after the fix in 3.1): revoke the published Data schema (D53), create, new version, list, latest content, revoke, 403 for ga-viewer, 401 without token. |
| E-mail path | 9 e-mails reached Mailpit during one smoke run (Apprise relay, patched images). |
| Store down | `stack.sh store-down-up`: backend on 8299 healthy (liveness), `GET /v1/schemas` gives 500 problem `internalServerError`; `store-down-down` removes it. |
| Backup and restore | `stack.sh backup`, one schema added (3 to 4), `stack.sh restore`: 3 schemas again, the added one 404, restored content 200. |
| Schemathesis 4.35.3 (step 70 settings) | 1118 cases, no 5xx. Remaining 8 findings are decided behaviour (SECURITY-SCAN.md). |
| Trivy 0.76.2 | Results and open findings in SECURITY-SCAN.md. |

## 3. Problems and how they were solved

1. **Smoke failed on revoke with 409.** The Data scope already had a PUBLISHED schema from the
   first session's load test, so the smoke's new schema was stored as REVOKED (D7, correct) and the
   revoke answered 409 (D10, correct). Fix in `smoke.sh`, not in the service: revoke the published
   Data schema first, as D53 describes for a replacement. A first version of the fix read the list
   field `items`; the contract field is `metadata`. Fixed.
2. **`stack.sh images` printed the image and its id on one line.** The orchestrator expects one
   image per line. Now it prints the image references only.
3. **OPTIONS answered 200.** Schemathesis showed that OPTIONS, which the contract does not declare,
   got 200 with an `Allow` header. The fuzz rule says an undeclared method gets 405. The security
   firewall now passes only GET, HEAD, POST, PUT, PATCH and DELETE; OPTIONS and TRACE reach the
   rejected-request handler, which answers 405 with the declared methods (`Allow: GET, PATCH`).
   The UI calls the API through its own nginx origin, so no CORS preflight is lost. Test added to
   `ReadApiTest.undeclaredMethodsAre405AndUnknownPaths404`.
4. **Mailpit and Apprise images had fixable HIGH findings.** No newer upstream images existed (same
   digests). Both are now built from small wrappers (`infra/mailpit`, `infra/apprise`) that apply
   the OS package fixes. Mailpit went from 7 HIGH to 0. For Apprise, setuptools 80.9.0 brought in
   vendored `jaraco.context` and `wheel` with their own HIGH findings; 84.2.1 (latest) has none.
   One stale setuptools 70.3.0 record in a lower layer stays (SECURITY-SCAN.md).
5. **Spring Framework CRITICALs.** Fixed only in 7.0.9, which needs Spring Boot 4; the technology
   stack fixes 3.5.14. Checked Maven Central: no 6.2.20. Both flaws need view rendering (XsltView,
   SSE with fragments), which the backend does not have. Left open with the reason.
6. **From the first session** (kept from its notes): the two Simpl libraries are not on Maven
   Central, so they are vendored in `schema-manager-be/local-repo/` and read through a file
   repository; Jena 6.3.0 needs newer commons-lang3 and commons-codec than Spring Boot manages.

## 4. Spec gaps beyond the decisions

1. **Test isolation by resource type is impossible under D6.** The build profile says every
   scenario creates "its own resource type" so the one-published rule (D7) does not cross scenarios.
   D6 closes the set to Data, Application and Infrastructure and answers 400 for any other value on
   POST /schemas. So scenarios share three scopes and can see each other's PUBLISHED schema. The
   build follows D6. The smoke had to revoke the existing published schema first (3.1); a test that
   expects its first schema of a type to be PUBLISHED will fail when another scenario left one.
2. **D38 ports versus the build profile.** D38 puts the UI at 4200 and the backend at 8080; the
   profile gives host ports 4533 and 8296. The profile was followed.
3. **D41 versus the build profile.** D41 has the harness stub Apprise; the profile runs Mailpit as
   the mail stub. The build runs the real Apprise in front of Mailpit, so both the Apprise
   interface and the Mailpit API exist.
4. **No decided texts** for the success messages after create and after a new version, for a
   network failure, a time-out and an expired session in the UI. Chosen texts are in
   `schema-manager-fe/src/i18n/en.ts` ('Schema "{name}" created successfully.' and
   'Version "{version}" of schema "{name}" created successfully.').
5. **D32 and SIMPL-32790 on a 403 list load.** The story offers 'You do not have permission to view
   this page.'; D32 decides one text for every failed list load. D32 was followed.
6. **D32 and SIMPL-32800 after create.** The story goes to the detail page; D32 goes back to the
   list with a success message. D32 was followed.
7. **No problem type for 405** in the contract. The build uses `urn:problem-type:simpl:methodNotAllowed`.
8. **The input OpenAPI lacks GET /schemas/{schemaName}** (D16 adds it), so a fuzzer reading the input
   contract flags `GET` in the `Allow` header of that path. The served, decided OpenAPI
   (`/v1/openapi.yaml`) declares it.
9. **SDK version.** D23's owner question names simpl-semantic-validation-sdk 1.0.2-SNAPSHOT.61; the
   version available to the build is 1.0.1-SNAPSHOT.45. The technology stack names no version.

## 5. What does not work or is not done

- `@simpl/vue-components` is not used (registry not reachable); PrimeVue and Tailwind instead.
- No static analysis server run (SonarQube); `sonar-project.properties` is prepared.
- No accessibility audit tool was run on the UI.
- The backend runs as one replica (write lock, DEVIATIONS.md ARCH-07).
- No rate limiting in the component (gateway job, D26).
- UI end-to-end checks in `stack.sh up` cover 401, 403, 404 and 400 against the live stack; the
  409, 5xx, dependency-down (network error, 502 from the proxy) and time-out paths are covered by
  the UI unit tests (`tests/messages.spec.ts`, `tests/client.spec.ts`), not end to end.

## 6. Fix iterations in the second session

Five: smoke script (two runs), `stack.sh images`, OPTIONS 405 (one code change, one verify run),
patched third-party images (two builds for Apprise).

## 7. Acceptance criteria without an own test

TRACEABILITY.md maps all 55 stories and 212 acceptance criteria. Not implemented by decision:
SIMPL-13357/AC3 (D3), SIMPL-20529/AC1 and AC8, SIMPL-20530/AC2 to AC4, SIMPL-31098/AC2 (D9).
Out of scope: SIMPL-13365 download error, SIMPL-14701, SIMPL-28815, SIMPL-32436, SIMPL-32497,
SIMPL-32797 (D2, D18). Implemented but still without an own test at the end:

- UI revoke errors 400, 404, 406 and 500 (SIMPL-13361/AC3 to AC6): the same error banner path is
  tested with 403 and 409 only.
- No e-mail after a failed new version or revoke (SIMPL-14712/AC2, SIMPL-14791/AC2, SIMPL-33694/AC4
  in part): the notifier runs only after the store step, but no test reads the mails then.
- GET versions without a role (SIMPL-17066/AC12), a missing UUID or Version on a new version
  (SIMPL-26105/AC4), SIMPL-32802/AC5, SIMPL-32807/AC6, the Default Properties text in the UI banner
  (SIMPL-24173/AC1), and a 403 list load in the UI.
- Semantic errors (SIMPL-14797/AC1 and AC2, SIMPL-22407/AC3 and AC4) and the only-REVOKED create
  (SIMPL-20686/AC3, SIMPL-32801/AC3) are covered by unit tests, not over HTTP.
