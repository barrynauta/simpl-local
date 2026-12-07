# Connector enforcement: independent review of commit 588ab958

Scope: OB-R17, ADR-001 / AD-26, §9 bullet, O10, OFFB-31 (story and criteria). Read against REQUIREMENTS.md, ARCHITECTURE.md (§2, §8, §9, §10), QUESTIONS.md, OFFB-30, and the two README indexes.

| id | severity | file and place | finding | proposed fix |
|---|---|---|---|---|
| CE1 | major | ARCHITECTURE.md §10 Coverage; 03-user-stories/README.md (story index, per-component table, requirement coverage); 04-acceptance-criteria/README.md (index, coverage, edge-case tables) | OB-R17 has no row in §10, and the OB-R06 row does not list AD-26. OFFB-31 is in none of the three index and coverage tables of the two READMEs (OFFB-30 is in all of them). AD-26 and ADR-001 are not traced back from any story list. Every new id is traced forward in the source files but not back. | Add the OB-R17 row to §10 (AD-26, ADR-001, O10, the connector in §2) and AD-26 to the OB-R06 row. Add OFFB-31 to both READMEs, with criteria counts (9: 5 main, 4 corner) and the OB-R17 coverage row. |
| CE2 | major | REQUIREMENTS.md OB-R17 | Written as "no connector of the data space starts anything new with it ... from or to its connectors". The Offboarded participant's own connector is outside the data space's control and cannot be made to refuse anything. Only the connector of an Active participant can be tested. Also it duplicates OB-R06 ("cannot act in the data space") without saying how it refines it, and it carries design: "clear protocol error", "step 2 §9" (a step 1 text pointing into step 2), "proof lifetime" (a design term, undefined in step 1). | Rephrase: "A connector of an Active participant refuses every new catalogue request, negotiation or transfer start with a participant that is Offboarded, in both directions, also on earlier agreements, and answers with a defined refusal, never an error of its own or a wait without end." State that it refines OB-R06. Move the time bound to a measurable value ("within N minutes", N set in step 2 from the proof lifetime) and drop the step 2 pointer. |
| CE3 | major | AD-26 ("status Active, else refuse") against OB-R17 ("Offboarded") and OB-R04 | AD-26 refuses every counterparty whose status is not Active. That also refuses a participant in Offboarding (attempt running, failed or interrupted) and any other non-Active status. OB-R17 and the criteria speak of Offboarded only. A participant whose attempt stopped on a failed check (OB-R04, status back to Active) is fine, but one parked in Offboarding is refused by design, which is neither required nor tested, and a legitimate non-Active status could block Active business by regression. | Decide and write it: either AD-26 refuses only Offboarded (and Offboarding, if wanted, as a stated extension of OB-R17), or OB-R17 says "not Active". Add a criterion for Offboarding and for any other status that must still be served. |
| CE4 | major | ADR-001 section 3.1, section 6; AD-26; ARCHITECTURE.md §2 and §6 | Decisions that sit with other owners are stated as design with level l1 and "accepted by the approver": (a) DSP traffic "must pass" Tier 2 mTLS with OCSP (IAA owners); (b) a Simpl policy extension in every EDC connector reads the counterparty's status (connector owners); (c) the Contract Manager gets a new ended reason PARTICIPANT_OFFBOARDED (contract-billing owners). O1, O2, O6, O7 were handled as "assumed, to be checked"; O10 is handled as accepted. The new runtime dependency (every connector calls the Identity Provider's participant status on each request) is not in §2 components, §6 time limits or the dependency list. O10 default ("built against the glue registry of the demo") is unclear. | Mark AD-26 (a) to (c) as assumed pending O10, in the same way as O1 and O2, and say so in the AD row and the ADR status. Add the connector, the status read and the Contract Manager change to §2 and §6. Split O10 into three questions with one owner each, each with a default and a consequence if the owner says no. |
| CE5 | major | ADR-001 section 4 and 6 | Options are not fair. D ("skip the reliance on revocation") is a strawman, and C is dismissed with a sentence. Obvious options are missing: (1) at off-boarding, the identity attributes of the participant are removed in the Security Attributes Provider, so the empty set (which the demo already showed) becomes the refusal, with no connector change except the null pointer fix; (2) an upgrade of the connector to a version that can terminate agreements; (3) the GA pushes a status notice to participant agents. Consequences are incomplete: no load or latency of a status read per request; no availability impact (negotiation fails closed when the Identity Provider is down, which also blocks Active participants, against "never a request left waiting"); no rollout view (a connector not yet updated is unprotected, OFFB-30 style roll-out risk); no word on cache invalidation. | Add options 1 to 3 and compare on the stated drivers. Add consequences: dependency and availability, roll-out and the unprotected window, timeout value for the status read. Say how option B behaves while a participant's connector is on an old release. |
| CE6 | major | 04-acceptance-criteria/OFFB-31.md, missing cases | Not covered: transfers already running at off-boarding (ADR puts them out of scope, but OB-R06 "cannot act" and OB-R17 "anything new" need a known limit in §9 saying running transfers continue); the other direction for catalogue and transfer (AC3 covers only negotiation from C to P; no criterion for a catalogue request or transfer start by C toward P); P with several agents (AD-19: each connector must be refused, one test with two agents); forced off-boarding (AD-20: same refusal expected, one criterion); offerings of P still cached or listed at C (a negotiation started on a cached catalogue entry of P); status Offboarding (see CE3); a participant that never held a credential (A18). | Add criteria for each case, or record in the story note and in §9 why a case is out of scope. At least add: running transfer (known limit), two agents, forced off-boarding, catalogue and transfer toward P, cached offering of P. |
| CE7 | major | OFFB-31 AC1 to AC4 against AD-26 and OB-R17 time bound; AC8, AC9 | AC1 to AC4 expect refusal at once, while OB-R17 allows delay up to the proof lifetime and AD-26 allows a cache. A test that runs right after off-boarding can pass or fail depending on cache state. AD-26 says "a catalogue answer may come from a cache" without saying which cache (the status or the answer). AC8 is a "may" ("answers from its cache only if younger ... else refuses"), which is not a testable outcome. AC9 uses "proof lifetime" as a number the black-box test cannot read (setting not given). | Give the AC a setup that fixes the cache (cold, or wait N), and say which value is the bound. Replace AC8 by two deterministic criteria (cache younger: answered; older: refused). Give the proof lifetime and cache time as test configuration values. |
| CE8 | major | OFFB-31 AC4 | Black-box observation is not possible as written. "The Contract Manager of C shows A as ended with reason PARTICIPANT_OFFBOARDED" needs an operation or screen; none is in the interface list or the OpenAPI changes. Setup is also unclear: OB-R02 means a normal off-boarding leaves no active agreement, so "agreement A made before the off-boarding" exists only after a forced off-boarding, the Q5 window, or an agreement ended in the Contract Manager but still FINALIZED in the connector. Direction is unclear (transfer start at C by whom). | Name the observation point (API of the Contract Manager, field and value) and add it to the contract list in step 2. State the setup in the GIVEN. State who starts the transfer. |
| CE9 | minor | OFFB-31 AC1 | "401 or 403" is two answers; a test cannot be strict. | Fix one code in step 2 (for example 403) or state the accepted set in AD-26. |
| CE10 | minor | OFFB-31 AC3 | "Names the counterparty as not a member" is a message text; "before it sends anything" needs a view of the wire. | Test the error code, and check absence of a request at P's connector log or proxy. |
| CE11 | minor | OFFB-31 AC6, AC7 | AC6 (empty attribute set) is not tied to off-boarding and traces only to AD-26, not to OB-R17; "no null pointer error in its log" is a log check. AC7 needs a way to make the Identity Provider unreachable for C only. | Trace AC6 to OB-R17 through the demo finding, or move it to a connector test list. State the setup for AC7 (test stack control). |
| CE12 | minor | QUESTIONS.md O10 | The row has 4 cells in a 7 column table (owners put under "Proposed answer", no "Why", "Level", "Affects", "Approver"); the question combines three questions (a, b, c) for three owner groups. O8 and O9 sit in the same table with 7 cells. | Put O10 in the owner table (5 columns, O1 to O7 style) or fill all 7 cells; split into O10, O11, O12. |
| CE13 | minor | ARCHITECTURE.md line 3, §1 and line 482 | Status text still says "requirements OB-R01 to OB-R16" and "AD-24 and AD-25 await the approver"; AD-26 and OB-R17 are not named there. AD-26 level "l1" while AD-24, AD-25 use "design" for new component behaviour. | Update the status sentences. Use "design" for AD-26 if it is component behaviour. |
| CE14 | minor | ADR-001 metadata against AD-26 | SEC ids differ: ADR names SEC-17, SEC-18, SEC-19; AD-26 names SEC-06, SEC-17, SEC-18, ARCH-31. Status says "Proposed" while AD-26 says "option B accepted by the approver". | Use one list in both places. Use one status wording (for example "chosen by the approver, validation pending"). |
| CE15 | minor | ARCHITECTURE.md AD-26 and AD-14, AD-09 | Naming clash: "catalogue" is the GA Catalogue in AD-14 (refuses issuers not Active) and the connector's catalogue in AD-26. "Fail closed" is the AD-09 term for off-boarding checks and is reused with a different effect. | Write "connector catalogue request" in AD-26 and say in one line that AD-09 does not apply to it. |
| CE16 | minor | OB-R17 and §9 bullet | Two time bounds in the text: "at the latest when the last ephemeral proof expires" and the existing §9 bullet (A15, m34) that "cannot act" is delayed by at most the proof lifetime. Same bound, written twice, once in the requirement and once as known limit. | Keep the bound in the requirement only as a measurable value, and let the §9 bullet point to OB-R17. |

Writing rules: no em dash and no en dash found in the added text (checked the diff of all seven files). Sentences are short and plain; ADR section 5 is thin but readable. Format of the criteria matches OFFB-30 (header, "Traces to", GIVEN lines with the trailing backslash, main and corner tags).

Verdict: not ready to validate; the design idea is sound, but fix the major findings CE1 to CE8 (traceability, requirement scope, status mismatch, owner assumptions, fair options, missing and untestable criteria) first.

## How each finding was handled (5 Dec 2026)

| id | Handled |
|---|---|
| CE1 | OB-R17 row in §10, AD-26 in the OB-R06 row; OFFB-31 in both README indexes, per-component and coverage tables (13 criteria: 10 main, 3 corner). |
| CE2 | OB-R17 rewritten: refines OB-R06, only the connector of an Active participant must refuse, defined refusal, measurable bound of 5 minutes, no step 2 pointer. |
| CE3 | Scope is "Offboarding or Offboarded" (the only statuses besides Active, AD-02); reason in the step 1 note (credentials already suspended at the mark). OFFB-31 AC9 tests Offboarding, AC10 an Active participant. |
| CE4 | AD-26 parts (a) to (c) marked assumed; O10 split into O10 (IAA), O11 (connector and IAA), O12 (contract-billing) in the owner table, each with a default and a fallback. Connector, attribute source and Contract Manager changes added to §2; mechanism added to §6. |
| CE5 | ADR options redone: A, B (B1 attributes filtered by status, B2 status read), C, D (connector that can terminate), E (status notice); comparison table; consequences for availability, load, roll-out, cache. |
| CE6 | Criteria added for both directions, a cached offering, two agents, forced off-boarding, Offboarding status; running transfers, the participant's own connector and A18 recorded as out of scope (story note, §9). |
| CE7 | Cold cache by default in the test configuration; AC13 checks the bound; the untestable "may" criterion removed; cache time is a test configuration value. |
| CE8 | Observation point: `endReason` on the Contract Manager's agreement read (AD-26 (c), O12, AC6). Setup: agreement ended in the Contract Manager but FINALIZED in the connectors (normal path), and a forced off-boarding (AC7). |
| CE9 | One code: 403 in the DSP error (assumed, O11). |
| CE10 | AC3 and AC4 check the code and the absence of a request at a proxy in front of P. |
| CE11 | AC11 traced to OB-R17 through the demo finding; AC12 states that the test stack makes the source unreachable. |
| CE12 | O10 to O12 in the five-column owner table. |
| CE13 | Status sentences name OB-R17 and AD-26; AD-26 level is design. |
| CE14 | One SEC list (SEC-06, SEC-17, SEC-18) and one status wording in ADR and AD-26. |
| CE15 | "connector catalogue request" in AD-26 and §6; AD-26 says AD-09 does not apply. |
| CE16 | The bound is in OB-R17 only; the §9 proof-lifetime bullet points to it. |

## Re-check (round 2)

Scope: commit a652ed4c against the first review. Counts checked by script: the criteria table sums to 172 main and 163 corner, 335 in total (322 plus 13), and the OFFB-31 file has AC1 to AC10 main, AC11 to AC13 corner, so the README row (10, 3, 13) is right. The story table total of 31 is right. No em or en dash was added in the revision.

| id | status or severity | evidence | proposed fix |
|---|---|---|---|
| CE1 | fixed | OB-R17 row and AD-26 in the OB-R06 row of §10; OFFB-31 in both README story and criteria tables, per-component table, OB-R06 and OB-R17 coverage rows. | none |
| CE2 | fixed | OB-R17 now refines OB-R06, names the connector of an Active participant, a defined refusal and a 5 minute bound; no step 2 pointer. | none |
| CE3 | fixed | Scope is Offboarding or Offboarded in OB-R17, AD-26, story and ADR; AC9 tests Offboarding, AC10 an Active participant. | none |
| CE4 | fixed | AD-26 (a) to (c) marked assumed; O10, O11, O12 each have owner, default and fallback; §2 rows and §6 bullet added. (A related gap remains, see CN3.) | none |
| CE5 | fixed | ADR options A to E with B1/B2, comparison table, consequences for availability, load, roll-out and cache (§6.4 to 6.7). | none |
| CE6 | fixed | AC1 to AC4 both directions and cached offering, AC7 forced, AC8 two agents, AC9 Offboarding; running transfers, own connector and A18 recorded as out of scope in the story note and §9. | none |
| CE7 | fixed | Cold cache is the stated default, AC13 checks the bound, the "may" criterion is gone, 5 minutes is a test configuration value. (AC12 still lacks a number, see CN8.) | none |
| CE8 | partly | `endReason` and PARTICIPANT_OFFBOARDED appear in no OpenAPI file (grep over the spec: only ARCHITECTURE, QUESTIONS, ADR, AC); the "agreement read" of the Contract Manager is not a named operation or in the interface list. Setup is now stated, but AC7 does not say who is provider and who starts the transfer. | See CN4. State provider and consumer in AC7. |
| CE9 | fixed | One code, 403, in all criteria and AD-26, assumed under O11. | none |
| CE10 | fixed | AC3 and AC4 check the code and no request at a proxy in front of P. | none |
| CE11 | fixed | AC11 traced to OB-R17 via the demo finding; AC12 states test stack control; log check removed. | none |
| CE12 | fixed | O10 to O12 in the owner table, five columns, one owner group each. | none |
| CE13 | fixed | Line 3 names OB-R17 and AD-26; AD-26 level is design. | none |
| CE14 | fixed | SEC-06, SEC-17, SEC-18 in ADR and AD-26; one status wording. | none |
| CE15 | fixed | "connector catalogue request" in AD-26 and §6; AD-26 says AD-09 does not apply to (b). | none |
| CE16 | fixed | §9 proof-lifetime bullet points to OB-R17 for the connector bound; the number lives in OB-R17. | none |

| id | severity | finding | proposed fix |
|---|---|---|---|
| CN1 | major | B1 (the attribute source returns no attributes for a participant that is not Active) collides with AD-22: the Identity Provider derives `participantRoles` from the same attributes, and "no attribute gives both roles, so both checks run" (OB-R14). A repeat attempt on an Offboarding participant (OB-R07, the way out of INTERRUPTED) then reads roles from an empty set, so a consumer-only participant gets the catalogue check too, and a provider-only one gets the contract check. Also OB-R14 outcomes, OFFB-5/OFFB-9 repeats and OFFB-20 screens that read roles are changed with no criterion. | Either say the roles are read before the filter (or from a stored value) and add a criterion for a repeat attempt on a consumer-only participant, or drop B1 for B2 (status read at the connector). Name the interaction in AD-26 and AD-22. |
| CN2 | major | AD-22 allows an Active participant with no identity attribute ("or no attribute"). AD-26 (b) and AC11 refuse every counterparty with an empty attribute set, so an Active participant without attributes is refused by the connector: a regression for Active business, against the story title ("not Active"), OB-R17 and the availability driver. AC10 only covers an unspecified Active D. | Decide: Active participants always hold a member attribute (state it, and which one), or the extension checks status explicitly (B2). Add a criterion for an Active participant with no role attribute (must be served). Reword AC11 to match. |
| CN3 | major | B1 is sold as "no new call on the data path", but the Security Attributes Provider does not own the status (AD-02: Identity Provider, scope `participant:offboard`). To return nothing for a non-Active participant it must read or receive the status. That dependency, its latency and its failure are not in §2, §5 interfaces, §6 or the ADR consequences. | Add the interface (Security Attributes Provider reads participant status from the Identity Provider, or status change pushes the attribute removal), with owner question in O11 and cost in ADR §6. |
| CN4 | major | Traceability: the new contracts are not in step 2 files. The DSP refusal (403), the connector's read of the attribute source and the Contract Manager agreement read with `endReason` have no interface id (I-number), no OpenAPI change and no row in the interface coverage tables of the two READMEs; README 03 states "every interface (15) is covered". AC6 and AC7 therefore test an operation the spec does not define. | Add an interface id and an OpenAPI change (agreement read, `endReason` enum) in step 2, list it in both README interface and operation tables, and trace AC5 to AC7 to it. |
| CN5 | minor | Stale text in the READMEs: 03 "30 stories", "Every requirement (16, OB-R16 added...)"; 04 "Every requirement, OB-R16 included" (line 81) and the "Coverage result" still ends at 322 criteria (162 main, 160 corner) with no 335 (172, 163) statement; the BP-OB.05 and failure exit tables do not list OFFB-31; OB-R07 and OB-R16 coverage rows do not list OFFB-31 AC9 and AC7 although those criteria trace to them. | Update the counts (31 stories, 17 requirements, 335 criteria), add a first line in "Coverage result", add the BP-OB.05 row and the OB-R07 and OB-R16 cells. |
| CN6 | minor | AC7 is ambiguous: "the connector of P sends a transfer request on B to the connector of C" does not say whether P is provider or consumer; a transfer request normally comes from the consumer. Its second THEN (B shown as ended) repeats AC6 for a different setup without saying whether the shown end is derived on read or recorded. | State roles in AC7; say the end is derived on read (as AC6) so the two agree. |
| CN7 | minor | OB-R17 bound is 5 minutes after the status change, but the time for the attribute source itself to reflect the status (propagation from the Identity Provider) is not bounded; AC13 starts the clock at T1 and so hides it. | Say the source reflects the status at once (or add its delay to the 5 minutes) in AD-26 (b) and AC13. |
| CN8 | minor | AC12 "within its request time limit" has no number, so a tester cannot fail it; AC10 "starts as before this enabler" has no observable. | Give the time limit as test configuration (for example 5 seconds) and state the observable for AC10 (negotiation reaches REQUESTED then the next state of an existing happy path test). |
| CN9 | minor | AD-26 (a) says DSP "passes the Tier 2 mTLS check with OCSP" but no criterion checks it (O10 default assumed yes), so lock one has no test and AC1 to AC10 would pass with IAA bypassed; this is fine if intended, but the spec never says the criteria test lock two only. | One sentence in the story note: the criteria test the second lock alone (revocation bypassed or cached out), lock one is O10. |

Verdict: the 16 original findings are fixed except CE8 (partly), but the B1 choice introduces two design conflicts with AD-22 (CN1, CN2) plus an undeclared status dependency (CN3) and undefined contracts (CN4); fix these before validation.

## How the re-check was handled (5 Dec 2026)

| id | Handled |
|---|---|
| CE8 | The Contract Manager part is dropped from AD-26: no new interface. The end of such an agreement shows only as refused transfers; showing it in the Contract Manager is a suggestion to its owners (O12, not assumed) and a §9 known limit. AC6 (former AC7) states provider, consumer and who sends the transfer request. |
| CN1, CN2, CN3 | B1 rejected (recorded in ADR-001 §4); B2 chosen: the connector reads the participant status through the existing I9 (getParticipantStatus). Attributes are not touched, so AD-22 and OB-R14 are unaffected and an Active participant without attributes is served (AC10). The dependency on the Identity Provider is in §2, §5 I9, §6 and ADR-001 §6. |
| CN4 | No new interface: the status read is I9, extended to connector callers; the refusal is a DSP error, not a new operation; the Contract Manager is not changed. |
| CN5 | README statements updated to 17 requirements; OB-R07, OB-R16 and I9 rows list OFFB-31; criteria totals 171, 163, 334. |
| CN6 | AC6 names provider C, consumer P, and P's connector as sender. |
| CN7 | The status changes in the call that sets it (AD-02); the only delay is the 5-minute cache (§6). |
| CN8 | AC11 has a number (3 seconds, from a 2-second time limit); AC9 has observables (200 and the negotiation state). |
| CN9 | Story note: the criteria test the second lock only; the revocation lock waits for O10. |

## Re-check (round 3)

Scope: commit 4247e7e3 against round 2. OFFB-31 now has AC1 to AC9 main and AC10 to AC12 corner (12). The criteria table sums to 171 main, 163 corner, 334, and the README row (9, 3, 12) is right. No em or en dash is in the added text of the commit.

| id | status | evidence |
|---|---|---|
| CE8 | fixed | Contract Manager part dropped from AD-26 and §2; AC5 and AC6 observe only the 403 and the absence of a transfer process; O12 is a suggestion, §9 states the known limit. |
| CN1 | fixed | B1 rejected in ADR-001 §4; B2 reads status via I9, attributes untouched, so AD-22 and OB-R14 are not affected. |
| CN2 | fixed | AD-26 (b) and AC10 serve an Active participant without attributes; no attribute-based refusal remains. |
| CN3 | fixed | Dependency on the Identity Provider is in §2, §5 I9 (connector caller added), §6 and ADR-001 §6.4 and 6.5, with owner question O11. |
| CN4 | fixed | No new interface is needed: I9 is reused and the refusal is a DSP error; the new caller is in the I9 row. OFFB-31 is listed under I9 in README 03 and OB-R17 traces to I9. |
| CN5 | partly | Counts and coverage rows are right (171, 163, 334; OB-R06, OB-R07, OB-R16, OB-R17, I9). Stale text remains: README 03 and 04 still say "30 stories" while the table has 31, and the README 04 "Coverage result" line still says 315 criteria. Minor. |
| CN6 | fixed | AC6 names provider C, consumer P, and P's connector as sender; the derived-end THEN is gone with the Contract Manager change. |
| CN7 | fixed | AD-26 and ADR-001 state that the status changes in the same call that sets it (AD-02), so the only delay is the 5-minute cache; AC12 starts at T1. |
| CN8 | fixed | AC11 has 3 seconds (2 second limit plus margin); AC9 has observables (200, negotiation state REQUESTED or later, not TERMINATED). |
| CN9 | fixed | Story note: the criteria test the second lock only, the revocation lock is O10. |

New findings from the commit:

| id | severity | finding | proposed fix |
|---|---|---|---|
| CR1 | major (borderline) | OFFB-31 AC10 cannot be failed on its own words: "200 or the refusal of its own access policies, never 403 for membership". A refusal of C's own access policies is also a 403 in the DSP error, so a tester cannot tell a membership 403 from a policy 403. | Name the observable: the problem detail or reason of the membership refusal (for example a fixed type or text in AD-26), or say AC10 expects 200 for a catalogue request when C's policies allow it. |
| CR2 | minor | README 03 and 04 still say "30 stories" and README 04 "Coverage result" still ends at 315 criteria (see CN5). | Update to 31 stories and 334 criteria. |

Leftovers checked: B1 appears only in ADR-001's rejected option and in the JOURNAL history; endReason appears only in O12 and this review; "attribute source" appears only in the ADR rejected text and the JOURNAL. No contradiction found with AD-02, AD-09, AD-19, AD-20, AD-22, OB-R07, OB-R14, OB-R16 or §9.

Verdict: CE8 and CN1 to CN4, CN6 to CN9 fixed, CN5 partly, no blocker; one borderline major (CR1, untestable AC10) to fix before validation.

## How round 3 was handled (5 Dec 2026)

| id | Handled |
|---|---|
| CR1 | AC10 now gives C an offering whose access policy allows every participant and expects 200 with it, so a membership refusal can no longer pass. |
| CR2, CN5 | "30 stories" and "315 criteria" updated to 31 stories and 334 criteria (171 main, 163 corner). |
