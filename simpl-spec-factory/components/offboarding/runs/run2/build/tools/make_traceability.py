"""Writes TRACEABILITY.md: one row per acceptance criterion of the built stories, with where it is implemented
and which of the build's own checks exercise it. Run from work/: python3 tools/make_traceability.py"""
import re

STORIES = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 18, 19, 20, 25, 26, 27]
CODE = {
    1: "OffboardingService.offboard/execute, ChangeSteps, Neighbours",
    2: "SecurityConfig (resource server, realm role IATTR_M), ProblemWriter",
    3: "OffboardingController.reason, Filters.RequestGuard, OffboardingService.ensureOffboardable, EmailRenderer",
    4: "OffboardingStore.tryLock/releaseLock, attempt_end_one_completion index, Jobs.recover",
    5: "CheckEvaluator.selectAgents/contractOutcome, AgentClient (address and binding checks, breaker)",
    6: "CheckEvaluator.resource*, Neighbours.activeResourceDescriptions, BodyRules",
    7: "OffboardingService.runChecks (30 s deadline), Calls.withRetry, AgentClient breaker",
    8: "CheckEvaluator, Views.attempt (checks with activeCount)",
    9: "OffboardingService (repeat after passed checks), ChangeSteps, Jobs.recover",
    10: "ChangeSteps (tier1Users, getUser, putUser with X-Simpl-Operator-Id)",
    11: "OffboardingStore (insert-only entries), Views, AttemptLog, Filters.AccessLog, GET offboardings/{id}",
    12: "EmailRenderer, OffboardingStore outbox, OutboxRelay (Kafka notifications)",
    18: "ui: ParticipantList.vue, ParticipantDetail.vue, OffboardDialog.vue (D1.1 to D1.3)",
    19: "ui: OffboardDialog.vue (D1.4 to D1.8), lib/problems.ts",
    20: "ui: ParticipantList.vue (status column, filter, pager), CredentialActions.vue",
    25: "ForcedRequests.create/list/cancel, ExpiryCalculator, Jobs.expire",
    26: "OffboardingService.confirmForced, ForcedRequests.pendingForConfirmation",
    27: "ui: OffboardDialog.vue (D2.1 to D2.5, D1.8), ParticipantDetail.vue",
}
STORY_TESTS = {
    1: "OffboardingApiTest.completedAttemptDisablesAccountsAndQueuesMail; smoke.sh",
    2: "OffboardingApiTest.refusalsFollowTheOrderOfD5; smoke.sh (401, 403)",
    3: "OffboardingApiTest.refusalsFollowTheOrderOfD5, offboardedParticipantIsInvalidState",
    4: "OffboardingApiTest.recoveryClosesAnOpenAttemptFromTheStatus",
    5: "DomainTest.selectsDistinctValidAgentsUpToTheLimit, contractOutcomes; OffboardingApiTest.agentAddressesAreCheckedBeforeAnyCall; DomainTest.credentialIdIsBase58Sha256Multihash",
    6: "DomainTest.resourceRulesAndStops; ClientRulesTest.neighbourBodiesAreCheckedStrictly",
    7: "ClientRulesTest.retriesOnlyTransientOutcomesWithTheDecidedWaits; OffboardingApiTest.stoppedThenForcedWithFourEyes",
    8: "DomainTest.contractOutcomes, resourceRulesAndStops",
    9: "OffboardingApiTest.failedRevocationInterruptsAndSkipsAccounts",
    10: "OffboardingApiTest.completedAttemptDisablesAccountsAndQueuesMail, failedAccountInterrupts",
    11: "OffboardingApiTest.attemptEntriesAreInsertOnly, completedAttemptDisablesAccountsAndQueuesMail",
    12: "DomainTest.emailHasEnglishDateAndCleanedValues; OffboardingApiTest.participantWithoutAddressGetsNoAddress",
    18: "ui/e2e/offboard.e2e.mjs",
    19: "ui/tests/problems.test.ts (one test per problem type); ui/e2e/offboard.e2e.mjs",
    20: "ui/e2e/offboard.e2e.mjs (read-only view)",
    25: "OffboardingApiTest.stoppedThenForcedWithFourEyes, cancelledRequestCannotBeCancelledTwice; DomainTest expiry tests",
    26: "OffboardingApiTest.stoppedThenForcedWithFourEyes",
    27: "ui/tests/problems.test.ts (forced problem texts)",
}
AC_TESTS = {
    (25, 22): "DomainTest.saturdayRequestCountsFromMonday",
    (25, 23): "DomainTest.fridayRequestKeepsLocalTimeAcrossSummerTimeEnd",
    (12, 10): "DomainTest.emailHasEnglishDateAndCleanedValues",
    (12, 12): "DomainTest.emailHasEnglishDateAndCleanedValues",
}

rows = []
for s in STORIES:
    text = open(f"../input/specs/stories/OFFB-{s}.md", encoding="utf-8").read()
    parts = re.split(r"^\*\*AC(\d+)\*\*", text, flags=re.M)
    for i in range(1, len(parts), 2):
        n = int(parts[i])
        body = parts[i + 1]
        label = re.match(r"\s*\(([^)]*)\)", body)
        then = re.search(r"\*\*Then\*\*\s*(.+)", body)
        summary = (then.group(1) if then else "").replace("\\", "").replace("|", "/").strip()
        summary = (summary[:110] + "...") if len(summary) > 110 else summary
        inside = bool(re.search(r"not verifiable black box|own tests|service's own", body, re.I))
        tests = AC_TESTS.get((s, n)) or STORY_TESTS.get(s, "")
        rows.append(f"| OFFB-{s} | AC{n} | {label.group(1) if label else ''} | {summary} | {CODE[s]} | {tests}"
                    f"{' (inside criterion)' if inside else ''} |")

with open("TRACEABILITY.md", "w", encoding="utf-8") as f:
    f.write("# Traceability\n\n")
    f.write("One row per acceptance criterion of the built stories (OFFB-1 to OFFB-12, OFFB-18 to OFFB-20, OFFB-25 to "
            "OFFB-27). 'Implemented in' names the main code. 'Own checks' names this build's own tests that exercise "
            "the story; they are story-level unless a criterion is named, so a listed test does not prove every "
            "criterion of the row. The black-box acceptance suite is separate and was not read. 'inside criterion' marks "
            "a criterion whose text points at the service's own tests. Generated by tools/make_traceability.py.\n\n")
    f.write(f"Criteria listed: {len(rows)}.\n\n")
    f.write("| Story | Criterion | Label | Then (start) | Implemented in | Own checks |\n|---|---|---|---|---|---|\n")
    f.write("\n".join(rows) + "\n")
print(len(rows))
