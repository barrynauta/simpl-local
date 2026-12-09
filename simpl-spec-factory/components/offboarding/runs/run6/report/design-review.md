# Design review

## In short

I reviewed all 153 rules with `check: review` and step 70. This was a reading review: nothing was run or changed. Rules marked n/a are excluded by D124 or D158, or have nothing to apply to.

| Level | met | partly | not met | n/a | total |
|---|---|---|---|---|---|
| MUST | 21 | 22 | 5 | 4 | 52 |
| SHOULD | 46 | 37 | 4 | 14 | 101 |

| Prefix | met | partly | not met | n/a | total |
|---|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 | 2 |
| MACH | 3 | 2 | 1 | 0 | 6 |
| MSV | 2 | 2 | 0 | 1 | 5 |
| OWT | 2 | 4 | 0 | 0 | 6 |
| OWA | 0 | 1 | 0 | 0 | 1 |
| REUSE | 3 | 5 | 0 | 0 | 8 |
| NFR | 0 | 5 | 1 | 0 | 6 |
| SOA | 0 | 1 | 0 | 0 | 1 |
| API | 12 | 5 | 0 | 4 | 21 |
| CODE | 10 | 9 | 5 | 1 | 25 |
| ARCH | 14 | 8 | 0 | 3 | 25 |
| DATA | 13 | 13 | 1 | 1 | 28 |
| SEC | 3 | 2 | 1 | 3 | 9 |
| OPS | 2 | 0 | 0 | 4 | 6 |
| OWASP | 2 | 1 | 0 | 0 | 3 |
| UX | 0 | 0 | 0 | 1 | 1 |

MUST rules not met: MACH-07, NFR-13, CODE-06, CODE-11, CODE-20.

All Java paths below are under `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/`.

### Five most important findings

1. **The prescribed stack is declared but largely not used.** No Java file imports a Simpl library. MapStruct, Lombok and JPA are unused. No frontend source imports eUI. `remoteEntry.js` is hand-written. The stack forbids a hand-written router, yet `web/Routes.java`, `ApiGateFilter` and `QueryCheck` form a second router and query parser in front of Spring MVC. `REUSE.md` says eUI is used.
2. **Data from outside is not bounded.** `client/HttpCaller.once` reads every response with `BodyHandlers.ofString()` and no size limit, including answers from participant agents, before the certificate binding check. `disabledUserIds` is never capped, although the contract says `maxItems: 100`.
3. **Failures in the irreversible phase cannot be diagnosed.** In `service/OffboardingService.changes`, a failed suspension, revocation or account disable only increments a counter. No log says which credential or user failed, or why. Check threads also lose the correlation id (`config/AppConfig.checkExecutor`).
4. **Security defaults fail open in places.** Database passwords have defaults inside the jar (`application.yaml`). A missing CA file silently gives default trust and no client certificate (`AppConfig.mtls`). The address guard resolves the name separately from the HTTP client, calls the host anyway when it does not resolve, and ignores a malformed blocked range.
5. **It runs in the test stack only.** Both Helm charts have `Chart.yaml` and `values.yaml` but no templates. The UI image hard-codes `backend:8080`, `stubs:8080` and Docker's resolver (`offboarding-fe/docker/default.conf`). The backend jar must be built on a host with the Simpl artifacts in `~/.m2`.

### Patterns

The patterns used fit real problems: transactional outbox, lease lock per participant, ShedLock for jobs, insert-only audit entries, retry with deadline, and a circuit breaker. I found no pattern added without a problem. Two things are weak. Retry and breaker are hand-built, and only agent calls have a breaker. The request wrappers (`QueryCheck.NoQuery`, `ApiGateFilter.AcceptOverride`) and the relaxed firewall are extra machinery to force a decided error order past the framework.

## Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | `docs/glossary.md` covers the CDM classes. Schemas `OffboardingCreate`, `ForcedRequestSummary`, `ParticipantState`, `Problem` are missing. It lists `ParticipantRef`, which the contract does not have. |
| DDD-14 | MUST | met | Neighbour shapes are mapped in `client/Neighbours` and `client/AgentChecker`. The API uses its own terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | partly | Own image per part, but the jar is built on the host (`offboarding-be/Dockerfile`, `stack.sh up`). Charts have no templates. |
| MACH-02 | MUST | met | Only HTTP and Kafka; own database. |
| MACH-03 | MUST | met | Operations match `web/Routes.java`; event in `docs/asyncapi.yaml`. Test-only `/test/clock` is in no contract. |
| MACH-06 | SHOULD | met | Lock, outbox and requests are in PostgreSQL. Only breaker state is per instance (`client/CircuitBreakers`). |
| MACH-07 | MUST | not met | Default passwords `offboarding-pw`, `offboarding_owner-pw`, `offboarding_retention-pw` in `application.yaml`. Upstream hosts hard-coded in UI `default.conf`. |
| MACH-09 | SHOULD | partly | Containers and graceful shutdown. But 20 s shutdown and 25 s grace against a 60 s request deadline. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | One database, own roles. |
| MSV-04 | MUST | n/a | No event consumer. The producer sends `eventId` (`jobs/Jobs.relay`). |
| MSV-06 | MUST | partly | Neighbours and agents have timeout, retry, deadline. No timeout is set for Keycloak token or JWKS calls (`AppConfig.authorizedClientManager`, `SecurityConfig.jwtDecoder`). |
| MSV-09 | MUST | partly | Header goes out and into Kafka. `AgentChecker` log lines on pool threads have no `correlationId`. |
| MSV-10 | SHOULD | met | JSON logs; Prometheus on 8081. |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Only health and metrics exposed; clean errors. Test clock controller ships in the production jar (flag-guarded, no auth). Default passwords. |
| OWT-A04 | MUST | partly | Standard crypto. Defaults are plain http and plaintext Kafka; passwords in `application.yaml`. |
| OWT-A07 | MUST | partly | Signature, issuer, audience, expiry checked (`config/SecurityConfig.jwtDecoder`). No limit on repeated failures. |
| OWT-A08 | MUST | met | Agent certificate bound to a VALID credential (`AgentChecker.bound`); JSON read as trees; base images pinned. |
| OWT-A09 | MUST | met | `web/CallLog` logs and counts every refusal. Alert rule is outside the build (D113). |
| OWT-A10 | MUST | partly | The flow fails closed. TLS setup and address guard do not always (finding 4). |
| OWA-API8 | SHOULD | partly | https server URL in the contract. No CORS or header rules. UI nginx sets no security headers and `Access-Control-Allow-Origin *` on `remoteEntry.js`. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Tokens and OAuth use Spring Security. Own PEM key loader (`AppConfig.key`), CIDR matcher (`AddressGuard.inRange`), base58 multihash. Simpl mTLS client not used. |
| REUSE-02 | SHOULD | partly | Own percent decoder and query parser (`web/QueryCheck`, `ApiGateFilter.validateStates`); JSON built by string concatenation (`Neighbours.setStatus`). |
| REUSE-03 | SHOULD | met | PostgreSQL, Kafka, Keycloak, ShedLock. |
| REUSE-04 | MUST | met | OAuth 2.0, token exchange, RFC 9457. Missing CloudEvents is a recorded decision (AD-13). |
| REUSE-05 | SHOULD | partly | Every catalogue entry is answered. "Treated as not available" for `simpl-http-client` shows no attempt to resolve it. |
| REUSE-06 | SHOULD | partly | Patterns are named, but not each with its place in the code. |
| REUSE-07 | MUST | partly | `REUSE.md` omits the own router, query parser, retry, breaker, address guard, PEM loader and `remoteEntry.js`. The eUI claim is wrong. |
| REUSE-09 | SHOULD | met | No copied or patched framework code. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Pools, queue, SQL limits, container limits exist. Unbounded: response bodies, `tier1Users`, `disabledUserIds`, breaker map. Credential paging allows 1,000,000 items. |
| NFR-06 | MUST | partly | Targets and restore steps in `docs/operations.md`. No backup job; no restore run recorded in the build. |
| NFR-08 | SHOULD | partly | JSON logs and `traceparent`. Correlation id lost on check threads; no `operation` tag on HTTP metrics (D139); no outbound call metrics. |
| NFR-11 | SHOULD | partly | Backend is configured by environment. UI image bakes in upstream hosts and resolver. |
| NFR-12 | SHOULD | partly | "A handful of calls per day". The Q105 figures and data volume are missing. |
| NFR-13 | MUST | not met | `QUALITY.md` has no NFR table and does not list Q101 or Q102 as not measured. Only `operations.md` says no load test ran. |
| SOA-05 | SHOULD | partly | Cancelling a request also needs the Identity Provider (`ForcedRequestService.cancel`), though the change does not. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | CDM in `docs/data-model.md` covers the entities. |
| API-02 | SHOULD | partly | Schemas follow CDM names but are defined locally. |
| API-03 | SHOULD | met | Hand-written file; springdoc disabled. |
| API-10 | SHOULD | met | Plural collections. |
| API-11 | SHOULD | met | GET reads, POST creates or triggers. |
| API-15 | SHOULD | met | American spelling. |
| API-19 | SHOULD | met | Business names. |
| API-22 | SHOULD | met | Realistic examples. |
| API-28 | SHOULD | partly | `confirmation` and `cancellation` are controllers named as nouns. |
| API-30 | SHOULD | met | `/offboardings/{offboardingId}`. |
| API-35 | SHOULD | met | `Accept` set in `Neighbours` and `AgentChecker`. |
| API-49 | SHOULD | partly | Starts with business purpose, then decision history and ids. |
| API-50 | SHOULD | met | `id` on resources. |
| API-51 | SHOULD | partly | `basedOnOffboardingId`, `offboardingId`, `participantId`. |
| API-54 | SHOULD | n/a | No named identifier types. |
| API-55 | SHOULD | n/a | No standard business identifier. |
| API-58 | SHOULD | met | `states` has an enum. |
| API-60 | SHOULD | met | Required flags set. |
| API-62 | MUST | partly | `asyncapi.yaml` is in `work/docs`, not in the backend repository. |
| API-79 | SHOULD | n/a | D158. |
| API-80 | SHOULD | n/a | D158. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | not met | `OffboardingService.run` and `changes` each do many things in about 100 lines. |
| CODE-09 | MUST | met | No unrelated blocks merged behind flags. |
| CODE-11 | MUST | not met | Services depend on concrete `Neighbours`, `Store`, `CheckRunner`, `TokenProvider`. The service layer imports `web.ApiException`. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | partly | Long methods; anonymous filter subclass in `SecurityConfig`; nested ternaries. |
| CODE-17 | MUST | partly | Names such as `n`, `c`, `a`, `t`; method `open1` in the list component. |
| CODE-20 | MUST | not met | Finding 3. `activeResourceDescriptions` also swallows its error; several agent non-200 answers are not logged. |
| CODE-21 | SHOULD | partly | Log4j 2 with an own template. |
| CODE-24 | MUST | partly | Levels used mostly fit; failed remote changes are logged at no level. |
| CODE-25 | SHOULD | partly | Every 5xx, also an expected 503, is ERROR (`CallLog`). |
| CODE-30 | SHOULD | partly | Call lines have ids; many warnings have no participant or attempt id. |
| CODE-32 | SHOULD | partly | No e-mail addresses. Free-text reason and user ids are logged (decided, m27). |
| CODE-33 | SHOULD | not met | Own exceptions do not use the shared base. |
| CODE-34 | MUST | met | One advice and one writer, same `ProblemType`. Mapping any `IllegalStateException` to 409 in `ForcedRequestService.confirm` is fragile. |
| CODE-35 | MUST | met | Data access, container parsing and catch-all handled. |
| CODE-36 | MUST | met | `ProblemType` fixes status and title. |
| CODE-44 | SHOULD | met | Enum error type. |
| CODE-45 | SHOULD | n/a | D158. |
| CODE-46 | SHOULD | partly | Breaker only for agents. |
| CODE-48 | SHOULD | met | Spring wiring; a few objects built inline. |
| CODE-50 | SHOULD | met | JSON on stdout. |
| CODE-52 | SHOULD | not met | Own `log4j2-offboarding-template.json`. |
| CODE-54 | MUST | partly | Formatting enforced; design and logging gaps above. |
| CODE-55 | SHOULD | met | Spotless from the parent; ESLint and Prettier. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No central dependency beyond the authority. |
| ARCH-02 | MUST | met | Others see only API and event. |
| ARCH-04 | SHOULD | met | Each dependency is needed. |
| ARCH-05 | SHOULD | met | Business-oriented API. |
| ARCH-07 | MUST | partly | Design allows replicas. `replicaCount: 1` and no templates. |
| ARCH-08 | SHOULD | met | EUPL. |
| ARCH-09 | SHOULD | met | No vendor SDK. |
| ARCH-11 | SHOULD | met | Plain REST. |
| ARCH-13 | SHOULD | met | Docs describe contracts and protocols. |
| ARCH-14 | SHOULD | n/a | D158. |
| ARCH-17 | MUST | partly | Good access control; TLS not enforced to neighbours or Kafka; default passwords. |
| ARCH-18 | MUST | met | Transactions, unique indexes, insert-only grants. |
| ARCH-19 | MUST | partly | Backup only documented; one replica. |
| ARCH-20 | MUST | partly | Outbox data is cleared. `forced_request` (reason, user ids) is never purged. |
| ARCH-22 | SHOULD | n/a | D124. |
| ARCH-23 | SHOULD | n/a | D124. |
| ARCH-24 | SHOULD | partly | No pipeline, no chart templates, host-built jar. |
| ARCH-25 | SHOULD | met | One capability. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | partly | Only an e-mail command is published (decided, A23). |
| ARCH-28 | SHOULD | partly | E-mail is queued; off-boarding holds the request up to 60 s (decided). |
| ARCH-30 | SHOULD | met | Three database roles, scoped token, non-root. |
| ARCH-31 | SHOULD | met | Service checks tokens and input itself. |
| ARCH-33 | SHOULD | met | Two retries with waits. |
| ARCH-34 | SHOULD | partly | As CODE-46. |

### DATA

All in `docs/data-model.md`.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | CDM present. |
| DATA-02 | SHOULD | met | LDM present. |
| DATA-03 | SHOULD | met | PDM present. |
| DATA-04 | SHOULD | partly | `recovered`, `interruptionReason` in the CDM. |
| DATA-05 | SHOULD | partly | Recovery flag and technical timestamps. |
| DATA-06 | SHOULD | partly | `disabledUserIds` is a relation kept as an attribute. |
| DATA-07 | SHOULD | partly | `interruptionReason` lists no values in the CDM. |
| DATA-08 | SHOULD | met | Verb labels. |
| DATA-09 | SHOULD | met | Noun classes. |
| DATA-10 | SHOULD | partly | Most CDM attributes have no type. |
| DATA-11 | SHOULD | partly | `isAuthority`, `recovered`. |
| DATA-12 | SHOULD | partly | `statusChangeTimestamp`, `registrationTimestamp`. |
| DATA-13 | SHOULD | met | Multiplicities at both ends. |
| DATA-14 | SHOULD | met | No request or response classes. |
| DATA-15 | SHOULD | partly | Recovery mechanics in the business model. |
| DATA-16 | SHOULD | partly | `ParticipantAgent.credentialStatus` repeats `Credential.status`. |
| DATA-17 | SHOULD | met | Class diagram. |
| DATA-19 | SHOULD | partly | Types and primary keys shown; not all other candidate keys. |
| DATA-20 | SHOULD | met | Multiplicities shown. |
| DATA-21 | SHOULD | n/a | No many-to-many. |
| DATA-22 | SHOULD | not met | PDM is markdown tables, not UML (D158 asks UML). |
| DATA-23 | SHOULD | partly | Physical types listed, but in tables. |
| DATA-24 | SHOULD | met | Keys listed. |
| DATA-25 | SHOULD | met | Indexes match the changelog. |
| DATA-26 | MUST | met | CDM matches API fields. |
| DATA-27 | MUST | met | Contract matches the model. |
| DATA-28 | MUST | partly | Doc says the `ANOTHER_ATTEMPT_COMPLETED` entry is void; `OffboardingService.finish` writes it non-void. Outbox states HELD and DISCARDED are missing. |
| DATA-29 | MUST | partly | CDM in `work/docs`, API in the backend repository. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | `docs/threat-model.md`, AD-25. |
| SEC-02 | MUST | n/a | Guideline not available. |
| SEC-07 | SHOULD | met | Keycloak tokens. |
| SEC-11 | SHOULD | partly | stdout only; no shipping set up. |
| SEC-12 | SHOULD | n/a | D124. |
| SEC-13 | SHOULD | n/a | D124. |
| SEC-15 | SHOULD | not met | Own `SSLContext` and JDK client (`AppConfig.agentChecker`). |
| SEC-22 | SHOULD | partly | Bootstrap admin in the stack; technical accounts not documented. |
| SEC-23 | SHOULD | met | Rights go through roles. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic data. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | D124, D158. |
| OPS-29 | SHOULD | n/a | D124, D158. |
| OPS-37 | MUST | n/a | D158. |
| OWASP-01 | MUST | partly | Gaps in address guard, defaults, rate limiting. |
| OWASP-05 | MUST | met | STRIDE per boundary. |
| OWASP-10 | MUST | met | Refusals logged and counted. |
| UX-01 | MUST | n/a | UX guidelines not available. |

## Disagreements with the build's own documents

The build's documents give few verdicts per rule, so these compare claims with code. I found nothing the build reports as failed that I would rate as met.

| Document says | The code shows |
|---|---|
| `REUSE.md`: "The UI uses `@eui/deps-base`"; `architecture.md`: UI "with eUI" | It is a dependency only. No source file imports eUI. Templates and CSS are own work. |
| `REUSE.md`: starter "on the class path for common configuration" | No code imports it, and one of its auto-configurations is excluded. I saw no use of it. |
| `REUSE.md`: own HTTP code is "behind an adapter named after the library's role" | D124 asks for an adapter named after the library. There is no such adapter or interface. |
| `REUSE.md` is the record of reuse decisions | It lists catalogue entries and Simpl libraries, not what was built instead of reused. |
| `DEVIATIONS.md` 4: JPA is there "via the Simpl starter" | `pom.xml` declares it directly, as the stack requires. |
| `DEVIATIONS.md` covers the differences from the stack | The own router and query parser, unused eUI, own log format and own mTLS client are not listed. D160 asks for an approved decision for other libraries; I found none for these or for the breaker. |
| `QUALITY.md` | D124 and D158 ask it to list the rules that do not apply. It does not. No NFR table. Q106 limits on complexity and method length are not reported. |
| `api-notes.md`: correlation id is in every log line | Not on the check pool threads. |
| `threat-model.md`: every resolved address is checked | An unresolved name is still called, and the client resolves again by itself. The certificate check limits the harm. |
| `threat-model.md`, denial of service from agents: time limits and breaker | Response size is not limited. |
| `data-model.md`: void entry example, outbox states | Do not match the code (DATA-28). |
| `architecture.md`: recovery handles "up to 20 attempts" | `Jobs.recovery` pages through up to 1,000. |

Checked and true: 32 backend tests (by `@Test` count), Spotless is active through the parent, ESLint is installed and configured. I did not re-measure coverage.

## Findings for the next run

**Rules and automatic checks**
1. Check that stack libraries are used, not only declared: fail when a required library has no import. Include eUI.
2. Add a rule: every response from outside has a size limit. Name participant-controlled endpoints.
3. Add a rule: every failed state-changing outbound call logs the target id, the attempt id and the reason. Add a test that reads the logs.
4. Add a rule: no default value for any password or secret; startup fails when TLS material is configured badly or is missing.
5. Require the correlation id to survive thread pools, with a test on an agent failure line.
6. Check response arrays against the contract's `maxItems` with an over-limit case.

**Briefs**
1. `REUSE.md` needs a second table: "built ourselves", with the library considered and the reason.
2. `QUALITY.md` needs a fixed template: every Q target with measured value or "not measured", and every n/a rule with its decision.
3. Ask for a last pass that compares the docs with the code after all fixes.

**Decisions**
1. D160 demands the stack "exactly" but the environment may not supply working parts of it (eUI with esbuild, `simpl-http-client`). Say what to do then, and require an approved decision.
2. D153's exact error order drives the own router and request wrappers. Either allow the framework's order or name the extension point to use.
3. D158 says there is no Helm chart, while the technology stack requires `charts/`. Choose one. If charts are required, require templates that render.
4. Decide whether CODE-11 (interfaces for every collaborator) is really wanted. Applied strictly it adds interfaces with one implementation.
5. Set a retention rule for `forced_request`.

**Scope note:** I did not read `tests/` or `report/`. NFR-06 and NFR-13 are judged on the build's files only; the step 70 report may hold the missing measurements.
