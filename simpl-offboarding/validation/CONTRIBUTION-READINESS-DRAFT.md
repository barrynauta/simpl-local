# Contribution readiness of off-boarding: gap analysis (draft)

Date: 9 December 2026. Status: draft, for Barry. Nothing here is a decision.

**A hypothesis, not a plan (Barry, 9 Dec 2026):** the generated code will not become upstream. The question this file answers is whether the specifications, with the technology stack as part of them, are complete enough that a build could meet the bar of the Simpl source base. Run 6 tests that hypothesis on the stack (decision D160).

## 1. Purpose and sources

Purpose: list what Simpl-Open asks of a component that enters its source base (code.europa.eu), and compare it with what the off-boarding build and its documents have today. The aim is to see how far the factory-built component is from being considered by PSO.

What I read:

- Simpl rules: the foundations clone `~/src/gitlab/foundations/` (architecture: `coding-guidelines.md`, `api-guidelines.md`, `devsecops.md`, `technology-choices.md`, `logging-monitoring-reporting.md`, `agent-anatomy.md`; non-functional-requirements NFR01 and NFR08), the factory's frozen rule list `~/src/wt-offboarding/simpl-spec-factory/guidelines/rules.md` (277 Simpl rules, copies of 17 Nov 2026, ids like CODE-11, OPS-05), and the Notion handbook copies in the KB (`simpl/notion/Simpl/Development handbook/SDLC in Simpl-open/Software production guidelines/`: Repository management, Coding guidelines, Application guidelines, Commit guidelines).
- An upstream example for layout: `~/src/gitlab/governance/participant-management/user-roles/users-roles-be`, plus the Identity Provider, Contract Manager and Pipeline clones for evidence.
- KB: mail of 4 Jun 2026 on code contributions, mails of 10 and 11 Jun 2026 on contribution processes, the Definition of Done (DoD) thread of 1 Sep 2026, the PSO entry criteria reports for R4.0 (`qa/20260729-release-4.0-entry-acceptance-criteria-report.md`) and R4.1.0 (mail of 11 Nov 2026), Barry's mail of 16 Nov 2026 on test automation, the coding guidelines meeting of 2 Dec 2026, the Fortify to GitLab Ultimate mail of 9 Sep 2026.
- Off-boarding: specs in `simpl-offboarding/`, the factory component, run 5 (`~/src/spec-factory-runs/simpl-open-offboarding-run5/`: code, REPORT.md, design-review.md, QUALITY.md, REUSE.md, DEVIATIONS.md, SECURITY-SCAN.md), and the full stack log `~/wt-offb/simpl-demo/real-stack/full/PHASE-5-LOG.md`.

Limits of this draft:

- I did not find a written PSO validation process for a community contribution, nor the "Checklist - PSO Review Process for SCx Source Code Deliverables" (Confluence 131663266) or the PSO Development Handbook v1.8 (not in the KB or the factory sources). Where a rule depends on them I write "unknown".
- Which route applies (SC-1 delivery under the PSO review cycle, or a community contribution under `simpl-contributions`) is not decided. The rules below are mostly the same for both. See row 1.
- Numbers for run 5 come from its reports. Items fixed after run 5 (D156, D134, accessibility) are marked "after run 5".
- The line and method counts in section 6 are my own measurements with cloc and a rough script. They are not tool results from the build.

## 2. Requirements table

Status: met, partly, missing, unknown. "Who" is where the work sits.

### 2.1 Route, repository and layout

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 1 | The route into the source base is defined: SC-1 contractor delivery (PSO review cycle process, entry criteria, DoD) or community contribution (issue, fork, merge request, relevance criteria, PSO and DG Connect decide) | KB mail 20260604 (relevance criteria, 6 items); mail 20260610 (common pipeline idea, "Human review (Definition of Done)", "Released EUPL" is a proposal by Eddie, not a decision); mails 20260521 and 20260611 (Robert asks SC-1 what "third party" and "external contributor" mean, no answer in the KB) | unknown | No document says which route a factory-built component takes. The six relevance criteria are plausible to meet (real problem, related to components, aligned with architecture, technically works, reusable, documented). | Decide the route first. It decides who reviews, which pipeline runs, and who owns the code afterwards. | Barry, DG Connect, PSO |
| 2 | The component has its own repository in the capability-based tree, named in kebab-case with a role suffix (`-be`, `-fe`) | Repository management.md ("Repository Name Convention"); KB qa/20260601 (four-phase restructuring); upstream clones such as `governance/participant-management/user-roles/users-roles-be` | missing | Code lives only in the factory run folder `build/work`. Names `offboarding-be` and the UI fit the convention. | Pick the path (proposal only: `governance/participant-management/offboarding/offboarding-be` and `offboarding-fe`; the capability map decides). Split backend and UI into two repos as upstream does. | SC-1, DG Connect, PSO |
| 3 | Standard repo contents: `src/`, `charts/`, `openapi/`, `documents/{architecture,deployment-guide,installation-guide,upgrade-guide,user-manual}`, `README.md`, `LICENSE`, `CHANGELOG.md`, `NOTICE`, `THIRD_PARTY_LICENCES.md`, `CREDITS.pdf`, `pipeline.variables.sh`, `sonar-project.properties`, `.gitlab/CODEOWNERS`, `.gitlab/merge_request_templates/Default.md` | Upstream `users-roles-be` listing; PSO R4.0 report (repository documentation, common README structure); mail 20260604 says `doc/` next to `src` and `cfg` | partly | Run 5 has `backend/`, `ui/`, `docs/` (api, architecture, asyncapi, data-model, glossary, operations, threat-model, ui, README), `sbom/`, `security/`. None of the other files exist. | Reshape into the upstream layout. Note: the upstream clones use `documents/` and `charts/`, not `doc/` and `cfg/` as in Barry's mail. I found no written rule for the folder name, so confirm it with PSO. | Factory run (layout step), Barry (confirm names) |
| 4 | README with table of contents, overview, prerequisites, quick start, installation, configuration, testing, contact, licence | Upstream `users-roles-be/README.md`; Repository management.md; PSO R4.0 (README structure common to all components) | partly | `docs/README.md` exists in run 5; a different README for the guides is in `08-documentation/`. Structure does not follow the upstream one. | Write one README in the upstream structure. | Factory run |
| 5 | CODEOWNERS pointing at a per-repo subgroup under `sc1/codeowners`; merge request template with checklist (unit tests, logical data model, deployment docs) | Upstream `.gitlab/CODEOWNERS` and `merge_request_templates/Default.md` (git log: "Point CODEOWNERS at per-repo subgroup") | missing | No repo yet. | Create the subgroup and owners. Who owns an AI-generated component after the hand-over is open. | SC-1, PSO |
| 6 | Java groupId and packages `eu.europa.ec.simpl.<service>`, hexagonal layout (`application`, `domain`, `infrastructure/{config,controller,repository,adapter}`) | Repository management.md ("Package Creation"); upstream pom and package `eu.europa.ec.simpl.usersroles` | missing | Run 5 uses `eu.simpl.offboarding` with packages `clients`, `domain`, `jobs`, `ops`, `service`, `store`, `support`, `web`. | Rename and regroup in the next run, with the layout as a build input. | Factory run |
| 7 | Semantic Versioning for every artefact; version taken from the pipeline (`PROJECT_RELEASE_VERSION`); CHANGELOG | OPS-15; upstream pom and chart; CHANGELOG.md in upstream | partly | pom version fixed at `1.0.0`; OpenAPI version `1.0.0-draft`; no changelog. | Version from the pipeline; changelog; final API version. | Factory run |
| 8 | GitFlow branches (main, develop, feature/*, release, hotfix), protected main and develop; commit message prefix with the Jira key (`SIMPL-1000 ...`) | OPS-16 to OPS-22; Commit guidelines.md; foundations develop-branch workflow (KB memory: MRs go to `develop`, merged to main at sprint end) | unknown | No repo. Stories are named `OFFB-1` to `OFFB-31`, not Simpl Jira keys. PSO reports Jira-Git traceability as a failing check (R4.0, R4.1.0). | Create an epic and stories in Jira with SIMPL keys and map them to OFFB ids; commit with the key. | Barry, SC-1 |
| 9 | Business process documentation in `foundations/business-processes/bpNN-...` (README, dynamic view, numbered step files, media) | Upstream `bp03a-onboarding-participant-providers` listing | partly | BP-OB exists as ArchiMate XML, views and requirements in `01-requirements/business-process/`; not in the upstream markdown form. | Convert to the upstream folder form. | Factory run or Barry |
| 10 | Architecture decisions as ADRs from `adr/template.md`, ratified by the Technical Council (TC) | `foundations/architecture/adr/README.md` (Draft, Proposed, Accepted, Superseded; owned by DG Connect, ratified by TC) | partly | ADR-001 (connector enforcement) and ADR-002 (off-boarding as life cycle of the participant) are adapted from the template. ADR-001 is chosen by Barry, validation pending; ADR-002 is proposed (7 Dec 2026). | Submit to the TC. ADR-002 decides whether a separate service exists at all (see section 4). | Barry, TC |
| 11 | A new technology gets a row in the technology table, linked to an ADR | `technology-choices.md` (intro) | missing | Libraries not in the table: Resilience4j, logstash-logback-encoder, Flyway, OpenTelemetry API and SDK, Micrometer, PIT, WireMock (test), PrimeVue and Tailwind (used upstream, but not in the table). | Either drop them in favour of the Simpl ones, or add rows with ADRs. | Factory run, Barry |

### 2.2 Technology and frameworks

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 12 | Java 21 and the Simpl parent POM (`eu.europa.ec.simpl:simpl-parent`; 3.3.0 in `identity-provider-be` main of 26 Nov 2026, which brings Spring Boot 4.1.2; `users-roles-be` still on 2.16.0 with Spring Boot 3.5.0). Corrected 9 Dec 2026: now fixed in `guidelines/technology-stack-participant-management.yaml`, decision D160 | Upstream `pom.xml`, `Dockerfile` (`eclipse-temurin:21`), NOTICE | partly | Java 21 matches. Run 5 uses Spring Boot 4.2.0 as parent (`build.yaml` says Spring Boot 4). | Build on the Simpl parent and its Spring Boot line, or get an explicit TC decision for 4.x. I found no written rule that fixes the Spring Boot version. | Factory run (profile), upstream owner of simpl-parent, SC-1 |
| 13 | Use the shared Simpl libraries: `simpl-spring-boot-starter`, `simpl-http-client-core` (mTLS, proof cache, OCSP), `simpl-api-iaa`, participant-common | Upstream pom; SEC-15 to SEC-19; REUSE catalogue (factory) | missing | REUSE.md: the libraries "not available in the build environment"; own code `NeighbourHttp`, `AgentClient`, `support/`. | Give the factory access to the artefacts (Maven registry on code.europa.eu) and rebuild against them. | Barry (access), factory run |
| 14 | Standard Spring building blocks: MVC controllers, Spring Security filter chain, Actuator; Dependency Injection against interfaces | CODE-11 (MUST), CODE-12 (MUST), CODE-48; upstream pom (`spring-boot-starter-web`, `-actuator`, `-validation`) | missing | DEVIATIONS 4 and 5: one front-controller filter `ApiGate` replaces the filter chain and MVC; a JDK `HttpServer` on port 8081 replaces Actuator; hand-written router, query parser, OAuth client, PEM parser (design review, finding 1). CODE-11 is the only MUST not met. | Rebuild on the standard blocks. The error order of D153 has to be kept by other means (see section 4). | Factory run |
| 15 | Database access through DAO or repository classes; migration tool | CODE-47; upstream `users-roles-be` uses `spring-boot-starter-data-jpa` and a `liquibase` package; the IdP has a Liquibase changelog | partly | Run 5 uses JDBC with a `Store` class and Flyway (`V1__offboarding.sql`). PostgreSQL itself is the Simpl choice. | Check with IAA owners whether Liquibase and JPA are expected. I found no rule that mandates them. | Upstream owners (IAA), SC-1 |
| 16 | Messaging: Kafka; events as CloudEvents 1.0.2 in binary mode, UUID v7 ids, topic names `<owner>.events.<subject>.<verb>`; an AsyncAPI file | API-62 to API-80 | unknown | AsyncAPI file exists (`docs/asyncapi.yaml`, `02-architecture/asyncapi/`). The producer uses plain `kafka-clients` on the topic `notifications` (fixed by E105, API-79 and API-80 marked not applicable by D158). I did not check the message headers against CloudEvents. | Check the message against API-65 to API-76 and the Notification Service contract. | Factory run, Notification Service owners |
| 17 | Tier 1 user authentication by OpenID Connect via the Tier 1 provider (Keycloak) | SEC-07, OWASP-08; technology-choices.md | partly | Keycloak 26.5 used in the stack; own `TokenValidator` over Spring's JWT decoder. Real stack: the exchanged token was refused until the Simpl plugin claims (`dsCredentialId`, `dsRoles`, `dsParticipantId`, `dsAttributes`, `dsPublicKey`) became default scopes of client `offboarding-be` (PHASE-5-LOG, failure 2). | Put the claims and client setup in the realm configuration owned by IAA. | Upstream owner (IAA), factory run |
| 18 | UI: Vue 3 with PrimeVue, Tailwind and the shared `@simpl/vue-components`; Prettier with TypeScript config | CODE-05 (MUST); Application guidelines.md (shared design system, micro frontends); upstream `schema-manager-fe` (primevue ^4.3.9, tailwindcss ^4.3.2, `@simpl/vue-components`, prettier) | partly | Same family (Vue 3.5, PrimeVue 4.5.5, Tailwind 4.3.5), but no `@simpl/vue-components` (REUSE: package not available), no Prettier or ESLint. The participant list itself lives in `identity-provider-fe`, which is Angular (angular.json, jest). | Decide where the Offboard action lives (see section 3). Use the shared components. | Factory run, IAA frontend owners  Decided 9 Dec 2026 (D160): Angular with EUI 21.4.4, like every participant management and IAA frontend upstream; Vue is the data and integration domains. |

### 2.3 Code quality and coding guidelines

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 19 | Java formatted with Spotless (Palantir format), enforced in the Maven build | coding-guidelines.md 1.1; CODE-01 (MUST), CODE-02 | missing | No Spotless in `backend/pom.xml`. | Add and run. | Factory run |
| 20 | Vue formatted with Prettier (TypeScript config); Angular linted with angular-eslint "all" | coding-guidelines.md 1.2, 1.3; CODE-03 to CODE-05 (MUST) | missing | `ui/package.json` has no prettier or eslint. | Add and run. | Factory run |
| 21 | Sonar quality gate with the PSO quality profile; static analysis in every pipeline | OPS-06 (MUST), OPS-24, OPS-33 (MUST); `sonar-project.properties` upstream | missing | QUALITY.md and design review: "No lint or static-analysis tooling" (CODE-55). Q106 target "static analysis without HIGH" is not measured. | Add `sonar-project.properties`; first Sonar run. | Factory run, PSO (profile) |
| 22 | Classes depend on interfaces; methods do one thing; line and complexity limits | CODE-06, CODE-07, CODE-11 (MUST); handbook coding page (120 characters per line, nesting at most 3 levels) | partly | Design review: CODE-11 not met. My count: 198 methods, 1 over 50 lines (a constructor of 51), 8 over 30 lines. Line length and nesting not checked. | Refactor to interfaces; measure with Sonar. | Factory run |
| 23 | Logging through the Simpl Log4J wrapper, common Simpl log format, levels Trace to Fatal as defined, stack trace on exceptions, no sensitive data or PII | CODE-21, CODE-22 to CODE-32, CODE-52; upstream `application-local.yml` uses `log4j2-local.xml` | partly | Logback with logstash JSON encoder. Design review: CODE-21, CODE-52 not recorded as deviations; correlation id lost on the check threads (MSV-09); failure causes of agent calls not logged (CODE-20). The reason text typed by operators is free text and appears in the attempt record: PII check not done. | Switch to the wrapper; fix the two logging bugs; PII review of the record. | Factory run |
| 24 | Exceptions: one system-wide exception class extending RuntimeException with enum error codes; no swallow, no log-and-rethrow; `@throws` in Javadoc | CODE-33 to CODE-44; coding-guidelines.md 2.5 | partly | Own `ApiException`, `ProblemType`, `Unavailable`, `DeadlineExceeded` etc. (design review: "own exception base", not recorded). Javadoc `@throws` not checked. | Align with the shared exception framework once its library is available. | Factory run |
| 25 | Patterns: circuit breaker, DAO, messaging gateway, tolerant reader, externalised configuration | coding-guidelines.md 2.6; CODE-46 to CODE-53 | partly | Resilience4j breaker present; `Store` as DAO; no messaging gateway class (DEVIATIONS 10); configuration from environment (`Settings.java`): met; tolerant reader not checked. | Add the gateway class. | Factory run |
| 26 | English identifiers and comments | CODE-14, CODE-15 | unknown | Not checked by tool; names in the files I opened are English. | Review. | PSO reviewer |
| 27 | PSO coding guidelines (PSO Development Handbook v1.8) and the PSO quality profile in Sonar | coding-guidelines.md 1.1; guidelines/README.md ("Not here yet") | unknown | Not available to the factory. PSO already runs "manual code verification" (KB meeting 20251020, mail 20251120 on bugs against the PSO coding guidelines); I did not read the details. Meeting of 2 Dec 2026: the coding guidelines are "defined since November 2025", SC-1 owes a finalisation plan by 11 Dec 2026. | Get the handbook (it would add `HB-` rules). | Barry, PSO |

### 2.4 Tests

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 28 | Unit tests, minimum coverage 80 percent | Handbook "Coding guidelines" (minimum 80 percent); CODE-10 (MUST, "high") | partly | JaCoCo line coverage 80.6 percent (60 backend tests, 5 test classes), UI 82 percent (64 Vitest tests). Measured by JaCoCo, not Sonar. Upstream Sonar excludes controllers, dto, configuration from coverage; a Sonar number can differ. | Run Sonar; keep at or above 80. | Factory run |
| 29 | Automated tests for each acceptance criterion, created with the story and passing | DoD (Annex TS1 2.1: "Relevant automated tests are created", "Automated tests are passed"); Barry's mail 20261116; PSO sprint entry criteria | partly | 321 scenarios: 304 pass, 15 fail, 2 not run. 197 of 210 live criteria fully pass, 11 have a failing or unrun scenario, 2 have none. After run 5: D156, D134 and the accessibility defect fixed in the real-stack copy. 3 of the 15 failures fall to these fixes; 6 are suite bugs, 1 a stub bug. Run 6 adds regression features REG-001 to REG-003. | Run 6 green on the regression and failing scenarios. | Factory run |
| 30 | Gherkin files in the Simpl test repositories, run by the Simpl test tooling | Barry's mail 20261116 ("Gherkin files in the testing repositories"); upstream `testing/simpl-iaa-test-automation` (Maven project, `src/test/resources/smoke/*.feature`) | missing | Run 5 suite: 21 feature files (2,544 lines) and 14 Python files (5,074 lines), behave 1.3.3, outside the component. | Decide: port step definitions to the Simpl runner, or ask PSO to accept the Python suite. I did not check which runner the Simpl repos use. | Barry, PSO, SC-1 test team |
| 31 | Test cases in Jira Xray, test plan, test report with pass rates and justification of failures (Allure), defect retest report | PSO R4.0 and R4.1.0 entry reports | missing | None. Results exist in REPORT.md. | Produce the PSO test report format from the run report; create Xray cases linked to stories. | Barry, PSO |
| 32 | Integration and end-to-end tests with the real neighbours; traceability from roadmap item and business process to executed tests | PSO R4.0 ("no traceability between roadmap items, business processes and E2E tests") | partly | Full stack on Simpl-Open R4.1 with IAA on: 49 of 49 smoke checks (9 Dec 2026). Still simulated: participant status (a shim, because the real Identity Provider has none), the Contract Manager (WireMock), catalogue counts are stack-wide. | Needs the upstream changes in section 3 before a real E2E run is possible. | Upstream owners, factory run |
| 33 | Non-functional tests: performance, security, DAST in pre-prod | DEVSECOPS (DAST on agents in pre-prod, by the end-to-end team); OPS-09; PSO R4.0 and R4.1.0 ("No DAST or other security testing evidence") | partly | Load: 5 of 6 operations meet p95; `confirmForcedOffboardingRequest` 4,300 ms against 3,000 ms (4.7 s on the real stack); throughput 1.77 requests per second against the 5 targeted, not shown. Fuzzing (Schemathesis): 0 findings. No DAST. | Fix the slow operation or change the target; DAST is a PSO and end-to-end team activity. | Factory run, PSO |

### 2.5 Security

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 34 | SAST on every commit, quality gate blocks merge | OPS-05, OPS-06 (MUST); devsecops.md (Fortify on Demand) | unknown | No SAST run. The tool is unsettled: devsecops.md names Fortify; mail of 9 Sep 2026 says SC-3 uses GitLab Ultimate scanning in a fork and no change request for SC-1. Latest source wins: I could not determine the tool for a new component. | Ask PSO which scanner applies. | PSO, DG Connect |
| 35 | SCA (dependency scanning) on every commit | OPS-07 | partly | Trivy fs: 3 HIGH before, 0 after (lz4-java, snappy-java pinned). One run, not in a pipeline. | Pipeline job. | Factory run |
| 36 | Container image scan before deployment | OPS-08, OPS-14 | partly | Own images (backend, ui, stubs, agents-tls): 0 CRITICAL, 0 HIGH after fixes. `certgen`: 8 HIGH not accounted for (design review). Third-party test images (Kafka, Keycloak 26.5, Postgres, WireMock) carry open findings; these are test stack, not delivered. | Pin newer Keycloak and Kafka in the profile; scan `certgen`. | Factory run |
| 37 | SBOM for the image | OPS-26 | met | `sbom/offboarding-be.cdx.json`, `offboarding-ui.cdx.json` (CycloneDX). Not produced by a pipeline. | Move into the pipeline. | Factory run |
| 38 | Third-party licence files and compliance check (`THIRD_PARTY_LICENCES.md`, `NOTICE`, `CREDITS.pdf`) | Upstream repos; Pipeline README (build stage "generate third-party license files", Trivy licence check) | missing | SBOMs exist; no licence files. Licence compatibility with EUPL not checked. | Generate and check. | Factory run |
| 39 | Threat model; secure design before code | OWASP-05, SEC-01 | partly | `docs/threat-model.md` exists. Design review: it counts Tomcat threads as a DoS control, which is wrong. | Correct and have it reviewed. | Factory run, PSO |
| 40 | Secure defaults: no unneeded features, hardened headers, authenticated management | OWASP-06 (MUST) | missing | Design review: `/metrics` has no authentication (host port 8487), no security headers (CSP, X-Frame-Options, X-Content-Type-Options), Tomcat parsing relaxed (`rejectIllegalHeader=false`), no limit on repeated 401s. Test clock endpoint `/test/clock` exists when a flag is on. | Fix in run 6; remove the test clock from the shipped artefact. | Factory run |
| 41 | Secrets in Kubernetes Secrets or Vault (OpenBao), never in the repo or plain config | OPS-11, OPS-12 | missing | Service reads credentials from environment. Test passwords are in `docker-compose.yml` (DEVIATIONS 15). No chart, so no secret wiring. | Chart with secret references. | Factory run |
| 42 | Agent-to-agent calls: mTLS, ephemeral proof cache, OCSP check by the caller | SEC-10, SEC-15 to SEC-19 | missing | DEVIATIONS 12: no OCSP check; the Simpl HTTP client library would do it. Real stack: after revocation the gateways still accept the old certificate for about 30 s (cached OCSP), up to 5 minutes for a Tier 2 session. | Use the library; document the window. | Factory run, IAA owners |
| 43 | Authorisation at the Spring Cloud Gateway (Tier 1 RBAC, Tier 2 ABAC); clients reach the API only through the gateway | SEC-12, SEC-13, CODE-45 | missing | Marked not applicable in the stack-only build (D124, D158). The service validates the token itself as defence in depth. | Gateway route and rules (IATTR_M role on Tier 1; governance authority attribute on Tier 2). | Upstream owners (gateway, IAA) |
| 44 | OWASP Top 10 addressed; security code review; penetration test | OWASP-01 to OWASP-14; PSO R4.1.0 (security section) | partly | Design review: OWASP 2 met, 1 partly. The edition is not named in NFR14 (2021 assumed in the rule list). No pen test, no human security review. | Name the edition; PSO review. | PSO |

### 2.6 Deployment

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 45 | One Helm chart per component with SemVer version, deployment, service, service account, configmap, HPA; securityContext (drop ALL, runAsNonRoot, 1001); values overridable from the agent chart | OPS-13, OPS-15, OPS-28 to OPS-30; upstream `charts/` of `users-roles-be` | missing | Stack-only build (D124, D158): `docker-compose.yml`, no chart. 11 rules marked not applicable (SEC-12, SEC-13, CODE-45, ARCH-22, ARCH-23, OPS-17, OPS-29, API-79, API-80, ARCH-14, OPS-37). | Write the chart; remove the not-applicable list. | Factory run |
| 46 | Pod network policies, dedicated service account, deployment strategy | OPS-10, OPS-13, OPS-30 | missing | No chart. | In the chart. | Factory run |
| 47 | The component is added to the agent charts (governance authority agent chart); the Contract Manager runs on every participant agent | `cross-cutting/agents/governance-authority-agent-chart` and other agent charts; OFFB-30 and question O5 | missing | The agent charts do not list a Contract Manager (question O5, assumed). | Chart changes and roll-out per participant agent. | Upstream owners (agent charts, contract-billing) |
| 48 | Deployment by Argo CD from the pipeline; Argo CD project and Rancher access; new environments requested by an issue in `Simpl/Operations/Environment-onboarding` | devsecops.md; OPS-04 (MUST); Pipeline README (deployment stage `auto-deploy.py`) | missing | None. | Request, once there is a repo. | Barry, SC-1 DevSecOps |
| 49 | Configuration from the environment, no environment values in code | CODE-49 | met | `support/Settings.java`; settings documented in `docs/operations.md`. | None. | |

### 2.7 CI pipeline

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 50 | Use the central pipeline templates (`be.gitlab-ci.yml`, `fe.gitlab-ci.yml`, `helm.gitlab-ci.yml`) with `pipeline.variables.sh` | `Operations/pipeline/README.md` (stages: build, unit test, package, Sonar and ITB, container build, Trivy, security testing, release, deploy, integration test, PDF documents) | missing | No pipeline. `users-roles-be` has no `.gitlab-ci.yml` of its own; I did not find how the template is attached. | Attach the templates; set `SONAR_PROJECT_ID`, `ENABLE_SECURITY`, `ITB_SYSTEM_KEY` where needed. | SC-1 pipeline team, factory run |
| 51 | Guideline enforcement blocks the merge from the first pipeline version | OPS-33, OPS-35, OPS-37 (all MUST) | missing | Run 5 enforces its own checks in the factory gates, not in GitLab. | Same as row 50. | SC-1 |
| 52 | Release: Maven package, image in the GitLab registry, Helm chart in the Package Registry, GitLab release | OPS-25, OPS-27 | missing | None. | Pipeline. | SC-1 |

### 2.8 Documentation

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 53 | Installation guide (requirements, build, configuration properties, data model) | Upstream `documents/installation-guide/`; PSO R4.0 ("incomplete or missing installation guide") | partly | `docs/operations.md` and `08-documentation/operator-guide.md`. The latter is from run 1 (5 Dec 2026, 275 of 306 scenarios, DOC-CHECK lists 22 differences X1 to X22), so it is older than run 5. | Rewrite for the candidate run, check each claim against the stack. | Factory run (step 80) |
| 54 | Deployment guide, upgrade guide, user manual; release version named; no "TBD" placeholders | Upstream `documents/`; PSO R4.0 | partly | User guide and API guide exist (run 1 versions). No upgrade guide, no deployment guide. | Write them; link to release tags, not `main`. | Factory run |
| 55 | Functional and technical description and architecture documentation in the repo or Confluence | PSO R4.0 check "Architecture documentation updated"; upstream `documents/architecture` | partly | `docs/architecture.md`, 02-architecture (26 decisions). Not in the Simpl form; no Confluence description page. | Place in `documents/architecture`. | Factory run, Barry |
| 56 | API specification: OpenAPI 3.0.x by hand, YAML, EUPL licence and Simpl contact in `info`, examples, security schemes, RFC 9457 problems with `urn:problem-type:simpl:...`, kept with the CDM | API-01 to API-61 | partly | `offboarding-v1.yaml` is OpenAPI 3.0.3 with the Simpl contact and EUPL 1.2 licence. Design review for API: 16 met, 3 partly, 0 not met. Version is `1.0.0-draft`. Server URL has no apiName segment (recorded, m14). | Final version; check the 3 partly rules. | Factory run |
| 57 | CDM delivered with each API; LDM and PDM for persisting components; updated with every domain change | API-01, DATA-01 to DATA-03, DATA-26 to DATA-29 | partly | `docs/data-model.md` (D141). Design review DATA: 20 met, 7 partly. The upstream form is UML class diagrams. | Confirm form with PSO. | Factory run |
| 58 | Release notes per template (features, business capabilities, known issues, links to tags) | PSO R4.0, R4.1.0 | missing | REPORT.md and DEVIATIONS.md are not release notes. | Write the notes. | Factory run, Barry |

### 2.9 Licensing, headers and AI disclosure

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 59 | `LICENSE` with EUPL 1.2 in the repo | Upstream `LICENSE`; API-42 | missing | No `LICENSE` file in the run 5 build folders (searched to depth 4). The OpenAPI files name EUPL 1.2. | Add. | Factory run |
| 60 | Source file headers | none found | unknown | The upstream Java file I opened has no licence header. I found no rule. | Ask PSO. | PSO |
| 61 | Licences of all dependencies fit EUPL 1.2; sign-off (DCO) on commits | mail 20260610 (proposal: "license scan, DCO sign-off check"); no adopted rule found | unknown | Not checked. | Licence scan; ask PSO whether DCO applies. | PSO, factory run |
| 62 | Disclosure that code is AI-generated; ownership and responsibility for generated code | no Simpl rule found | unknown | Meeting 2 Dec 2026: SC-1 says each AI use "will be indicated", and the public code base allows AI tools (Barry). Nothing in the guidelines covers generated code. The meaning of "third party" in the contract is still open (mails of May and June 2026). | Ask DG Connect and PSO for a rule. Proposal only: a README section, the engine commit id (`1b18f5b` for run 5) and a commit trailer. | Barry, DG Connect, PSO |

### 2.10 Observability

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 63 | Machine-readable logs with timestamp, level, context, trace; central aggregation (ELK) | CODE-26 to CODE-30, CODE-50, SEC-11; logging-monitoring-reporting.md | partly | JSON logs with trace id; Q108 8 of 8 pass. The business logging specification is still being migrated (SIMPL-33642), so the target format is unknown. | See rows 23 and 63 together; ask about the business log format. | Factory run, IAA owners |
| 64 | Trace context W3C `traceparent` and `tracestate` accepted and passed | API-75 | met | `support/Tracing.java`; suite passes Q108. | None. | |
| 65 | Business monitoring events visible to the governance authority (precedent: R01, credential actions) | KB `misc/r01-dod-evidence-eval-2026-09-16.md` (PSO accepted no "covered by business logging" claim without proof) | unknown | The attempt record is logged under `offboarding`; whether it must reach the business monitoring dashboard is not decided. | Ask the monitoring and IAA owners. | Barry, upstream owners |
| 66 | Metrics endpoint | NFR (factory decision E106) | partly | Prometheus metrics on 8081, unauthenticated (row 40). | Protect it. | Factory run |

### 2.11 Accessibility, UX and i18n

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 67 | UI follows WCAG 2.1 AA, keyboard and screen reader | NFR01 (`nfr01-accessibility/README.md`) | partly | axe: in run 5 one serious violation on the participant list (`label-content-name-mismatch`). After run 5: 0 violations on the list in the real-stack smoke. UI suite 51 of 52 before the fix. | Re-run in run 6. | Factory run |
| 68 | UI follows the "established UX guidelines" | UX-01 (MUST) | unknown | The guideline document is not in the sources (rules.md gaps). 159 texts and 24 wireframes exist (05-ux-ui). | Get the UX guidelines. | PSO, Barry |
| 69 | Shared design system, micro frontend, style isolation (Shadow DOM) | Application guidelines.md (Design) | missing | Standalone Vue app with its own nginx. | See row 18. | Factory run, IAA frontend owners |
| 70 | Internationalisation | none found | unknown | UI texts are in one JSON file (`texts.json`), English. No rule found. | Ask PSO. | PSO |

### 2.12 Definition of Done and PSO validation

| # | Requirement | Source | Status today | Evidence | What is needed | Who |
|---|---|---|---|---|---|---|
| 71 | Story DoD: acceptance criteria met; story shown in sprint review; automated tests created; functional tests created and passed by the developer; refactoring suggested; backlog updated | KB mail 20260901 ("List in the DoD for User Stories", Annex TS1 2.1) | partly | Criteria: 197 of 210 pass fully. Demonstration: recorded on the full stack (screenshots, 45 smoke checks). No sprint review, no Jira backlog. | Demo to PSO and DG Connect; Jira stories. | Barry |
| 72 | Release DoD: DoD of all stories met, known bugs fixed (bug acceptance level), release notes, integration, functional, E2E and performance tests passed, no critical or high vulnerabilities, OWASP addressed, user documentation and architecture documentation updated | KB mail 20261111 (grouped by Appendix TS1); R4.0 report | partly | See rows 29 to 33, 44, 53 to 58. Open bugs: 15 failing scenarios in run 5. | Close the rows above. | Factory run, Barry |
| 73 | PSO entry criteria (checklist Confluence 131663266, minor and major release variants) and the PSO Review Cycle Process (V2.0 cited; V1.9 cited in the 11 Nov mail) | KB R4.0 report, mail 20261111; `contracts/PSO-Review-Cycle-Process-...V1.0_comments_SC11.md` (older version) | unknown | I could read only the reports, not the checklist or the V2.0 text. Known failing checks for SC-1: Jira-Git traceability, repository documentation, release notes, API tests, test reports, Sonar gate, documentation links to tags, no DAST. | Read the checklist; map each check to a row here. | Barry, PSO |
| 74 | Deployment proof: deployed on a programme environment and tested there | devsecops.md (stages, pre-prod); mail 20261111 | partly | Local full stack with R4.1 components and IAA on (49 of 49). Not on a programme environment. | After a chart and a repo exist. | SC-1 DevSecOps |
| 75 | The DoD itself may change | Mail 20261109: PSO says amending the DoD needs a Change Request and prefers clarifying handbooks; Robert's draft "DoD with PSO Material" under review | unknown | Moving target for new contributions. | Watch. | Barry |

## 3. Changes needed in other Simpl components

"Upstream has it" is checked in the clones under `~/src/gitlab` (not the obsolete `development/` tree). All answers marked "assumed" in the specs (O1 to O15) still need the owners.

| Component | Change needed | Evidence | Upstream already has it? | Owner |
|---|---|---|---|---|
| Identity Provider backend, Tier 1 (`identityprovider-tier1-v2`) | Participant life-cycle status (ACTIVE, OFFBOARDING, OFFBOARDED), `status`, `statusChangeTimestamp`, `participantRoles`, `agents` with Tier 2 FQDN and credential status; new `updateParticipantStatus` and `getParticipantStatus`; filter `statuses` on `listParticipants`; 409 `invalidState` on every credential issue or renewal for a non-active participant; CSR must carry a recordable dNSName; migration of old participants to ACTIVE | `02-architecture/openapi/identityprovider-tier1-v2-offboarding-changes.yaml` (version 2.1.0-draft, behaviour changes declared) | No. The published `Participant` and `ParticipantResponse` schemas have no status. PHASE-5-LOG: "the real IdP has no participant status (D46)", a shim stands in. | IAA owners |
| Identity Provider, `createParticipant` | An OFFBOARDED participant does not block a new participant with the same organisation name (re-onboarding) | Changes file item 13; question O7 (assumed: the 409 comes from a unique organisation name) | Unknown. Not checked in the IdP code. | IAA owners |
| Identity Provider, Tier 2 | The same 409 refusals on `storeCSRFromParticipant`, renewal request, credential change | `identityprovider-tier2-v2-offboarding-changes.yaml` | No (same reason as above) | IAA owners |
| Credential id | The build must compute the id as the real IdP does: `z` + base58btc(SHA-384 of the leaf certificate DER); the build used a different function | PHASE-5-LOG failure 4; question O8 | Yes (upstream function exists); the build is wrong | Factory run (run 6) |
| Keycloak realm and token exchange | Realm allows RFC 8693 for client `offboarding-be`; Simpl plugin claims as default scopes; a client role path for IATTR_M (D154) | PHASE-5-LOG failure 2; question O6 | Partly: the standard exchange works in the real stack once the scopes are added | IAA owners |
| Security Attributes Provider | Built-in, non-assignable attribute for the governance authority, carried in the ephemeral proof | Questions O2, OFFB-24 (assumed yes, 5 Dec 2026) | Unknown | IAA owners |
| Contract Manager | New read `active contracts` (counts of agreements not ended and negotiations in progress), behind the Tier 2 gateway, for every participant agent; negotiation query through the EDC Connector Adapter | `contractmanager-active-contracts-v1.yaml`; OFFB-30; questions O4, O5 | No. `contract-manager-be/openapi/openapi3-v1.yaml` has three paths, all `/contractOffers/...`. Full stack uses WireMock; the real service is not deployed in it (I11). Agent charts list no Contract Manager. | Contract and billing owners, agent chart teams |
| Catalogue (fc-service) | Count of active resource descriptions per issuer; refuse `addSelfDescription` and `addResource` from a non-ACTIVE issuer (409), fail closed with 503 when the status cannot be read; never make a revoked description active again | `catalogue-active-resource-descriptions-v1.yaml`; questions O3 | Partly: a revoke operation exists (`POST /self-descriptions/{id}/revoke`, used in the real stack). The count and the refusals: not found. The real count is stack-wide because the stub issuer is shared (D69). | Catalogue owners |
| Users and Roles | Disable Tier 1 users of the participant; maybe group accounts by participant in a Keycloak organisation | OFFB-10, OFFB-28, OFFB-29; question O15 (not assumed) | Disable: works in the real stack. Real service answers 406 to `Accept: application/json` on `PUT /users/{id}` (it only produces problem+json); the shim sends `*/*`. Grouping: unknown. | Users and Roles owners |
| Onboarding | Nothing new beyond re-onboarding (O7); the Onboarding API is the source of the error form (D4) | ARCHITECTURE.md | Yes (error form) | |
| Notification Service | Accept the e-mail message on topic `notifications` | E105; AsyncAPI | Unknown: the message contract was not compared with the service in `administration/notification-and-messaging` | Notification owners |
| EDC connector policy extension | Refuse a counterparty that is not ACTIVE; read the status (service token, 5-minute cache); EDC 1.1.3 cannot end or delete a contract agreement | ADR-001, OFFB-31, questions O10, O11, O14 | Unknown. The full stack configures an EDC guard (smoke), but I did not find the extension in the upstream clones. | Connector owners, IAA owners |
| Tier 1 and Tier 2 gateways, agent charts | Tier 1 route for the API with the IATTR_M rule; Tier 2 route and ABAC rule for the contract check; the new service in the governance authority agent chart | SEC-12, SEC-13; D124 | No | Gateway owners, agent chart teams |
| Identity Provider frontend (Angular) | Participant list with status and filter; the Offboard and forced-request actions (the run 5 Vue UI "stands in for" these screens) | `ui` in the build, 05-ux-ui; upstream `identity-provider-fe` has `angular.json` and jest | No | IAA frontend owners |
| Authentication Provider (OCSP cache) | Nothing to change; document that a revoked participant passes the gateways for about 30 s (up to 5 minutes for a Tier 2 session) | PHASE-5-LOG (`SimplProperties` defaults) | Yes, as existing behaviour | IAA owners |

## 4. Decisions of the experiment that differ from upstream conventions

| # | What the experiment decided or built | Upstream convention | What a contribution would change |
|---|---|---|---|
| 1 | A separate Offboarding service (AD-01). ADR-002 proposes off-boarding as an operation of the participant life cycle in the Identity Provider, publishing `ParticipantStatusChanged` (O13 open) | Participant data lives in the Identity Provider | The shape of the whole component depends on ADR-002 and the owners' answer to O13. Decide this before anything else is built for upstream. |
| 2 | One front-controller filter (`ApiGate`), own router and query parser, instead of Spring MVC and the Spring Security chain (D153 fixes the order 401, 403, 404, 405, 415, 413, 400; TRACE gives 405) | Spring MVC controllers, Spring Security, Simpl starter | Rebuild on the standard stack. D153's exact error order is probably not worth keeping. Needs a decision. |
| 3 | JDK `HttpServer` on port 8081 for health and metrics, no Actuator | Actuator | Use Actuator and protect it. |
| 4 | Spring Boot 4.2.0, Java 21, plain Spring parent | Spring Boot 4.1.2 via simpl-parent 3.3.0, Java 21 (Identity Provider main) | Fixed for run 6: decision D160 and the stack file; `check_stack.py` blocks a build that differs. |
| 5 | Logback with logstash JSON | Log4J wrapper (`log4j2` configuration) | Switch. |
| 6 | Own HTTP client, token validator, OAuth client; no `simpl-*` libraries | `simpl-http-client-core`, `simpl-spring-boot-starter`, `simpl-api-iaa` | Use the libraries (needs access). |
| 7 | Flyway and JDBC | Liquibase and JPA in `users-roles-be` | Confirm; I found no rule. |
| 8 | Package `eu.simpl.offboarding`, groupId `eu.simpl.offboarding`, flat technical packages | `eu.europa.ec.simpl`, hexagonal | Rename and regroup. |
| 9 | Decision and story ids (D, E, Q, OB-R, OFFB, AD) in code comments (51 lines in 32 of 43 main files) and in tests | Jira keys `SIMPL-nnnn` | Map to Jira keys; remove or keep a short pointer. |
| 10 | Problem types `urn:problem-type:simpl:offboarding:<type>` (form 1 of API-46). The Identity Provider changes add a second schema `D4Problem` next to the published `Problem` in the same API | Upstream IdP uses `urn:problem-type:simpl:badRequest...` (form 2 and 3) | Both forms are allowed by API-46. The mixed forms inside one IdP API need an IAA owner decision. |
| 11 | No `GET /health` on the API; OpenAPI served at `/v1/openapi.yaml` without a token; server URL without apiName segment (API-24 deviation m14) | API guidelines (SHOULD rules) | Record each as a deviation or fix. |
| 12 | Test suite in Python (behave), Gherkin outside the component | Gherkin in testing repos, Maven project | See row 30. |
| 13 | Stack-only build: Docker Compose, test CA, test passwords, WireMock neighbours; 11 platform rules not applicable | Helm chart, pipeline, gateway, Vault | Remove the not-applicable list; build the chart. |
| 14 | Standalone Vue UI | Angular Identity Provider frontend; Vue micro frontends with `@simpl/vue-components` | See section 3, last rows. |
| 15 | Provisional quality targets (99.5 percent, RTO 4 h, RPO 24 h, 1,000 participants) set by the factory (D157, Q101 to Q108) | NFR documents; no component-level targets found | Owner decision. |
| 16 | Targets mutation score 60 percent and complexity 10 (Q106) | Not Simpl rules (Simpl names 80 percent coverage only) | Keep as factory practice or drop. |

## 5. Proposed order of work

1. Settle the route and the shape (rows 1, 10; section 4 row 1): who reviews, which pipeline, and whether ADR-002 (life cycle in the Identity Provider) replaces the separate service.
2. Get the missing inputs: PSO Development Handbook v1.8, the PSO checklist and Review Cycle Process, the Simpl Maven parent and libraries, the UX guidelines, the scanner decision (rows 13, 27, 34, 68, 73).
3. Ask the IAA, Contract Manager, Catalogue and connector owners the open questions (section 3), starting with the Identity Provider status and the Contract Manager read, since E2E needs them.
4. Run 6 against the Simpl layout and stack: package names, Simpl parent and libraries, standard Spring blocks, Log4J wrapper, Spotless, Prettier, ESLint, Sonar config, interfaces (CODE-11), the OWASP-06 fixes, Helm chart, licence files, README and documents in the upstream layout, regression features.
5. Then the review step in section 6, if that path is chosen.
6. Paper work for PSO in parallel: Jira epic and stories with SIMPL keys, Xray cases, test report and release notes in the PSO format, AI disclosure text.
7. Pipeline, Argo CD project and environment request once the repository exists; a deployment on a programme environment; DAST by the PSO and end-to-end team.

## 6. Ready for a PSO code review (one possible path, not a decision)

Idea: "hand-over to PSO" means a person at PSO reads the code. This section says what makes generated code reviewable and how run 5 stands. It does not decide that this path is taken.

### 6.1 What run 5 looks like (measured 9 Dec 2026)

Tool: cloc 2.12 on `build/work/backend/src`, `ui/src`, `ui/tests`; method counts from my own script (rough; it reads method signatures at two-space indent).

| Item | Number |
|---|---|
| Backend Java, main | 43 files, about 3,600 lines in 8 packages (clients 844, service 822, web 560, domain 397, store 346, support 336, jobs 207, ops 94) plus two root files |
| Backend Java, test | 5 files, 1,364 lines |
| Java overall (cloc) | 48 files: 4,462 code, 192 comment, 459 blank lines. Comments are about 4 percent. |
| UI | 10 Vue files (1,173 code lines), 12 TypeScript files in `src` (479 code lines); UI tests 6 files, 838 lines |
| Other shipped files | OpenAPI YAML 1,281 lines, SQL 92 lines (one migration), properties 18 |
| Outside the component | Test suite: 14 Python files (5,074 code lines), 21 feature files (2,544 lines) |
| Largest classes (lines) | `OffboardingService` 378, `Store` 326, `AgentClient` 265, `ApiGate` 259, `Jobs` 207, `ForcedRequests` 161, `Inputs` 160, `IdentityProviderClient` 137 |
| Largest UI files | `OffboardingDialog.vue` 530, `ParticipantList.vue` 213, `ParticipantDetail.vue` 206, `api.ts` 180 |
| Methods | 198 found; 1 over 50 lines (`Settings` constructor, 51); 8 over 30 lines (for example `Participant.parse`, `Jobs.recover`, `CheckRunner.run`, `Inputs.decode`, `Inputs.reason`, 31 to 32 lines) |
| Traceability | `TRACEABILITY.md` (481 lines) maps all 210 live criteria to a code location; 51 comment lines with requirement or decision ids in 32 of 43 main files |
| Design review (153 review rules) | MUST: 29 met, 20 partly, 1 not met, 2 not applicable. CODE prefix: 9 met, 11 partly, 4 not met, 1 not applicable |

### 6.2 What makes generated code reviewable

| Property | Run 5 today | Gap |
|---|---|---|
| Size per module | Small: no class over 400 lines; backend about 3,600 main lines plus UI about 1,650 | Fine for a person to read. The 530-line dialog is the largest single unit. |
| Readability | Names are plain; methods are short (see counts). Hand-written router, parser and OAuth client are unusual and take more time than library calls | Replace by library use (rows 13, 14); then the code to read gets smaller |
| Comments | About 4 percent; many comment lines are decision ids | Short comment per class saying what it is for and which rule it enforces; ids mapped to Jira keys |
| Consistency with Simpl coding guidelines | No formatter, no linter, no static analysis, no interfaces (CODE-11), other logging and exception base | Rows 19 to 25 |
| Traceability from code to requirement and decision | Strong for criteria (TRACEABILITY.md, 100 percent of live criteria). Ids are factory ids (OFFB, D, E, Q), not Jira keys. 148 criteria are retired by decisions and appear only as retired | Add a mapping table from factory ids to Jira keys; list the decisions a reviewer must know (91 decisions in the gate) as a short glossary |
| Review guide | None. REPORT.md, design-review.md, DEVIATIONS.md, QUALITY.md, REUSE.md exist; they are long and written for the factory | A two-page guide: what the component does, package map, where each rule lives, the 17 deviations, what is simulated, how to run the tests, what is not covered, what was generated and how |
| Known defects visible | Design review lists them; DEVIATIONS lists 17; 70c found 9 unrecorded departures | Close or record each before the review |

### 6.3 Freezing the reviewed build

If this path is taken, the reviewed build must become a frozen baseline:

- The reviewed commit or tag in the Simpl repository is the baseline. PSO's review applies to exactly that code.
- After that, every change goes in as a merge request against that repository, reviewed like any other change. The code is not regenerated over it. A regeneration would throw the review away.
- This conflicts with the factory principle that code is disposable and the specs and tests are the product. After the freeze the code in the Simpl repository and the specs in the factory can drift. A rule is needed for how a merge request fixes both, or the factory regenerates only in a separate branch and the diff is reviewed.
- Run 6 is the natural candidate for the review, because it carries the regression features; reviewing run 5 would mean reviewing code that is already known to be replaced.
- Alternative paths not examined here: PSO reviews specs and tests only; or the component stays outside the Simpl-Open source base.
