# Build log

## How the build was done

1. Read the inputs: specs, decisions, technology stack.
2. Wrote `INTERFACES.md`, the contract between backend, UI and test stack.
3. Built three parts in parallel: the test stack (infra worker), the UI (UI worker) and the backend.
4. Brought the stack up, ran smoke, the API checks, the forced flow and fuzzing; fixed what failed.
5. Wrote the backend tests, ran the Trivy scans and fixed findings, then wrote the docs.

## Fix iterations (15)

| # | Problem | Fix |
|---|---|---|
| 1 | Maven could not resolve simpl-parent 3.3.0 from the local repository. | `MAVEN_OPTS=-Daether.enhancedLocalRepository.trackingFilename=_none_`. |
| 2 | Compile error: a multi-catch of `InvalidMediaTypeException` and `IllegalArgumentException`. | Catch `IllegalArgumentException` only. |
| 3 | Ambiguous mapping for `/test/clock` (component scan). | Moved to package `offboardingmgmt`, outside the scan. |
| 4 | Ambiguous mapping again (bean registered twice). | Removed the extra `@Bean`. |
| 5 | Startup failed: the starter's `AuthServiceAutoConfiguration` needs a `StringCodec`. | Excluded that auto-configuration. |
| 6 | Smoke reported 3611 s to become healthy. | Fixed the time-zone and fraction parsing in `smoke.sh`. |
| 7 | Token exchange refused: Spring sent a JWT subject token type. | `subjectTokenResolver` returns an `OAuth2AccessToken`. |
| 8 | Attempt INTERRUPTED: the IdP stub answered 404 to `GET /credentials/{id}`. | Infra worker added it to the stateful stub. |
| 9 | Client tests: WireMock (Jetty 12.0) clashes with Boot 4 (Jetty 12.1). | Replaced it with a small JDK `HttpServer` stub. |
| 10 | TRACE got 401 with Tomcat's own `Allow`. | Tomcat `allowTrace=true`. |
| 11 | TRACE then got 400 from the Spring Security firewall. | Firewall allows any method; the route table answers 405. |
| 12 | Fuzzing: GET `/v1/openapi.yaml` with `Content-Type: */*` gave 500 (first fix, mapping the exception, missed it). | The gate hides `Content-Type` on operations without a body. |
| 13 | Scan: sqlite-libs and opentelemetry-api in the backend image. | Removed sqlite-libs; OpenTelemetry 1.67.0. |
| 14 | Scan: Maven core and the OpenAPI generator inside the backend jar. | Exclusions on `simpl-api-iaa`. |
| 15 | Scan: UI lockfile and image findings. | Angular 21.2.27 and yarn resolutions; a first attempt with range selectors failed in yarn 1. |

## Spec gaps found

1. **Onboarding path.** The specs name both a base `/onboarding/v1` and the path `/participants/{id}/tier1Users` without saying how they join. The code uses `/onboarding/v1/participants/{id}/tier1Users`.
2. **D120, "three POSTs with a body".** Only two of the operations take a body (start an attempt, create a forced request). Confirmation and cancellation have none. The code treats only those two as body operations.
3. **D132, "status other than ACTIVE".** It is not clear whether OFFBOARDING (left by an interrupted attempt) counts. The code lets a repeat attempt run when the participant is OFFBOARDING, and refuses OFFBOARDED with 409 invalidState.
4. **Credential read before revocation.** The service reads each credential with `GET /credentials/{credentialId}` to skip ones that are already REVOKED. The stub originally lacked this operation, which suggests the published contract is not explicit that it must be supported.
5. **TRACE and unknown methods.** D153 asks for 405 with `Allow` on every undeclared method. Containers handle TRACE before the application, so this needs explicit container settings. The spec could say so.

## Stack checks done

- `smoke.sh`: SMOKE OK, several times, including twice in a row (E124).
- Forced flow: STOPPED attempt (catalogue 409, NOT_POSSIBLE), forced request, 409 sameOperator for the same operator, FORCED after a second operator, Kafka event with headers eventId, offboardingId, correlationId and traceparent.
- API checks: 401, 403, 404, 405 with `Allow` (including TRACE), 406, 413, 415, 400, list 200, openapi 200, metrics 200.
- Store down (`stack.sh store-down-up`): 503 dependencyUnavailable.
- Fuzzing: 4500 requests over 3 seeds, no 5xx.
- JSON logs: the attempt record is nested under `offboarding` with microsecond timestamps (REG-001).
