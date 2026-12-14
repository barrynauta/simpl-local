# Operator patch, 12 Dec 2026 (after the fix round)

Run 8 stopped at the load step. Barry asked to fix the problems by hand; no further agent ran.
The verdict of this run is therefore factory plus operator, not factory alone.

| Where | What | Source | Kind | Taken over by |
|---|---|---|---|---|
| offboarding-be application.yaml, AgentContractClientTest | agent path `/contract/v1/activeContractSummary` (was `/v1/...`) | D108, contractmanager-active-contracts-v1.yaml | code | engine ff28512 (interface table, outbound check) |
| stack/agents/mappings/default-summary.json | 0 contracts only for agent-default.example on the right path (was a catch-all for every host on `/v1`, which hid the path error) | E112, D108 | stub | engine ff28512 (stub lint) |
| web/CorrelationFilter, log4j2 template | access line has member `http` (method, path, status, durationMs, userId); user id kept on the request before the security context is cleared | D127, OFFB-11 AC4 | code | none |
| web/ProblemWriter | 401 and 403 refusals counted under their route's operation, not "unknown" | D144 | code | none |
| web/RequestGateFilter | query parameter without a name is 400; multipart Content-Type without boundary is 400 | D143, REG-004 | code | none |
| domain/CheckEvaluator, DomainRulesTest | an agent not asked or not answering makes ACTIVE_CONTRACTS NOT_POSSIBLE without count, also when another agent reports contracts (overrides the code writer's A-CW1) | C3, OFFB-7 AC3 | code | none |
| service/OffboardingService | confirm of a forced request refuses P in OFFBOARDING with 409 invalidState | OFFB-26 AC7 | code | none |
| stack/postgres (init.sql, 10-roles.sh, compose) | init.sql creates the database (owner offboarding_owner) so the restore scenario can replay it | E122 (same layout as run 7) | stack | none |
| stack/stubs/extension/StubState.java | credentials changed into a status are added to the last page only, never twice, never beyond pageSize | IdP paging contract | stub | none |
| stack/stubs/extension/StubState.java (second) | a credential id listed by more than one participant (the load test shares one) is never refused with 409 "already revoked"; with 8 seeding threads the owner switch made a second revoke fail | load step, race in the stub only | stub | none |
| tests/work/features/31_store_down.feature; held-out DEP-11 (740d661) | 'reading an attempt with the store down' reads an attempt of an existing participant: an unknown participant is 404 before the store is read (A29, D5 order, the writer's A-CW2). Barry chose the spec order over run 7's store-only read, 13 Dec 2026; owner question: say in OFFB-11 AC10 that P exists (test bug, suite resealed) | OFFB-11 AC10, A29 | test | none |
| tests/work/features/25_forced_request.feature | 'a request while an attempt runs' looks only at calls from the start of the background attempt; its setup attempt had already called agent a, so the request could come before the lock (test bug, suite resealed) | OFFB-25 AC5 | test | none |
| offboarding-be charts/, documents/, openapi/, NOTICE, sonar-project.properties, pipeline.variables.sh | standard repository files added, adapted from run 7 to run 8's variable names; JDBC instead of JPA recorded as D162 | technology stack, D160, D162 | code | engine 1d7edb2 (stack check before the fix round) |

Backend unit tests pass after the patch. The suite was not changed (seal intact).

Kind and Taken over by added 13 Dec 2026 (read by operator_fixes.py and the acceptance report). Taken over: the factory now catches or prevents the fix; none: the next run may need it again.
