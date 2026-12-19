# Suite review

**Sat 19 Dec 2026, 16:25:34 CET.**

## In short

- **Reviewed:** 202 scenarios and outlines (493 cases with example rows, 5 `@wip`) and the load test.
- **Not run:** `behave` is not installed here, so I did no dry run.
- **Findings:** 27: 5 blockers, 12 major, 10 minor.
- **By kind:** over-assertion 3, under-assertion 13, gap 5, proof that cannot work 1, fragile 3, traceability 2, misreading 0.
- **Regressions:** `input/regressions/REGRESSIONS.md` does not exist, so check 8 could not be applied. `COVERAGE.md` also says there is no register.
- **Severity rule used:** "blocker" for an under-assertion means the scenario does not test its own named point. A missed point of a decision is "major".

## Findings

| id | severity | kind | scenario | decision or criterion | what is wrong | what it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | over-assertion | `existence_check.feature:103`, An invalid contract negotiation id in the path gives 400 | D29, D60, D61 | The POST sends no body and no `Content-Type`. The order of checks puts 415 before path validation, so a correct build can answer 415. | Send a valid JSON body with `Content-Type: application/json` to the bad path, then expect 400. |
| SR-02 | blocker | over-assertion | `offer_creation.feature:93`, An invalid contract definition id in the path gives 400 | D29, D60, D61 | Same fault as SR-01. | Send a valid create body to the bad path, then expect 400. |
| SR-03 | blocker | over-assertion | `security.feature:260`, Health is public, shows no details and sends no CORS headers | D52 | The body may hold only `status` and `groups`, with both group names in `groups`. D52 speaks of "the status of the liveness and readiness groups". The published schema also has `components`. A build that shows each group's status there, without details, fails. | Check 200, `status: UP`, and no `details`, `db`, `diskSpace` or `ssl` anywhere. Accept either shape for the groups. |
| SR-04 | blocker | under-assertion | `security.feature:134`, A method that is not declared is answered before the Accept header | D60 | The request sends `Accept: */*`. Nothing competes with the 405, so a build that answers 406 first passes. | Send DELETE with `Accept: application/xml`, expect 405. |
| SR-05 | blocker | proof cannot work | `offer_creation.feature:113`, A terminated usage contract cannot get an offer | D12, D6 | The second create reuses the same `contractAgreementId`. That alone gives 409. A build that accepts create on a TERMINATED record passes. | Use a new agreement id. Also cover a record terminated by the existence check, and a "past CREATED" record with a new agreement id. |
| SR-06 | major | fragile | `notification.feature:4`, A rejected validation publishes an email notification | D20, E6 | The step "participant directory was asked" matches the literal id `did:web:...` in the recorded path or entry. Common HTTP clients can send the colons as `%3A`. It then fails unless the stub records the decoded path. | URL-decode the recorded path before matching. |
| SR-07 | major | under-assertion | `existence_check.feature:24` and `:43`; `provider_validation.feature:168` and `:181` | D11, D47 | The second negotiation always shares both Consumer and resource. All other records differ in both. A build that matches on only `consumerId` or only `assetId` passes. | Add: same Consumer with another asset, and same asset with another Consumer. Expect `activeContractFound: false` and validation SUCCESS. |
| SR-08 | major | under-assertion | `existence_check.feature:24`, An active usage contract stops the establishment; `:66`, optional fields | D11, D13 | The found case does not check `contractDefinitionId`, or `contractAgreementId` in the notification. The optional fields are "extra filters", but only a 200 on an empty match is checked. | Check both ids and the payload id. Add a non-matching filter that gives `false`. |
| SR-09 | major | under-assertion | `accept_reject.feature:55`, Reject signs nothing and tells the connector | D14, D54, D3 | For the UI path, neither the 200 body nor the UI copy status is checked. No scenario anywhere proves the copy becomes REJECTED. | Check the body `{contractNegotiationId, status: REJECTED}` and that the UI backend shows REJECTED. |
| SR-10 | major | under-assertion | `accept_reject.feature:103`, technical error; `:193`, wallet failure during accept | D14, D33 | A build that calls `/signed/{id}/true` before signing and storage succeed passes. | For vc-issuer, signer and wallet failures, check that the connector gets no signed "true" and no `USAGE_CONTRACT_OFFER_SIGNED`. |
| SR-11 | major | gap | `provider_signing.feature:50`, A status change that the state forbids gives 409 | D40 | The key guard is missing: FINALIZED on a FINALIZING record without `providerSignatureDate` must give 409. | Add that row (for example after a FAILED validation, or a failed signing). |
| SR-12 | major | under-assertion | `consumer_validation.feature:28`, A failing business check rejects the signed usage contract | D10(c), D19, D40 | A build that stores the Provider VC in the wallet before or despite rejection passes. So does one that sends `USAGE_CONTRACT_CONFIRMED`. | Check that the wallet has no record with this VC id and that no CONFIRMED notification is sent. |
| SR-13 | major | under-assertion | `overview.feature:28` and `:54`, filters | D21, SIMPL-30959/AC1 | `processStatus` is only used with values that match, next to an exact id. A build that ignores this filter passes. | Add the id plus `processStatus=ACCEPTED` on an offered record, expect an empty list. |
| SR-14 | major | under-assertion | `overview.feature:4`, The overview shows each usage contract with the listed fields | SIMPL-30959/AC1, D21 | `expirationDate` is checked on the details only. A list without it passes. | Check `expirationDate` on the list item. |
| SR-15 | major | under-assertion | `billing_reads.feature:4`, The agreement search finds active usage contracts | D46 | Every example includes `consumerId`, which alone finds the record. A build that ignores `assetId`, `providerId` or `contractDefinitionId` passes. | Add the matching `consumerId` with one wrong value per other filter, expect nothing. |
| SR-16 | major | gap | `notification.feature`; natural place `provider_validation.feature:132` | D20 | "FAILED does not notify" has no scenario. | On a FAILED Provider validation, check that no email is published. |
| SR-17 | major | under-assertion | `provider_signing.feature:16`, The signed usage contract is stored in the wallet | D10(b), D19 | Any wallet record naming the negotiation passes, also the Consumer's VC. The file is checked, the stored credential is not. | Check that the wallet record holds `contractAgreementId` and the same VC as `GET .../file`. |
| SR-18 | minor | under-assertion | `billing_reads.feature:30`, paged and sorted; `overview.feature:67` | D46, D21, D31 | Billing paging is only tried with size 100, so ignoring `size` passes. No list is read at page 1. | With two active records, read `size=1` for page 0 and page 1. |
| SR-19 | minor | gap | `provider_validation.feature:15`, within the clock skew | D17, E5 | Only `validFrom` is tried inside the skew. The outside case is 1 hour away, so the 60 s limit is not bounded. | Add `validUntil` 30 s ago (passes) and `validFrom` in 120 s (rejected). |
| SR-20 | minor | gap | `consumer_offer.feature:47`, `:65`, `:116` | D30, D31, D12 | The UI backend's HTML allow list and 1 MiB limit are never tried. Refused offers on the Contract Manager are not checked for a leftover UI copy. | Send bad HTML and an oversize text to the UI backend. Check that the UI backend has no offer. |
| SR-21 | minor | gap | `consent.feature` | D23, D21 | No Consumer-side record with an assertion set. A build that shows it there passes. | Expect no `consentAssertion` and no `UPDATE_CONSENT` on the Consumer side. |
| SR-22 | minor | under-assertion | `security.feature:180`, Accept header gives 406 | D27 | Only the status is checked. | Also check the `notAcceptable` problem body. |
| SR-23 | minor | under-assertion | `security.feature:234`, A problem is complete; `existence_check.feature:108` | D61, API-X03, D27 | For invalid JSON, nothing checks that the problem names the body. | Check that `errors` is present and not empty. |
| SR-24 | minor | traceability | `security.feature:3`, `:32`, `:63`, `:87`, `:104`; `statistics.feature:27` | rules.json | `@OWA-API2` and `@OWA-API5` are not rule ids in `rules.json`. | Use existing ids, or drop the tags. |
| SR-25 | minor | traceability | `offer_creation.feature:99`, `:105`, `:113`, `:36`; `existence_check.feature:108`; `overview.feature:131` | SIMPL-19829/AC2, 19824/AC3, D4, D13 | AC2 is about 400, but tags 409 cases. AC3 is about 400, but tags 415 rows. `@D4` on optional fields does not fit. The offer list paging is tagged `@D13` and `@negative`, and is neither. | Retag to the decisions really checked. |
| SR-26 | minor | fragile | `security.feature:58`; `consumer_offer.feature:108` | E3, E9 | The monitoring key and the front end URL are written in the steps. Other environment values break them. | Use `KEYS["monitoring"]` and `FRONTEND_URL`. |
| SR-27 | minor | fragile | `load/locustfile.py:24` | Q1, Q5 | Seeding results are not checked, yet "seeded" reports the target. The UI offer list is measured over about 20 offers, not 10,000. Seeded INITIATED records hit the 30 s establishment timeout during the run. | Count successful seeds. Seed offers for the UI list, or state the limit. Note the timeout effect in the report. |

## Questions for the decisions

1. **Ids with dots (E9 against D11 and D12).** The id pattern has no dot, but `did:web:` ids and the E9 participant ids have dots. Should the pattern allow them? The `@wip` scenario waits on this.
2. **Health body (D52).** Is the body `{status, groups}`, or must it show each group's status, and in what shape?
3. **POST with an empty body and no `Content-Type` (D29, D61).** Is it 415, or 400 for the missing body?
4. **`USAGE_CONTRACT_SIGNED` payload (D13, D39).** Is it the VC itself or `{credential: ...}`? The suite cannot check it until this is fixed.
5. **Accept of an offer without `assetId` (D12, D14, D17).** Must signing succeed? `consumer_validation.feature:99` needs it to reach `MISSING_CONTRACT_DATA`.
6. **SIMPL-19933/AC9.** Is there any outside way to create missing data on the Provider side?
7. **`lastRequest.requestedDate` (D21, D55).** Is it the sender's `occurredAt` or the receipt time? This decides whether offset conversion can be observed.
8. **Circuit breaker (D32, D59, D62).** Minimum calls and half-open behaviour are not fixed. The `@serial` scenarios may depend on them.
9. **Metrics (Q7).** On which port is `/actuator/prometheus`, and who may call it? There is no scenario for it now.

## Answers of the test writer (45b)

**Sat 19 Dec 2026, 16:28:05 CET.**

SR-01: fixed
SR-02: fixed
SR-03: fixed
SR-04: fixed
SR-05: fixed (new agreement id; covers terminated by status call, terminated by existence check, FINALIZING and FINALIZED)
SR-06: fixed
SR-07: fixed
SR-08: fixed
SR-09: fixed
SR-10: fixed (for a failing connector, the "no signed true" check is skipped, because the attempted call is itself recorded)
SR-11: fixed (uses a record left in FINALIZING by a FAILED validation)
SR-12: fixed
SR-13: fixed
SR-14: fixed
SR-15: fixed
SR-16: fixed
SR-17: fixed
SR-18: fixed (page 0 and page 1 at size 1, for both the billing search and the overview)
SR-19: fixed
SR-20: fixed ("no offer in the UI backend" is now a GET by the valid id that expects 404)
SR-21: fixed
SR-22: fixed
SR-23: fixed
SR-24: fixed (tags dropped)
SR-25: fixed (`@D4` moved to the successful create scenario, so D4 stays covered)
SR-26: fixed
SR-27: fixed (successful seeds are counted; the UI list and timeout limits are stated in `load.json` and `README.md`, not removed)

**Dry run:** 519 cases, 2407 steps, none undefined. The default API run selects 509; the other 10 are `@wip` or store-down. behave 1.3 still labels some features "failed" with no failed scenario. `COVERAGE.md` is updated. The suite and load test have still not run against a live system.
