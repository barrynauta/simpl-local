# Deviations

Each item is a place where the build differs from the technology stack, the decisions or the specs, and why.

| # | Deviation | Why | Impact |
|---|---|---|---|
| 1 | Mutation testing was not run. | Out of time and budget for this run. | Test strength is shown by line coverage and the stack checks only. |
| 2 | Backend unit coverage is 33.6 % of lines (domain 83 %, client 72 %, web 58 %). The service, store, jobs and config packages are covered only by the stack runs: smoke, the forced flow, the API checks and 4500 fuzz requests. | Postgres is not reachable from the host in the build profile, and Testcontainers is not in the stack. | The 80 % target is not met for backend unit tests. The UI has 89 % line coverage. |
| 3 | The circuit breaker is own code (`client/CircuitBreakers`): 5 consecutive failures, 60 s open. | The technology stack has no resilience library. | Small and covered by a unit test. |
| 4 | `spring-boot-starter-data-jpa` is on the classpath (via the Simpl starter), but persistence uses `JdbcClient`. | The schema needs grants, partial unique indexes, `SKIP LOCKED` and a `SECURITY DEFINER` function. Plain SQL is clearer than JPA mappings for this. | None at run time. |
| 5 | The backend jar is built on the host by `stack.sh up` (`./mvnw package`) and copied into the image. | The Simpl artifacts (simpl-parent 3.3.0 and others) are only in the local `~/.m2`, not in a reachable repository. | A CI build needs access to the Simpl Maven repository. |
| 6 | Maven runs with `MAVEN_OPTS=-Daether.enhancedLocalRepository.trackingFilename=_none_`. | Without it, Maven rejects the locally installed Simpl artifacts because of their remote tracking file. Writing `.mvn/maven.config` was not allowed. | `stack.sh` sets the flag itself. |
| 7 | `simpl-api-iaa` is used with two exclusions (`openapi-generator`, `simpl-maven-plugin`). | Both are build tooling that it leaks at compile scope. They added 75 libraries, extra SLF4J providers and scan findings. | Smaller jar; no behaviour change. |
| 8 | The Simpl starter's `AuthServiceAutoConfiguration` is excluded. | It needs a `StringCodec` bean that this service has no use for. Token checks use the Spring resource server. | None. |
| 9 | UI: `remoteEntry.js` is a hand-written ES-module federation container, not a webpack federation build. | The eUI 21 tool chain uses the esbuild builder, so webpack module federation is not available. | A host shell must load it as an ES module. |
| 10 | UI: `@angular/build` is declared explicitly, the "Renew" label is a literal, the review dialog calls `getOffboarding`, and after a 400 the focus returns to the reason field only when the detail mentions "reason". | Details of the UI build. | Small. |
| 11 | Keycloak runs in `start-dev` mode in the test stack. | Test stack only. | Not for production. |
| 12 | Tomcat `allowTrace` is on and the Spring Security firewall allows any HTTP method. | Needed so TRACE and unknown methods reach the route table and get the declared 405 with `Allow` (D153), not a container 405 or a 400. The strict path checks of the firewall stay on. | Every undeclared method gets 405 with `Allow`. |
| 13 | On operations without a request body, the gate hides any `Content-Type` header from Spring MVC. | Spring rejected `Content-Type: */*` with a 500 while writing the answer. The body of those operations is ignored anyway. | No 5xx under fuzzing. |
| 14 | Kafka, Keycloak and Postgres images in the test stack keep known CVEs. | See SECURITY-SCAN.md. They are third-party test-stack images, not part of the delivered component. | Test stack only. |
