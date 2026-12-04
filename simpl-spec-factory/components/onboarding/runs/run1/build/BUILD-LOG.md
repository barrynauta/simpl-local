# Build log

Build of the Onboarding component from `input/`, run 1. The work started from a partial earlier attempt in `work/`;
the backend domain, persistence and most services were kept, the rest was finished, fixed and tested.

## Spec gaps found (decided here, recorded as assumptions)

| # | Gap | What the build does |
|---|---|---|
| G1 | D4 lists the problem types but has none for 405. | 405 uses `urn:problem-type:simpl:onboarding:methodNotAllowed`, title "Method not allowed", with an Allow header. |
| G2 | The bulk PUT of validation rules (published `updateValidationRules`) does not say what happens to stored rules missing from the list. | Rules with an id are updated, rules without an id are created, rules not in the list are kept. Deleting is only through DELETE of one rule. |
| G3 | No decision says whether two MIME types may share the same value. | Allowed; the id is the key. |
| G4 | Keycloak 26.8 rejects admin API calls whose token lacks the admin audience. E1 does not mention it. | The realm gives the `onboarding-be` client the default client scope `kc-admin-api`. |
| G5 | E6 says the validation host `localhost` is allowed in the test environment, but inside the compose network the stub is `wiremock`. | Test-only setting `ONBOARDING_VALIDATION_TARGET_OVERRIDES=localhost=http://wiremock:8090` maps the host. The production default is empty. |
| G6 | D36 says operations that are not built answer 404, but a fuzzer expects 405 for undeclared methods on the same paths. | PATCH `/v1/onboardingStatus/{id}` and GET `/v1/user/onboardingData` answer 404; every other method on these paths answers 405. |
| G7 | E7 names `simpl-http-client` and `participant-fe-components`, but neither is available to this build (no access to programme sources). | Framework HTTP client with the D23 timeouts; UI built with PrimeVue unstyled and Tailwind. See DEVIATIONS.md. |
| G8 | Paging gives no upper bound for `page`. A page whose offset passes 2^31 made the data layer fail. | Such a page answers 200 with an empty list and the real totals, like any page after the last. |
| G9 | The HTTP method QUERY (new) is unknown to the security firewall, which answered 400. | The firewall lets any method through; Spring MVC answers 405 with Allow. Path and header checks stay on. |
| G10 | Deleting a rule that a request already ran against: no decision. | 409 resourceInUse; the request keeps its snapshot anyway (SIMPL-24263). |

## Problems solved

| Problem | Cause | Fix |
|---|---|---|
| Backend crash loop at start | Two `CorsConfigurationSource` beans (ours and the MVC one). | `@Qualifier("corsConfigurationSource")`. |
| Approve answered 503 with "RST_STREAM" | The JDK HTTP client tried HTTP/2 cleartext against WireMock. | HTTP/1.1 forced in `DependencyCaller.requestFactory`. |
| New-user creation answered 503 | Keycloak admin API 401, "Expected audience not available". | Client scope `kc-admin-api` (G4); `KC_HOSTNAME` removed so the issuer follows the request host. |
| Integration tests not run | Surefire includes only `*Test`. | Surefire includes `**/*IT.java`. |
| Fuzz: 500 for a query parameter with an empty name | Tomcat `InvalidParameterException` not mapped. | Mapped to 400 invalidInput. |
| Fuzz: 500 when the database restarted mid-call | `JpaSystemException` with SQL state 08 or 57P not seen as store loss. | Mapped to 503 dependencyUnavailable. |
| Fuzz: 415 for PUT `/mimeTypes/supported` | The path matched `/mimeTypes/{id}` PUT first. | Explicit mapping answering 405. |
| Fuzz: TRACE answered 401 | The error dispatch was secured. | ERROR dispatch permitted; `ProblemErrorController` answers 405 with Allow. |
| Fuzz: QUERY answered 400 | Security firewall (G9). | `StrictHttpFirewall` with any method allowed. |
| Fuzz: 500 for `page=222944612` | Offset overflow (G8). | Empty page. |
| `Vary: Accept` missing | `StaticHeadersWriter` skips headers already set. | Header writer that adds the value. |
| PMD: six methods over complexity 10 | Long validation methods. | Split into small checks; behaviour and error order unchanged, tests green. |
| UI image kept HIGH findings after `apk upgrade` | Cached layer. | Rebuilt without cache. |
| PostgreSQL, WireMock, Mailpit images with HIGH findings | Old OS packages, `gosu` and `pebble` binaries with Go CVEs. | Thin derived images in `images/` (see SECURITY-SCAN.md). |

## What does not work or was not done

- No load test was run, so Q1 (response times at design load) and Q2 (throughput) are not proven. QUALITY.md has a short single-user measurement only.
- No CI pipeline exists in this build; the checks run in `mvn verify` and in the image builds.
- Keycloak image keeps 5 HIGH findings (no fix available in the image we may use). See SECURITY-SCAN.md.
- UI: no screens for composite rules or for editing an existing rule (the API supports both). After login the callback query string stays in the address bar.
- Several behaviours are tested only by hand on the running stack, not by own tests: the stuck-evaluation job, the job database lock, the store-down backend, the 403 answers when eIDAS is off, mail contents. TRACEABILITY.md marks them.
- The OpenAPI and the CDM were not updated with the D36 changes; they are inputs of this build.

## Fix iterations

Three fuzz iterations: run 1 found 4 defects, run 2 found 2 more (QUERY method, page overflow), run 3 on the rebuilt
stack was clean (93,551 cases, 0 failures). Each fix got an own test in `ApiConventionsIT`. PMD added late: one
refactoring round of six methods. Final `mvn verify`: 87 tests green, PMD and coverage gates met.
