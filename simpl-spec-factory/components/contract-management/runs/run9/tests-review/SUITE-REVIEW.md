# Suite review

**Sun 20 Dec 2026, 17:37:19 CET.**

## In short

- **Reviewed:** 213 scenarios (outlines counted once, about 440 cases), the step library, fixtures, `COVERAGE.md`, `README.md` and the load test.
- **Findings:** 22 in total: 2 blockers, 11 major, 9 minor.
- **By kind** (main kind per finding): misreading 1, under-assertion 9, gap 8, fragile 3, traceability 1.
- **Over-assertion:** I found none worth reporting.
- **Regressions:** the input has no `regressions/` folder, so there is nothing to check.
- **Not done:** `behave` is not installed here, so there was no dry run. A script of my own matched every feature step to a step definition. It found no undefined step and no real ambiguity.

## Findings

| id | severity | kind | scenario | decision or criterion | what is wrong | what it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | Misreading (decisions conflict) | `provider_validation.feature:32` "A business check fails" (integrity rows); `:79` "The first failing check..." (first row) | D66 against D16, D17, D38, SIMPL-19933/AC3 | D66 is later, approved and says it refines D17: a different claim makes validation FAILED with TECHNICAL_VALIDATION_ERROR. The suite expects REJECTED with PAYLOAD_INTEGRITY_MISMATCH and TERMINATED. A build that follows D66 fails these rows. `COVERAGE.md` notes the conflict. | Until the owner answers (question 1), accept either outcome for these rows. In both cases assert no `providerSignatureDate` and no USAGE_CONTRACT_SIGNED. |
| SR-02 | blocker | Under-assertion | `provider_signing.feature:67` "The signed usage contract is stored and retrievable"; `consumer_validation.feature:30` "The Consumer side serves the signed usage contract" | D10, D19, SIMPL-19938/AC1.2, SIMPL-19927/AC1 | The step checks only `contractNegotiationId`, `issuer` and `proof`. A build that returns the Consumer's VC instead of the Provider's passes on both sides. | Provider side: `credentialSubject.contractAgreementId` equals the record's id (the Consumer's VC has none), and the file equals the VC in USAGE_CONTRACT_SIGNED. Consumer side: the VC `id` equals the submitted Provider VC (`c.vc_id`). |
| SR-03 | major | Under-assertion | `provider_validation.feature:4` "A valid offer is accepted, signed and waits for the Consumer" | D18, SIMPL-19934/AC1 | "The Signer Service was called" matches any path containing `/signatures`. The validation call `/signatures/validation` satisfies it, so the step passes when nothing is signed. | Require a POST whose path ends in `/signatures`, separate from the validation call. |
| SR-04 | major | Gap | `decision.feature:4` "The Contract Manager signs after the accept"; `provider_validation.feature:193` "The Provider signs only its own claims" | D14, D17, D18, D39, D66 | No scenario checks the content of the Consumer's VC. For the Provider VC only "no extra claim", `contractNegotiationId` and `contractAgreementId` are checked. A VC with a wrong or missing `offerHash`, `assetId`, `providerId` or `consumerId` passes. | Compare every D17 claim with the record in the `credential` of USAGE_CONTRACT_OFFER_SIGNED and in USAGE_CONTRACT_SIGNED. |
| SR-05 | major | Gap | `provider_signing.feature:16` "A confirmation before the Provider signed" | D40 | Only a CREATED record is tried. The D40 guard is FINALIZING without `providerSignatureDate`. A build that activates an unsigned FINALIZING record passes. | Make Provider signing fail (wallet FAIL_500), send PATCH status FINALIZED, expect 409 and lifecycle PENDING. |
| SR-06 | major | Gap | `decision.feature:140` "A second accept while the first one runs" | D42 | Only accept during accept is tested. D42 also says a reject during a running accept answers 409. That is the race D42 exists for. | Add a row: PATCH reject while the accept hangs. Expect 409 and no `/signed/{id}/false`. |
| SR-07 | major | Gap | `notification.feature` (no scenario) | D20 | "Only a Provider-side REJECTED sends a notification" is not tested for a Consumer-side rejection or for a 409 duplicate. A build that emails on a Consumer-side rejection passes. | Reject on the Consumer side, with the directory set for that consumerId, and assert nothing on the topic. |
| SR-08 | major | Under-assertion | `overview.feature:19` "A single filter finds the usage contract"; `:34` "Filters are combined with AND" | D21, SIMPL-30959/AC1 | No scenario shows that `processStatus` excludes anything. A build that ignores this filter passes. | Query `contractNegotiationId={cn}&processStatus=ACCEPTED` on a NONE record and expect an empty list. |
| SR-09 | major | Gap | `overview.feature:151` to the end of the agreements search scenarios | D46, D57 | Only `assetId` filtering and invalid queries are tested. Paging, `page`/`size` values, sorting by `contractAgreementId`, the other filters and AND are not. A build without paging or sorting passes. | Store three active records for one unique consumerId. Page with size 2, check `totalItems`, ascending order, and a two-field filter that excludes. |
| SR-10 | major | Gap | `lifecycle.feature:87` "A technical failure changes nothing and a repeat converges" | D43 | Version 5 and "same id on repeat" are checked. That the id depends on the record version is not. A build that hashes only negotiation and action passes, and the counter-party would ignore a second SUSPEND. | SUSPEND, REACTIVATE, SUSPEND: the two SUSPEND messageIds differ. |
| SR-11 | major | Gap | `consent.feature:4`, `:20` | D23, D21 | No Consumer-side case. A build that shows `consentAssertion` and UPDATE_CONSENT to a Consumer passes. | Consumer-side active record with an assertion set in the stub: no `consentAssertion`, no UPDATE_CONSENT. |
| SR-12 | major | Fragile | `provider_signing.feature:129` "A wallet failure names the storage problem" (FULL and CORRUPTED rows) | D64, API-X05, D19 | If a build puts the first automatic signing try on the request breaker, the previous row leaves that breaker half-open. This try is then the trial, fails and reopens it. The `issue` call that follows at once gets the "unavailable" text. D64 names only the retries as background, so that build is defensible. | Wait out the breaker (6 s) after the automatic try and before `issue`, or ask question 3 first. |
| SR-13 | major | Fragile | `provider_signing.feature:143` "The signing is retried 3 times and issue can sign later"; `existence_check.feature:119` "A failing connector notification..." | D41, D64, E9 | The record dies after 30 s. The steps can wait up to 22 s or 25 s, then 6 s more. With breaker waits, the later `issue` (201) or INITIATED check can meet a TERMINATED record. `COVERAGE.md` admits this for the first one. | Clear the breaker before the scenario and shorten the fixed sleeps. Existence check: assert INITIATED right after the 200, before counting tries. |
| SR-14 | minor | Fragile | `load/locustfile.py:37` (seed) | Q1, Q2, E9 | Up to 10,000 seeded CREATED records time out 30 s after creation. The mass termination and its notifications run during measurement and can distort p95. The UI offer list is measured over few offers. | Seed records that do not expire (terminate them in the seed), and state the offer count in the report. |
| SR-15 | minor | Under-assertion | `security_errors.feature:157` "Health needs no credentials and shows no details" | D52 | A list of group names is accepted. D52 asks for the status of the liveness and readiness groups. | Read each group's status (or `/health/liveness` and `/health/readiness` if the owners allow those paths). |
| SR-16 | minor | Gap | none | D31, D30, D12, D2 | No test for the id limit (128), the name limit (256) or control characters in names. `providerId` format is never tried on create. | Add 400 rows for a 129-character negotiation id, a 257-character name, a name with a control character and a bad `providerId`. |
| SR-17 | minor | Under-assertion | `notification.feature:4`; `security_errors.feature:152` | E7, D20 | `ce_correlationid` is only checked as non-empty. A generated correlation id is not checked to be a UUID. | Send an id on PUT /verifications and compare it with `ce_correlationid`. Parse the generated id as a UUID. |
| SR-18 | minor | Traceability | `provider_signing.feature:4`; `consumer_validation.feature` "A signed usage contract before the Consumer accepted"; the 404 and JSON array verification scenarios | SIMPL-19938/AC1.2, SIMPL-21948/AC10, SIMPL-19933/AC10 | Tags name criteria the scenarios do not check: storage and retrieval, and the asynchronous model. | Replace with the decision tags only (D40, D16). |
| SR-19 | minor | Under-assertion | `documents.feature:4` "A supported document is stored and described"; invalid and store-down cases | D25, D33, SIMPL-28846/AC2, AC3, AC5 | "Stored" and "not stored" are never proven. A build that keeps no object passes. | Check the MinIO bucket (port 8597) if test credentials are added. Otherwise list this as not tested in `COVERAGE.md`. |
| SR-20 | minor | Gap | none | D55, D53 | An input date with another offset is never sent. A valid `issue` body is never sent on a ready record. | Send `occurredAt` with `+02:00` and expect 200. Call `issue` with a valid but different body and check that the VC comes from the stored record. |
| SR-21 | minor | Gap | none (the D64 tags cover only the "unavailable" answer) | D64(1), API-X05 | Separate request and background breakers are never checked. The 6 s cleanup wait hides a shared breaker. | Fail connector notifications until that breaker opens, set OK, then accept at once and expect 200. |
| SR-22 | minor | Under-assertion | `security_errors.feature:4`; `decision.feature:164` "A user without the right cannot decide" | D50, D14 | The UI backend key is never refused on issue, status update, search or verification. A reader or no-role user is only tried with ACCEPTED, not REJECTED. | Add those rows. |

## Questions for the decisions

1. **D66 against D16, D17, D38 and SIMPL-19933/AC3:** when a claim differs from the Provider's record, is the result REJECTED with PAYLOAD_INTEGRITY_MISMATCH, or FAILED with TECHNICAL_VALIDATION_ERROR?
2. **D60 against D63:** does an unknown path such as `/nothing/here` answer 404 (D60, API-X01) or 405 ("a path without any live operation", D63)? The suite expects 404.
3. **D64:** is the first automatic Provider signing try (not a retry) on the request breaker or the background one? What is the minimum number of calls before a breaker opens?
4. **D18 and D41:** what does POST `.../issue` answer while the automatic signing retries are still running? The suite calls it in that window and expects 500 while the wallet fails.
5. **D6 and D12:** the Consumer-side record gets no `contractDefinitionId`. Should PATCH `.../status` there answer 409 for any definition id, or may it answer 404? The suite expects 409.

## Answers of the test writer (45b)

**Sun 20 Dec 2026, 17:41:54 CET.**

SR-01: fixed. The claim mismatch rows are now their own outline, which accepts REJECTED/PAYLOAD_INTEGRITY_MISMATCH (D16, D17, D38) or FAILED/TECHNICAL_VALIDATION_ERROR (D66). Both require no `providerSignatureDate` and no USAGE_CONTRACT_SIGNED.
SR-02: fixed. The file must now be the Provider's VC on the Provider side, and the submitted Provider VC on the Consumer side.
SR-03: fixed. The call path must end in `/signatures`, so the validation call no longer counts.
SR-04: fixed. The D17 claims of both VCs are compared with the record.
SR-05: fixed. New scenario: confirming a FINALIZING record that is not yet signed gives 409.
SR-06: fixed. A reject during a running accept is now a second row.
SR-07: fixed. New scenarios for a Consumer-side rejection and a refused duplicate.
SR-08: fixed. `processStatus=ACCEPTED` on a NONE record gives an empty list.
SR-09: fixed. New scenario for paging, sort order, the other filters and AND.
SR-10: fixed. SUSPEND, REACTIVATE, SUSPEND must give different messageIds.
SR-11: fixed. New Consumer-side consent scenario.
SR-12: fixed. The suite waits out the breaker before `issue`.
SR-13: fixed. A successful call now precedes the fault, the fixed sleep before `issue` is gone, and INITIATED is checked before counting tries. The timing margin against the 30 s timeout is still small in the worst case.
SR-14: fixed. Seeded records are terminated, and the report states the seeded offer count.
SR-15: fixed in part. Group status is checked only where the answer carries it, because D52 fixes no JSON shape and E1 names only `GET /health`.
SR-16: fixed. Added rows for long ids, long names, control characters and a bad `providerId`.
SR-17: fixed. Both correlation id checks are added.
SR-18: fixed. The unrelated criterion tags are removed.
SR-19: not tested, and now listed in `COVERAGE.md`. The build profile gives no MinIO test credentials.
SR-20: fixed. Added an offset date and a valid but different `issue` body.
SR-21: fixed. New scenario for separate request and background breakers (D64).
SR-22: fixed. Added the missing API key and REJECTED rows.

**Dry run:** 458 scenarios, no undefined or ambiguous steps. 452 are in `api`; the other 6 are `@store-down` or `@wip`. As before, behave marks 6 features "failed" although every scenario is only "untested". One step definition is unused. The step library, fixtures and load test compile, and Locust loads the test. Nothing ran against a live system.
