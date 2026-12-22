# DOME Marketplace Bridge: journal

Started 19 Dec 2026. Operator: architect (DG Connect, Simpl-Open). Approvers: business owner (step 1), architect (step 2), product owner (step 3), designer (step 4), operator at the factory gates (steps 5 and 6), document owner (step 7).

One entry per event, newest last. Entries are never rewritten; a correction is a new entry.

## Steps 1 to 3 drafted (19 Dec 2026)

- Drafted from sources, not dictated: 26 requirements (DOME-R01 to DOME-R26, 12 public, 14 internal), 12 process steps (BP-DOME.01 to BP-DOME.12).
- Step 2: 8 components, 3 state models, 9 interfaces, 12 decisions (AD-01 to AD-12), OpenAPI draft with 15 operations.
- Step 3: 17 stories (DOME-1 to DOME-17), 91 criteria (53 main, 38 corner).
- Questions: Q0 to Q12 and O1 to O3 (step 1), A1 to A9 (step 2), S1 to S4 and C1 to C3 (step 3).
- Checks: local format and id checks passed (see the delivery note); the skill scripts are still to run.

## 19 Dec 2026: unpacked on the Mac, checks made to pass

- The 30 files came from three KB inbox notes (the chat was not linked to the Mac) and were unpacked by script.
- lifecycle.yaml used its own keys (ids, coverage exceptions as a list), so the scripts ran on their defaults; converted to the template keys (prefixes, question_letters, coverage_exceptions as a map).
- check_ids found 28 response codes without a criterion and getSearchScopes traced as a Bridge operation. Added four P1 corner criteria (401 on PUT and DELETE discovery configuration and on searchDome, 403 on GET discovery configuration: DOME-2 AC7, DOME-3 AC4, DOME-5 AC7, DOME-6 AC11); 401 and 403 are generic codes under the one security rule; the other P2 and P3 codes are coverage exceptions until those stories are elaborated. DOME-7 now traces the search scopes to I4 (Query Mapper Adapter).
- Stack corrected to the upstream Bridge (develop 82703c7, 18 Dec 2026): Spring Boot 4.1.3, Java 25, Camel 4.22.3, JDBC with Liquibase (proposed answer to A8).
- All four checks pass: 26 requirements, 12 process steps, 12 decisions, 9 interfaces, 15 operations, 17 stories, 95 criteria (53 main, 42 corner).

## 21 Dec 2026

- Business owner answers: Q0 yes (fourteen requirements dictated, Class column updated), Q1 mapping in the Bridge, Q2 Governance Authority only. Publication path unblocked; questions Q3 to Q12 and the step approvals still open.
- Business owner answers Q3 to Q12: all as proposed; Q6 and Q11 provisional for the architect. Q6 changed to 5 seconds per call: stack timeoutMs 5000, DOME-6 AC4 now 5 seconds and 12 seconds for the degraded answer, C2 text follows. Q5 checked against the published BP02F: mapping holds, issue keys corrected from SIMPL3- to SIMPL-, step ids cited, clarification loop of BP02F.02 raised as Q13.
- Q13 answered as proposed: clarification requested carried through steps 1 to 3 (D2); Q1 logged as D1. Step 1 has no open questions left.

## Validation round 1 carried (21 Dec 2026)

- Answers carried: step 1 V1 (option A) to V12, step 3 V1, and the plain corrections of validation/01-r1/VERIFIED.md (K8, K12, K16 to K22 and the plain parts of K6, K7, K18), all approved by the business owner on 21 Dec 2026. V9 also answers yes: the Federation Manager can withdraw a pending request.
- Step 1 (REQUIREMENTS.md): opening paragraph and input rule (twelve public, fourteen dictated, data level 1); DOME-R01 (Q9, class), R07 (Q7, Q12, V4), R10 (Q6), R11 (V2), R12 and R13 (V1, Q13 changed, A5), R14 (V12), R16 (V11), R17 (Q3), R18 to R20 (V5, Q11, K12), R23 (V8, V12), R24 (K20), R25 and R26 (V7); new DOME-R27 (V3); process steps BP-DOME.04, .05, .06, .07, .09; section 5 gets the onboarding states table (V9); section 6 intro; section 8. QUESTIONS.md: new Q14.
- Step 2 (ARCHITECTURE.md, QUESTIONS.md A3, openapi/dome-bridge-v1.yaml): state model 3.2 (Withdrawn, credentials replaced and removed, profile after DOME confirms), 3.3 (rejection not retried, Failed to Withdrawn), 4.2 and 4.3, section 6 (roles, retries, audit record), AD-05, AD-07, AD-08, I5, known limits, coverage table. OpenAPI: operation withdrawOnboardingRequest, state WITHDRAWN, response 422 profileRefused on patchOnboardingProfile, providerContacts on the DOME offering summary.
- Step 3: DOME-2 AC8; DOME-6 header, AC1, AC10, AC12 and notes; DOME-7 AC9; DOME-8 AC7; DOME-10 How, AC6 to AC8; DOME-11 How and notes; DOME-12 How, notes, AC7, AC8; DOME-13 How, AC1, AC5, AC6 (profile in CONNECTED only, DOME confirms); DOME-14 header, How, AC6; DOME-15 How, notes, AC4, AC8, AC9; DOME-16 How, AC1; DOME-17 How, header, AC5; new DOME-18 (withdraw a pending onboarding request, 7 criteria); README and QUESTIONS.md (S1, S3, C2).
- Other files: DECISIONS.md D2 rewritten to what holds now (Q13, V1, V9); D3 (Q6, V7), D4 (Q11, V5), D5 (data level, V6) added; STANDARDS.md STD-15 rewritten without a condition; README status table, count date and step 1 cell.
- New question raised: step 1 Q14. Option A of V1 has Simpl-Open submit the onboarding request and a correction, but neither BP02F nor D131 names a DOME interface for it. The operation for sending a correction, and the fields that carry the information DOME requires, wait for Q14. The result of DOME is entered by the Federation Manager (A5), not fetched by the Bridge: this follows the existing step 2 answer and needed no choice.
- Details chosen to carry an answer and for the architect to confirm: a profile change is applied only after DOME confirms and a refusal answers 422 profileRefused (V11); a FAILED offering is withdrawn without a call to DOME (V5); the audit record is a structured log entry (V12); the new onboarding state is named WITHDRAWN (V9); 12 seconds and 60 seconds (V7) are provisional.
- Question rows Q6, Q11, Q12 and Q13 keep their original proposed text and Approver cell; the current wording is in the requirements, D2 to D4 and this entry.
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, check_criteria 0 errors, check_files 0 errors; no earlier errors.
- Counts after carrying: 27 requirements, 12 process steps, 12 decisions (AD), 9 interfaces, 16 operations, 18 stories (P1 9, P2 6, P3 3), 119 criteria (60 main, 59 corner); step 1 questions 14 answered, 1 open (Q14); step 2 questions 9 open; step 3 questions 7 open.

## Q14 carried (21 Dec 2026)

- Answer carried: step 1 Q14, "yes, as proposed" (business owner, 21 Dec 2026). Until DOME names an interface, the Bridge prepares the onboarding request and each correction with the information DOME requires, the Federation Manager sends them through the channel DOME gives, and the Federation Manager enters the answer (A5).
- Step 1: DOME-R12 and DOME-R13 reworded; BP-DOME.06 and BP-DOME.07 reworded; new O4 (open with the DOME initiative: an interface for requests, corrections and withdrawals); section 8.
- Step 2: ARCHITECTURE.md (3.2 note, known limits, I5 now lists prepareOnboardingCorrection); OpenAPI: new operation prepareOnboardingCorrection (POST /v1/onboarding/correction, allowed in CLARIFICATION_REQUESTED, does not call DOME) with schemas CorrectionInput and CorrectionPackage.
- Step 3: new story DOME-19 (2 main, 2 corner); notes of DOME-10, DOME-11 and DOME-18 no longer say the channel is open; README and QUESTIONS.md (S1, S3).
- DECISIONS.md: D2 rewritten (now Q13, V1, V9, Q14), carried column lists DOME-19. README: counts, and the step "answer Q14" removed.
- New questions: none. Detail for the architect: the correction operation takes a message and document references and returns the prepared package without a state change.
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, check_criteria 0 errors, check_files 0 errors.
- Counts after carrying: 27 requirements, 12 process steps, 12 decisions (AD), 9 interfaces, 17 operations, 19 stories (P1 9, P2 7, P3 3), 123 criteria (62 main, 61 corner); step 1 questions 15 answered, 0 open; step 2 questions 9 open; step 3 questions 7 open.

- Step 1 approved by the business owner (Barry), 21 Dec 2026, after validation round 1 and Q14; recorded with health.py --approve 01.

## Step 2 questions A1 to A9 carried (21 Dec 2026)

- Answers carried: step 2 A1 to A9, all "as proposed" (business owner, 21 Dec 2026).
- A1 (full specification, differences are step 21 findings) and A3 to A8 were already in the step 2 files as proposed; nothing to change.
- A2 accepted with its own text "Confirm against the existing contract". The confirmation against the SC-3 sprint 6 contract is still to do and its result is not recorded here. ARCHITECTURE.md section 8 now says so for I2, and that a difference becomes a finding for step 21 of the factory.
- A9: rule ids taken from the factory project (guidelines/rules.json and rules.md, 277 rules, read only). ARCHITECTURE.md: the intro, the Rules column of the twelve decisions in section 7 (AD-06 says none), and the "Rule family" lines of section 6 now name rule ids. The engine families DDD, MACH, MSV, REUSE and NFR have no numbered rule in that set, so they are gone from the column; the ADR-01 reference stays on AD-01.
- Step 1 files not changed (approved). Steps 3 to 7: nothing to carry.
- New question raised: step 2 A10. The numbered rules API-06, API-24 and API-46 do not match the kebab-case paths, the server URL and the problem types of the step 2 API. Changing them touches OpenAPI and the stories that name the paths, so it waits for the architect. No step 1 id is affected.
- Steps 5 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, check_criteria 0 errors, check_files 0 errors; no earlier errors.
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 9 interfaces, 17 operations, 19 stories (P1 9, P2 7, P3 3), 123 criteria (62 main, 61 corner); step 1 questions 15 answered, 0 open; step 2 questions 9 answered, 1 open (A10); step 3 questions 7 open.

## Step 2 question A10 carried (22 Dec 2026)

- Answer carried: step 2 A10 (architect, Barry, 22 Dec 2026): "They should follow the belgif guidelines. this is authoritive. If their api spec is not following that one, it is a bug". The numbered rules API-06, API-24 and API-46 implement those guidelines. No deviation entry.
- Step 2: ARCHITECTURE.md (section 4 sequences, section 6 errors, AD-03, AD-10, AD-11 with rules API-06 and API-26 added, section 8: a departure of the SC-3 sprint 6 contract from these rules is a bug, not copied); openapi/dome-bridge-v1.yaml (server URL `/domeBridge/v1`, paths `/domeEnvironments`, `/discoveryConfiguration`, `/onboarding/publicationConnection`, Location description, problem types `urn:problem-type:simpl:domeBridge:<type>`). QUESTIONS.md: a stray table separator in row A10 removed so that the Approver cell reads; no word changed.
- Step 3: DOME-1 to DOME-6 and DOME-10 to DOME-19 (paths with `/domeBridge/v1`, problem types); DOME-7 (the two proposed Query Mapper Adapter problem types now start with `urn:problem-type:simpl:catalogue:`; C1 stays open).
- Other files: DECISIONS.md D6 added; STANDARDS.md STD-04; README.md (compare with upstream, status table, count date).
- Step 1 files not changed (approved).
- The SC-3 sprint 6 contract was not compared in this pass: no departure is listed yet.
- New questions: none.
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, check_criteria 0 errors, check_files 0 errors; no earlier errors.
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 9 interfaces, 17 operations, 19 stories (P1 9, P2 7, P3 3), 123 criteria (62 main, 61 corner); step 1 questions 15 answered, 0 open; step 2 questions 10 answered, 0 open; step 3 questions 7 open.

## Step 2: A11, validation round 1 and its plain corrections carried (22 Dec 2026)

- Answers carried: A11 (HTTPS, "yes"), V1 to V19 ("accept all", each proposed answer as written) and the plain corrections K1, K20, K21, K22, K23, K25 of validation/02-r1/VERIFIED.md, all approved by the architect (Barry) on 22 Dec 2026.
- V19: the SC-3 sprint 6 contract was not available, so both Onboarding.connected and DiscoveryConfiguration.enabled are dropped. This follows the A10 rule: if the sprint 6 contract publishes one of them, that departure is a bug, not copied.
- Step 1 (REQUIREMENTS.md, approved): BP-DOME.10 (V7); onboarding states table, rows Clarification requested, Approved, Connected and new row Deactivating (V10, V15). The step 1 approval was given on the earlier text: the business owner confirms these rows.
- Step 2: ARCHITECTURE.md (sections 1 to 9: GA UI and OpenBao, states 3.2 and 3.3 with a state by operation table, sequences 4.1, 4.2, 4.5 and new 4.6, interfaces I3, I4, I7 and new I10, mechanisms, AD-01, AD-04, AD-05, AD-07 to AD-09); openapi/dome-bridge-v1.yaml (HTTPS, contact, licence, examples, descriptions; new getSearchScopeStatus and recordProfileDecision; new and changed responses and schemas); new openapi/query-mapper-adapter-delta-v1.yaml, openapi/schema-manager-delta-v1.yaml and CDM.md; QUESTIONS.md (A3 and A7 rewritten to what holds now, new A12 to A16 and O5).
- Step 3: DOME-2, DOME-6 to DOME-19 and README.md.
- Other files: adr/0001-offering-concurrency.md (V16); STANDARDS.md STD-04; DECISIONS.md D7 and D8; technology-stack-dome-bridge.yaml (simpl-http-client, V17; tokenUrl note, V11); lifecycle.yaml (500 added to the generic codes, K21); README.md.
- New questions: A12 (new version of a Failed or Withdrawn record: V18 with 3.3 leaves no way), A13 (new or reactivated DOME offering after a withdrawal), A14 (offerings in work when deactivation starts), A15 (second pending profile change), A16 (stable external reference, V9). New open item with another owner: O5 (DOME token interface, V11).
- Details chosen to carry an answer, for the architect to confirm: names getSearchScopeStatus, recordProfileDecision, profileChange, deactivationFailure, remainingOfferings (AI service ids), unknownSecretReference; DOME part status ERROR for a Bridge timeout or fault (V13); publish during Deactivating answers notOnboarded and align invalidState (V10); the paths in the two delta files are taken from the Bruno collections of the neighbour repositories where they exist, the search scopes path and the schema type query are proposals (C1, S2).
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (coverage exceptions DOME-R24 and patchOnboardingProfile 400 now show as not needed; kept); check_criteria 0 errors; check_files 0 errors. gherkin.py --check not run.
- Counts after carrying: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 19 stories (P1 9, P2 7, P3 3), 174 criteria (67 main, 107 corner); step 1 questions 15 answered, 0 open; step 2 questions 11 answered, 5 open (A12 to A16); step 3 questions 7 open.

## Step 2 questions A12 to A16 carried (22 Dec 2026)

- Answers carried: A12 to A16, approved by the architect (Barry) on 22 Dec 2026 ("yes", each proposed answer as written).
- Step 2: ARCHITECTURE.md (3.2 the "Open" paragraph replaced by the A14 and A15 rules; 3.3 diagram, text and state by operation table; sequences 4.5 and 4.6; idempotency mechanism; AD-07); openapi/dome-bridge-v1.yaml (descriptions of publishOffering, PublishConflict, patchOnboardingProfile and deactivateOnboarding; no path, schema or response code changed); QUESTIONS.md (new O6).
- Step 3: DOME-13 (How, new AC14); DOME-14 (How, new AC12 to AC15); DOME-15 (How, AC11, AC13 and AC16 made exact, new AC17 to AC20); README.md (criteria counts).
- Not changed: step 1 (no answer needs it); CDM.md (the external reference is a technical identifier, and an offering still has at most one current DOME offering); adr/0001-offering-concurrency.md; DECISIONS.md.
- New open item with another owner: O6 (DOME initiative: the TMF620 attribute for the external reference, A16). The attribute name stays open.
- Consequences taken from two answers together, for the architect to confirm: a retired offering does not count as found at the look up before a retried create (A13, A16); a record published again after Withdrawn holds the id of the new DOME offering only (A13).
- No new questions.
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (the same coverage exceptions as before: DOME-R24, patchOnboardingProfile 400); check_criteria 0 errors; check_files 0 errors. gherkin.py not run.
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 19 stories (P1 9, P2 7, P3 3), 183 criteria (67 main, 116 corner); step 1 questions 15 answered, 0 open; step 2 questions 16 answered, 0 open; step 3 questions 7 open.

## 22 Dec 2026: step 2 approved

Barry approved step 2 (architecture) on 22 Dec 2026 ("yes"), including the two points the A12 to A16 carry noted: a retired offering does not count as found in the DOME lookup before a retried create, and a record published again after Withdrawn holds only the id of the new DOME offering. Step 1 was re-approved the same day after he confirmed the step 1 rows changed by V7, V10 and V15. Recorded with health.py --approve 01 and 02. Next: step 3.

## Step 3: S1 to S4, C1 to C3 and validation round 1 carried (22 Dec 2026)

- Answers carried, all by the approver (Barry), 22 Dec 2026: step 3 S1 to S4 and C1 to C3 ("yes to all"); step 1 V13 to V15, step 2 V20 to V33 and step 3 V2 to V8 ("yes", each proposed answer as written); the plain corrections K1, K4, K9, K12, K16, K17, K20, K21, K22, K23, K24, K27, K31, K33, K36, K38, K39 of validation/03-r1/VERIFIED.md, approved as a group.
- Step 1: REQUIREMENTS.md (status line V15; "Thirteen" V13; DOME-R10, DOME-R18 and section 6 intro no longer provisional, V31). QUESTIONS.md: Updated notes on Q6, Q11, Q12, Q13 and V7 (V14, V31, V8).
- Step 2: ARCHITECTURE.md (status line; 3.2, 3.3 and its state by operation table; 4.1, 4.2, 4.3, 4.5, 4.6; I4; section 6; AD-04, AD-05, AD-07, AD-08, AD-11; section 9); CDM.md (status line, DomeSchema fields, secretRemovalRequired); openapi/dome-bridge-v1.yaml (filters equality only, deactivationFailure with offeringsStillPublished, secretRemovalRequired, lookup in the withdraw and deactivate descriptions); query-mapper-adapter-delta-v1.yaml (domePage, domeSize, page, size, DEGRADED, unsupportedCriteria); schema-manager-delta-v1.yaml (DomeSchema fields); QUESTIONS.md (A7 and V12 say read, V30; new A17).
- Step 3: DOME-2 (AC9, AC10: audit outline over every changing operation, V3), DOME-3, DOME-4, DOME-6, DOME-7, DOME-9 to DOME-17, DOME-19; new DOME-20 to DOME-23 (Governance Authority UI, P2, V6); README.md; QUESTIONS.md (C2 rewritten to what holds now, V8); features generated again.
- DOME-9: the former AC3 (field DOME cannot take) is removed (V20); the former AC4, AC5 and AC6 are now AC3, AC4 and AC5.
- Changed criteria that are more than a mark or a wording: DOME-14/AC15 now ends with svc-1 WITHDRAWN (V22); DOME-17/AC5 now has one lookup in DOME instead of no call (V22).
- Other files: DECISIONS.md (D3, D4, D8 rewritten to what holds now; D9 added, K36; blank line removed); lifecycle.yaml (the 12 "to add" exceptions removed, V5; DOME-R24 reworded, K38; DOME-R22 added, V7; loadSchema 400 added because of V20); technology-stack-dome-bridge.yaml (publication retry delays and lease, V21); README.md.
- Choices made while carrying, to confirm: V2 has two criteria per operation (credentials refused, secret missing); V3 is two criteria in DOME-2 that list the operations, because the story format has no scenario outline; the getOnboarding 403 criterion is in DOME-11; the screen stories cover the decision record and the publication connection too (BP-DOME.07, .08).
- New question raised: step 2 A17 (the V22 lookup itself fails; the state DELETE answers while it runs). Open.
- V4: 401 and 403 stay in api.generic_codes, because not every story names them yet (for example getOffering has neither).
- Not changed: DOME-7/AC4 still says "no call reaches the Bridge" (K27 named AC7 only); DOME-8 got no paging criterion (V24 named DOME-6 and DOME-7).
- Step 1 and step 2 files changed after their approval: both need a new approval (validation/approvals.json not touched).
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (coverage exceptions DOME-R24 and DOME-R22 show as not needed; kept on purpose, V7 and K38); check_criteria 0 errors; check_files 0 errors; gherkin.py --check 0 errors (23 features, 269 scenarios).
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 23 stories (P1 9, P2 11, P3 3), 269 criteria (87 main, 182 corner); step 1 questions 15 answered, 0 open; step 2 questions 16 answered, 1 open (A17); step 3 questions 7 answered, 0 open.

## Step 2 question A17 and two criteria fixes carried (22 Dec 2026)

- Approved by the approver (Barry), 22 Dec 2026 ("yes"): A17 as proposed; a reword of DOME-7/AC4; a paging criterion for DOME-8 (from V24 and the I4 delta).
- Barry also confirmed the choices the previous carry made (V2 two criteria per operation, V3 two criteria in DOME-2, V4 generic codes kept, V6 DOME-21 scope, V20 renumbering and the loadSchema 400 exception, V22 lookup criteria). Nothing changed for them.
- Step 2: ARCHITECTURE.md (3.3 diagram, text and state by operation table: DELETE of a Failed record always goes through Withdrawing; 4.5 text; 4.6 sequence; section 6 Resilience; AD-07); openapi/dome-bridge-v1.yaml (descriptions of withdrawOffering 202 and deactivateOnboarding; no path, schema or response code changed).
- Step 3: DOME-7 (AC4 "no search call reaches the Bridge"); DOME-8 (How, new AC10); DOME-14 (How, new AC19); DOME-15 (How, new AC33); DOME-17 (How, AC5 and AC11 name state WITHDRAWING, new AC15); README.md (criteria counts); features generated again.
- Other files: DECISIONS.md D4 (A17 added, state model and steps columns); README.md (step 2 questions, criteria count).
- Consequences taken from the answer, for the architect to confirm: a deactivation whose lookup still fails goes back to Connected and names that AI service in remainingOfferings (with DOME-R17 and V10); DOME-15/AC33 waits 380 seconds, not 250, because the create and its last lookup each have their own retries.
- No new questions.
- Step 1 files not changed. Step 2 files changed after their approval: step 2 needs a new approval (validation/approvals.json not touched).
- Steps 4 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (the same coverage exceptions as before: DOME-R24, DOME-R22); check_criteria 0 errors; check_files 0 errors; gherkin.py --check 0 errors (23 features, 273 scenarios).
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 23 stories (P1 9, P2 11, P3 3), 273 criteria (87 main, 186 corner); step 1 questions 15 answered, 0 open; step 2 questions 17 answered, 0 open; step 3 questions 7 answered, 0 open.

## 22 Dec 2026: steps 1, 2 and 3 approved

Barry approved step 3 (stories and acceptance criteria) on 22 Dec 2026 ("yes"), after round 1 of step 3 and the carries of its answers and of A17. Steps 1 and 2 changed in those carries and were approved again the same day. The two consequences of A17 noted by the carrier (a failed lookup during deactivation returns the onboarding to Connected with the AI service in remainingOfferings; DOME-15 AC33 allows 380 seconds) are part of the approved step 2 and 3. Recorded with health.py --approve 01, 02 and 03. Next: step 4 (UX and UI), or the factory handover for P1 (steps 5 to 7).

## Step 4 drafted and validated, round 1 (22 Dec 2026)

- Step 4 drafted from the approved steps 1 to 3: SCREENS.md (4 screens, 4 dialogs), NAVIGATION.md, PATTERNS.md (P1 to P6), 162 texts, 28 wireframes, questions U1 to U17.
- Lenses: UX, CON. 23 findings kept in 21 clusters (0 blocker, 2 major, 19 minor), none refuted. New questions: step 4 V1 to V5, step 3 V9.
- lifecycle.yaml now names the SAT `dsc` and `channels: [web]`; SAT.md and RULES.md (with RULES.json) were generated by sat.py and rules.py.

## Step 4 U1 to U17, V1 to V5, step 3 V9 and plain corrections carried (22 Dec 2026)

- Approved by the approver (Barry), 22 Dec 2026 ("accept all"): U1 to U17 and V1 to V5 of step 4, V9 of step 3, each proposed answer as written; the plain corrections K1, K2, K4, K6, K8, K9, K11 to K18, K21 of validation/04-r1/VERIFIED.md as a group.
- Already followed by the draft, nothing changed: U1 to U4, U6, U8, U9, U12, U13, U15, U16 (U7 and U12 extended by V4 and K15).
- Step 4: SCREENS.md (header K21; SC1 paging V4; D1 U5; SC2 V2, K9; SC3 V1, K2, K4, K15, K16; SC4 U14, K12, V3; criteria map DOME-21/AC8, DOME-23/AC6); PATTERNS.md (baseline line U17 and V5; P1, P2, P3, P4, P5, P6: K1, K2, K6, K8, K13, K14); texts.json and TEXTS.md (new `onboarding.correction.done`, K2; `onboarding.deactivation.failed` and `error.offeringsStillPublished`, K16); wireframes sc3-approved, sc3-approved-refused, sc3-clarification, sc3-deactivated (K11), sc3-connected, sc3-deactivation-failed (V1, K16), sc4-edit, sc4-refused, sc4-pending, sc4-not-connected (K11, K12).
- Step 2: openapi/dome-bridge-v1.yaml (description and website nullable in OnboardingProfilePatch, U14); QUESTIONS.md (new A18, A19).
- Step 3: DOME-21 (How, new AC8, U10); DOME-23 (How, new AC6, U11); README.md (status header V9, criteria counts); features of DOME-21 and DOME-23 generated again.
- Other files: adr/0002-ui-accessibility-and-components.md (new, U17); STANDARDS.md (new STD-16; STD-04 and STD-10 apply to steps 2 and 4 by the approver's decision until the Simpl-Open architect adopts them, V5); README.md (K17, K18, step 2 questions).
- New questions, both open: step 2 A18 (the fields of a provider contact point cannot be defined from any input, U5) and A19 (no text of step 2 says that recordProfileDecision refuses outside Connected, V3; the screen already follows V3).
- Choices made while carrying, to confirm: the owner of STD-16 is the designer; DOME-21 AC8 and DOME-23 AC6 are marked main.
- Steps 2 and 3 files changed after their approval: both need a new approval (validation/approvals.json not touched, so the approval record V9 asks to refresh is still to be recorded).
- Steps 5 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (the same coverage exceptions as before: DOME-R24, DOME-R22); check_criteria 0 errors; check_files 0 errors; gherkin.py --check 0 errors (23 features, 275 scenarios).
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 23 stories (P1 9, P2 11, P3 3), 275 criteria (89 main, 186 corner), 163 texts; step 1 questions 15 answered, 0 open; step 2 questions 17 answered, 2 open (A18, A19); step 3 questions 7 answered, 0 open; step 4 questions 17 answered, 0 open.

## Step 2 questions A18 and A19 carried (22 Dec 2026)

- Approved by the approver (Barry), 22 Dec 2026 ("yes to all"): A18 and A19 as proposed.
- A18: the provider contact point stays an open object until the DOME contract or a sample of a DOME answer names the fields.
- A19: recordProfileDecision answers 409 invalidState outside Connected; a pending change stays pending and read only and is removed when a new onboarding is requested.
- Step 2: ARCHITECTURE.md (3.2); openapi/dome-bridge-v1.yaml (descriptions of recordProfileDecision and providerContacts; no path, schema or response code changed).
- Step 3: DOME-13 (How, traces, new AC18 and AC19); README.md (criteria counts); DOME-13 feature generated again.
- Step 4: SCREENS.md (SC4, state "Change pending, not Connected"). Other files: README.md (step 2 questions, criteria count).
- Barry also confirmed the choices of the previous carry: the owner of STD-16 is the designer; DOME-21 AC8 and DOME-23 AC6 are main criteria. Nothing changed for them.
- Open point, record only (no change, no question): how a cleared description or website (null) shows in the pending change on SC4 is not yet stated; it is left to the designer at build time.
- No new questions.
- Steps 2 and 3 files changed after their approval: both need a new approval (validation/approvals.json not touched). Step 4 is not approved yet.
- Steps 5 to 7 not started: no factory component to refresh.
- Checks: check_ids 0 errors, 2 warnings (the same coverage exceptions as before: DOME-R24, DOME-R22); check_criteria 0 errors; check_files 0 errors; gherkin.py --check 0 errors (23 features, 277 scenarios).
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 23 stories (P1 9, P2 11, P3 3), 277 criteria (89 main, 188 corner), 163 texts; step 1 questions 15 answered, 0 open; step 2 questions 19 answered, 0 open; step 3 questions 7 answered, 0 open; step 4 questions 17 answered, 0 open.

## 22 Dec 2026: step 4 approved, steps 2 and 3 approved again

Barry approved step 4 (UX and UI) on 22 Dec 2026 ("yes to all"), after round 1 of step 4 and the carries of U1 to U17, V1 to V5, V9 of step 3, A18 and A19. Steps 2 and 3 changed in those carries and were approved again the same day. Recorded with health.py --approve 02, 03 and 04. Steps 1 to 4 are approved; next is the handover of P1 to the factory (steps 5 to 7).

## Factory gate questions A20 to A22 carried (22 Dec 2026)

- Approved by the approver (Barry), 22 Dec 2026 ("yes"): A20, A21 and A22 as proposed.
- A20: a 404 from DOME on a retire records WITHDRAWN, not FAILED; a 404 on a patch stays FAILED. Step 2: ARCHITECTURE.md (3.3, section 6 Resilience); QUESTIONS.md (V21 text); DECISIONS.md (D4). Step 3: DOME-17 (How, traces, new AC16). DOME-14 unchanged: a retire answered 404 counts as withdrawn there.
- A21: CDM.md: value object PublicationConnection (credentialSecretName, publicationSchemaVersion) owned by Onboarding, publicationSchemaVersion moved to it from Onboarding; AiService, DomeOffering, DomeSchema and DomeEnvironment marked external; Correction and Withdrawal renamed to OnboardingCorrection and OnboardingWithdrawal.
- A22: openapi/dome-bridge-v1.yaml: listDomeEnvironments answers an object with items (new schema DomeEnvironmentList); searchDome 502 also answers schemaNotLoaded; the items of factory decision D40 that change this file: 413, 406 and 415 as problem bodies, the traceparent header, the limits and patterns, minProperties on the profile change, and the descriptions of putDiscoveryConfiguration, patchOnboardingProfile and unknown properties. ARCHITECTURE.md (4.1). Step 3: DOME-1 (How, AC1, AC4), DOME-6 (How, new AC27), DOME-2 (new AC11 to AC13 for 413, 415 and 406, needed so every response code has a criterion).
- Step 3: README.md (criteria counts); features of DOME-1, DOME-2, DOME-6 and DOME-17 generated again. Other files: README.md (criteria count).
- No new questions.
- Steps 2 and 3 files changed after their approval: both need a new approval (validation/approvals.json not touched).
- Steps 5 to 7 have started in the factory: the dome-bridge component holds a frozen copy of steps 1 to 4, so it must be refreshed from the changed steps (a new input set and a new run).
- Checks: check_ids 0 errors, 2 warnings (the same coverage exceptions as before: DOME-R24, DOME-R22); check_criteria 0 errors; check_files 0 errors; gherkin.py --check 0 errors (23 features, 282 scenarios).
- Counts: 27 requirements, 12 process steps, 12 decisions (AD), 10 interfaces, 24 operations, 23 stories (P1 9, P2 11, P3 3), 282 criteria (89 main, 193 corner), 163 texts; step 1 questions 15 answered, 0 open; step 2 questions 22 answered, 0 open; step 3 questions 7 answered, 0 open; step 4 questions 17 answered, 0 open.

## 22 Dec 2026, afternoon: steps 2 and 3 re-approved

A20 to A22 (factory gate round) carried into steps 2 and 3. Barry accepted the carrier choices (AC11 to AC13 on DOME-2, D40 read widely, 406 on all operations, 415 on operations with a body, PublicationConnection in the CDM, deactivation counts a 404 retire as withdrawn) and re-approved steps 2 and 3 ("yes"). Step 4 shows stale because an earlier step changed; it waits for Barry.
Step 4 re-approved by Barry ("yes"), unchanged: A20 to A22 touch no screen or text.
