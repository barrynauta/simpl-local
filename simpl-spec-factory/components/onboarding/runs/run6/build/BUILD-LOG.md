# Build log

Run 6 code writer, 10 December 2026. Inputs: `input/` (specs, decisions, regressions, rules, reuse catalogue, build profile). No upstream source code was read.

## What was built

- **Backend** (`backend/`): Java 21, Spring Boot 4.1.3, PostgreSQL 16 with Flyway, 42 onboarding v1 operations, the tier1 v2 operations and applicationinfo v1.
- **UI** (`ui/`): Angular on EUI, built by a sub-agent from the UI stories and the same decisions (notes in `ui/UI-NOTES.md`).
- **Stack** (`docker-compose.yml`, `stack.sh`):
  - the IAA slice (Keycloak 26.4.7 and tier-1-gateway 3.0.5, unchanged);
  - WireMock stubs, Apprise and Mailpit;
  - three backend variants: normal, eIDAS off, store down;
  - two UIs.
- **Tests:**
  - backend: 42 tests (unit, integration with Testcontainers, jobs, store down, metrics, trace);
  - UI: 150 unit tests and 22 e2e tests per UI;
  - `smoke.sh` through the gateway.

## Choices made without a human (assumptions)

| Topic | Choice |
|---|---|
| eIDAS userinfo shape | `{sub, smssp_response: {attributes: [...]}}`. The parser also accepts `smssp_response` as a JSON string or a map, and takes the first value of multi-valued attributes (D24). An answer that is not a JSON object is a 503 |
| Stub conventions | Security Attributes Provider: codes matching `INVALID`, `UNKNOWN`, `NOT_EXIST`, `NONEXIST`, `BOGUS` or `FAKE` are unknown (search returns empty, assign answers 400). Validators: `/validator` (204), `/validator-reject` (400 with errors), `/validator-fault` (500), `/validator-ok200` (empty 200), `/validator-slow`, each answering 401 without a token. The CSR scenario moves to "uploaded" after a CSR PUT. The credentialId is fixed |
| Timing knobs (E6) | One HOUR of a timeframe lasts 1 s. Expiry runs every 2 s, stuck evaluation every 5 s (timeout 30 s), retention every minute (P30D), account deletion every 5 s, lock at most 30 s |
| Rule DELETE | Never 409 for a rule in use (D52 and SIMPL-24263 over D5) |
| Rule defaults | `required` false, `active` true when absent |
| Gateway CORS | `CORS_ALLOWED_ORIGINS` of the gateway set to 4633 and 4634 (environment only; image, profile and routes unchanged) |
| Notary mail recipients | `roles/NOTARY/users`; on 403 the users are listed and their composite realm roles checked, because `test-client` may not read role members |
| Validator targets | Allow list `DOCUMENT_VALIDATOR_ALLOWED_PREFIXES` (stack: `http://stubs:8080/`) |
| Actuator | On the API port 8080, published with the API on 127.0.0.1:8397 (E5: one port; fix round 1 reverted the separate management port) |

## Verification on the running stack (final)

- `stack.sh up`: "stack is up", exit 0. `stack.sh images` lists 8 images.
- `smoke.sh`: passed (`reports/smoke-final.log`). It covers:
  - request, upload and submit;
  - notary list and approval;
  - 403 for other1 and 401 without a token;
  - CSR upload and credential download through `/identityApplicantApi`;
  - one credential POST only;
  - the API not reachable on 8397.
- Mail: Mailpit received "Ready for Review" for the three NOTARY users and "APPROVED" for applicant1.
- Business log line (REG-002, traceparent `0af7651916cd43dd8448eb211c80319c` sent through the gateway):
  `{"timestamp":"2026-12-10T12:34:12.258Z","message":"onboarding_request_created","logger":"business","level":"INFO","traceId":"0af7651916cd43dd8448eb211c80319c","spanId":"580bdc46866b53ec","businessOperation":"onboarding_request_created","actorType":"USER","actorUsername":"newuser1","onboardingRequestId":"703eb635-...","organization":"Trace check 6142","participantType":"CONSUMER","toStatus":"IN_PROGRESS","application":"onboarding-be"}`
- eIDAS off (8394): creating a template with an EIDAS document answers 403 "eIDAS Login feature disabled".
- Store down (`stack.sh store-down-up`, 8399): requests, MIME types and templates answer a 503 problem with type `serviceUnavailable`.
- Health: `127.0.0.1:8397/actuator/health` is UP. `/actuator/metrics` answers 404 (D56). Actuator paths through the gateway answer 404.
- UI e2e: 22 of 22 on 4633 and 22 of 22 on 4634.

## Problems found and fixed during the run (fix iterations)

The full verify loop (`mvn verify`, then rebuild, smoke, fuzz and scan) ran 16 times. These defects were found and fixed:

1. Docker build: wrong jar name in the Dockerfile.
2. smoke.sh: the HTTP code was set in a subshell.
3. Notary mails not sent: Keycloak answered 403 on the role-member listing (fallback added).
4. Test fixture deleted the seeded PDF MIME type; the test now makes sure a template uses it first.
5. **Jobs skipped part of the backlog**: the keyset started at `UUID(MIN, MIN)`, which sorts in the middle in PostgreSQL. It now starts at the nil UUID. This was found by the test with more failing items than one page.
6. eIDAS userinfo that is not a JSON object was accepted as "no attributes"; it is now a 503.
7. Tests raced the scheduled jobs; the initial delay is now configurable.
8. Fuzzing: multipart without a boundary answered 500; it is now a 400 problem.
9. Fuzzing: actuator reachable through the gateway; it now has its own management port.
10. UI e2e: two CORS headers (gateway and backend); the backend behind the gateway now sends none.
11. Apprise 2.4.0 (chosen for Trivy) refused chunked bodies; outgoing requests are now buffered.
12. Smoke depended on data the fuzzer had changed; smoke now sets up its own template, MIME type and rules.
13. Brute-force protection set on both realms (threat S2).
14. SSRF through the validation URI: allow list added.
15. Spotless violations; the check is now part of `mvn verify`.
16. Readiness group and metrics exposure reverted to match D30 (amended) and D56.
17. OpenAPI files served as `application/octet-stream`; they are now served as `application/yaml` by a controller.
18. **REG-002 was not met**: `management.tracing.export.enabled: false` switched off trace propagation, so the incoming traceparent was ignored. Removed, with a test (TraceTest) and a live check through the gateway. An earlier note in this run said REG-002 held. That note was wrong: it had only checked that a traceId was present, not that it matched.
19. UI: selects had the EUI default accessible name "Select an option"; each now carries its label (sub-agent).

## Coverage and scans

- Backend JaCoCo line coverage: 92.0 percent (branch 74.1 percent). The build fails below 80 percent.
- Trivy HIGH and CRITICAL: 553 before, 212 after. Details in SECURITY-SCAN.md.
- Schemathesis: 0 server errors in 13882 cases. 25 TRACE cases answer 400 at the gateway (DEVIATIONS.md).

## Fix round 1 (10 Dec 2026)

The suite reported 25 failed scenarios. Backend changes:
- One port again: 8397 serves the API and actuator (build profile E5). A wrong method on 8397 now gets the Spring 405 (D62).
- Jackson refuses numbers and booleans where a string is expected, so a wrong data type answers 400 (D5, SIMPL-7928/AC4).
- PUT /v1/mimeTypes/{id} needs `value` (CORRECTIONS.md: PUT replaces).
- No duplicate check on presence or content rules any more (no input asks for it; SIMPL-7924/AC4 creates a second rule).
- Comments newest first (SIMPL-5152/AC6, REG-003).
- Business log: operation `onboarding_request_status_change` as the story names it; created carries the applicant account id; deleted carries the creation date and the participant id (SIMPL-32181, SIMPL-31516, D29).
- The Identity Provider create body carries the participant type (E6).

UI changes were made by the UI agent (accessible names, creation body, child rule edit icon, template summary).
Backend tests: 42 passing, line coverage 92.2 percent.
