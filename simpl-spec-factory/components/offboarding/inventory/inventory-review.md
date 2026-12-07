# Inventory review: offboarding (step 12b)

Review of `inventory.json` (engine 8217225 with the local changes listed in `../RUN-JOURNAL.md`, step 10) against `../specs/`. Done in the main session, not by a fresh agent: the stories were written in one run with explicit `Traces to:` lines per criterion, so the links could be read from those lines instead of matched by meaning (journal, step 12b). It extracts and links; it does not judge the specs.

## Extraction issues

50 issues in `inventory.json`. **0 are parser errors, 50 are real properties of the spec.**

| Issue | Ids | Parser error or real | What to change |
|---|---|---|---|
| names a path that matches after removing a server base path (`/v1`, `/tier1/v2`) (45) | OFFB-1 to OFFB-19, OFFB-21, OFFB-23 to OFFB-26, OFFB-30 | Real | Information only. The criteria write full paths with the server base path; the OpenAPI paths are relative to their server URL. Every match checked is correct. |
| names GET `/v1/participants/{participantId}/tier1Users`, in no API entry file (2) | OFFB-10, OFFB-28 | Real | The Onboarding operation I14 is described in ARCHITECTURE.md section 6, not written as OpenAPI (API finding P-002). |
| names POST `/tier1/v2/participants`, the OpenAPI has that path with another method | OFFB-14 | Real | createParticipant is published and not in the changes file (P-003). |
| names PUT `/users/{userId}`, in no API entry file | OFFB-29 | Real | Published Users and Roles operation, kept in `specs/reference/published/` (P-003). |
| numbering gap after BP-OB.05 and after BP-OB.09 (2) | BP-OB.08, BP-OB.06 | Real | The process lists the forced variant (08, 09) before the notice (06, 07), as the flow runs (B-003). |

The first extraction gave 644 criteria and 694 issues: each criterion was read twice, once from its `**ACn** (main)` heading and once from the `# GIVEN` line, which the parser takes as a Jira numbered item. That was the markup, not the words: the criteria markup was converted in the input set (journal, step 10), and the second extraction is clean: 322 criteria, all with Given, When and Then.

## Spot check

Python `random.seed(20261205)`, 10 of the 30 stories: OFFB-1, OFFB-13, OFFB-14, OFFB-15, OFFB-19, OFFB-20, OFFB-21, OFFB-24, OFFB-26, OFFB-30. Every criterion compared with the source by script, clause by clause, word for word.

| Story | Criteria in source / inventory | Result |
|---|---|---|
| OFFB-1 | 8 / 8 | OK |
| OFFB-13 | 17 / 17 | OK |
| OFFB-14 | 25 / 25 | OK |
| OFFB-15 | 13 / 13 | OK |
| OFFB-19 | 18 / 18 | OK |
| OFFB-20 | 11 / 11 | OK |
| OFFB-21 | 12 / 12 | OK |
| OFFB-24 | 5 / 5 | OK |
| OFFB-26 | 9 / 9 | OK |
| OFFB-30 | 4 / 4 | OK |

The `Traces to:` line of each criterion is not a clause and stays out of the clauses; the main or corner label is in the heading (`AC1 (main)`). OFFB-13/AC7 has a mapping list outside the clauses (20a AC-S10); it is kept as other text.

## Links

`links.json`: 709 links. 304 `named`: 30 from a criterion's `Traces to:` line to a process step, 218 from that line to an operationId, 56 from a method and path in the clauses. 405 `inferred`: a criterion whose own `Traces to:` line names no process step gets the steps of its story's `Traces to:` line, with that as the reason.

## Coverage from the links

- Criteria with no operation and no process step (7): OFFB-13/AC5, OFFB-20/AC4 to AC9. OFFB-13 and OFFB-20 name no process step (they show the status, an outcome of the process), and these criteria name no operation (list filtering and UI states).
- Operations with no criterion: none (22 of 22 linked).
- Process steps with no criterion: none (9 of 9 linked).
- Not in the inventory, so not linkable: the Onboarding operation I14, the published Users and Roles operations (I13) and the published credential list and change of the Identity Provider (I5, I6). They are named in 31 criteria (OFFB-10, OFFB-28, OFFB-29 and others).

## Vocabulary

- Actors and roles: GA operator, Governance Authority Representative with role IATTR_M (OFFB-1 and most API stories), a second operator (OFFB-26), read-only user such as NOTARY (OFFB-20), the Participant (OFFB-12), the calling system (service to service).
- Statuses: participant ACTIVE, OFFBOARDING, OFFBOARDED (OFFB-13, OFFB-14); attempt result COMPLETED, STOPPED, INTERRUPTED, FORCED (OFFB-1, OFFB-8, OFFB-9, OFFB-26); check outcome PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE (OFFB-5 to OFFB-8); forced request PENDING, CONFIRMED, CANCELLED, EXPIRED (OFFB-25, OFFB-26); notification NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS (OFFB-12, OFFB-19); credential VALID, SUSPENDED, REVOKED, EXPIRED (OFFB-1, OFFB-9).
- Data objects: participant, agent (tier2Fqdn), credential, off-boarding attempt (schema Offboarding), check outcome, forced off-boarding request, Tier 1 user id, EmailNotification.
- Word pairs that may mean the same: attempt and Offboarding (schema); verification (process) and check (stories, API); GA operator, operator and Governance Authority Representative; Tier 1 account and Tier 1 user id; notice and e-mail; lapses (process) and EXPIRED (API).

## Totals

709 links: 304 named, 405 inferred.
