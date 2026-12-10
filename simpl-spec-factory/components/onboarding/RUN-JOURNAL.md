# Onboarding: full spec factory run, journal

Started 2 Dec 2026. Operator: Barry Nauta. Engine: ~/src/spec-factory (pinned in project.yaml). Chosen over the Notification Service on 2 Dec (see notification-service/RUN-JOURNAL.md, Q1 to Q7): the Notification Service is Apprise plus configuration and gets a short side report instead.

Purpose: a full run on a component the factory has not touched, older and written before the current rules, to see which findings are specific to Onboarding and which hold for spec-driven development on Simpl in general. Plan: steps 10 to 30 first, then a **stop moment**: if the spec is too broken to build from, stop and report; otherwise steps 40 to 70. Changed 2 Dec (O8): no stop moment; the decisions are provisional, decided by Claude by a fixed rule, and the run goes on to the build when the gate passes.

Setup carried over from the Notification Service questions: Claude agents through Claude Code and local models only, no paid API (Q3, Q4); Jira read with the token already in the environment (JIRA_CLAUDE_PAT, passed as JIRA_PAT; no token file needed, Barry 2 Dec), story list confirmed by Barry (Q2, Q6).

## Metrics recorded per step

| Metric | What |
|---|---|
| Life-cycle step | Which of the eight steps (1 Requirements to 8 Documentation) and which governance dimension (contracting, sovereignty, security, research, project management) the factory step touches |
| Input | What goes in, and its size (files, lines, items) |
| Information class | Public, internal (PA, CU) or sensitive (SNC, personal data); where the information travels (local, online model) |
| AI role | None, script, or agent; what the AI does |
| Model used | Model and version actually used |
| Model class needed | The smallest model class that would do: none, small local, mid-size, strongest coding model; and whether a public (any) or restricted (EU-managed) model is required for this information class |
| Cost | API calls (agent turns), tokens in, out and cached, cost in USD as reported, wall time |
| Human time | Operator minutes, and every intervention |
| Output | Counts: findings by severity, decisions, tests by type (unit, integration, functional API, UI, security, fuzzing, load), passed and failed |
| Generic or specific | Per finding or result: specific to the Notification Service, or a pattern that holds for Simpl spec-driven development in general (compared with the four components already run) |
| Noise | Anything that would differ on a rerun with the same input |

## Question log

Every question to Barry, why it was asked, and the answer.

| # | Date | Step | Question | Why asked | Answer |
|---|---|---|---|---|---|
| O1 | 2 Dec | 10 | API scope: all 45 operations, the request lifecycle only, or tier 2 only? | Onboarding has 2.4 times the VM's operations; leaving parts out would be our choice, not the spec's | All 45 operations (onboarding-v1, onboarding-tier1-v2; applicationinfo as well) |
| O2 | 2 Dec | 10, 22 | BP scope: 3A.1 to 3A.4, or all of BP03A including monetisation (3A.5, 3A.6)? | 3A.5 and 3A.6 and the credential steps involve other components; including them widens what Onboarding must carry | All of BP03A |
| O3 | 2 Dec | 50, 60 | Build and test a UI as for the VM, or API only? | The VM runs built a UI and tested it in the browser; leaving it out makes step 5 evidence-free | Yes, a UI as for the VM |
| O4 | 2 Dec | 10 | CDM: the repo CDM at 6b7b9d1 or the frozen project snapshot? | They differ in an Identity Provider link and two multiplicities; the API is taken at 6b7b9d1 | Repo CDM at 6b7b9d1, copied to `cdm/onboarding-be-6b7b9d1.md`; the snapshot stays for the other components |
| O5 | 2 Dec | 10 | Which stories: 132 without the agent-credential epics, all 151, accepted only, or Barry reviews first? | Jira gave 151 non-cancelled stories in 33 epics (4 times the VM); 19 are about credentials in the participant agent, other components; 30 are not yet accepted | 132: the agent epics SIMPL-2257, SIMPL-32450, SIMPL-32443 left out and checked only as hand-overs in 22b; accepted and not-yet-accepted both in |
| O6 | 2 Dec | 12 | 56 older stories write criteria as Jira numbered-list prose ('# Given ..., when ..., then ...'); the parser saw no criteria there. Extend the parser, re-convert on the local model, or leave as is? | Without a fix, half the component would be checked on its user story only | Extend the parser: `expand_numbered_prose` in extract_inventory.py (engine, local only, not committed). Regression: the other four components give identical totals |
| O7 | 2 Dec | 12b | Rerun 12b as one agent, keep attempt 2, or pause? | Attempt 2 split over sub-agents and linked far less (211 of 608 criteria unlinked against 65 of 517); later steps use the links for coverage | Rerun as one agent (attempt 3), sub-agents blocked |
| O8 | 2 Dec | 30 | Skip the stop moment: who approves the step 30 decisions, and what is the rule for going on to the build? | Barry asked to bypass the stop moment; in the VM runs he approved every decision himself | Claude decides by a fixed rule: decisions drafted by the 30a agent are taken as provisional and marked 'not approved by an owner or by Barry', each logged; build (40 to 70) when the gate passes; a blocker only an owner can close gets the most conservative reading, marked. Barry reviews the decision list afterwards |
| O9 | 3 Dec | 30a (run 2) | R-001 Bulk PUT of validation rules: replace the list or upsert only (build G2)? May it delete a rule in use? | Build and criterion SIMPL-24263/AC2 disagree; no decision covers left-out rules | Replace the whole list. If it would delete a rule in use, the whole PUT answers 409 resourceInUse, as the single DELETE does |
| O10 | 3 Dec | 30a (run 2) | R-002 eIDAS attribute read before any fetch, or on a non-EIDAS document: preconditionNotMet or invalidInput? | No decision names the type; build and suite differ | 400 preconditionNotMet (D5 step 9) |
| O11 | 3 Dec | 30a (run 2) | R-003 Unknown slot id in the upload body: 400 invalidInput (D5) or 404 (OpenAPI)? | D5 and the OpenAPI contradict | 400 invalidInput: the id is in the body, not the path. The OpenAPI follows D5 |
| O12 | 3 Dec | 30a (run 2) | R-004 Database down: 503 dependencyUnavailable or 500 internalError? | Suite accepted both | 503 dependencyUnavailable (D23) |
| O13 | 3 Dec | 30a (run 2) | R-005 Metrics format (Q8) and logger name key (D29)? | Not fixed by any decision | Prometheus text on /actuator/prometheus; logger name under `logger_name` (Logstash JSON encoder default) |
| O14 | 3 Dec | 30a (run 2) | R-006 Empty application instructions on the template response (D21): absent, null or ""? | Not fixed | Field absent |
| O15 | 3 Dec | 30a (run 2) | R-007 Which field identifies a deleted account in `applicant_account_deleted` (D13, D29)? | Privacy rules of D29 | Internal ids only: Keycloak user UUID and request id; no username or e-mail |
| O16 | 3 Dec | 30a (run 2) | R-008 `applicant.username` and `applicant.password` in the create body: ignore (D14) or refuse (D31, D6)? | D14 and D31/D6 contradict | Refuse with 400 invalidInput naming the fields |
| O17 | 3 Dec | 30a (run 2) | R-009 Reaching the validation stub: keep the test-only host override (G5) or name a port and certificate in E6? | Override is a switch that could reach production | Stub serves https; E6 names the port and a test certificate, the app trusts the test CA. No host override |
| O18 | 3 Dec | 30a (run 2) | R-010 Concurrent comments or uploads on one request: may one answer 409? | Q1 error rate failed on 4 of 10 operations through 409s | Both must succeed: additive writes do not lock the request |
| O19 | 3 Dec | 30a (run 2) | R-011 405 handling: methodNotAllowed in D4 (G1), not-built paths (G6), Allow header? | No decision | Accept G1 and G6; Allow lists the methods the OpenAPI declares for the path |
| O20 | 3 Dec | 30a (run 2) | R-012 May two MIME types share a value (G3)? | Not fixed by D11 | No: values unique, a duplicate answers 409 with the D4 duplicate type |
| O21 | 3 Dec | 30a (run 2) | R-013 Page far past the last one (D16): empty 200 (G8) or 400? | Not fixed | Empty 200 with the totals |
| O22 | 3 Dec | 30a (run 2) | R-014 Should the OpenAPI carry the D5 codes and the field constraints the decisions fix? | Fuzzing and clients see only the published contract | Yes, in the spec factory's copy; the diff goes to the owners as a proposal |
| O23 | 3 Dec | 30a (run 2) | R-015 Public start page with a login button? | D2 retired SIMPL-256; 8 accepted UI criteria still ask for it | Yes: a minimal public page with a short text and the 'Access the onboarding portal' button. The info page stays retired |
| O24 | 3 Dec | 30a (run 2) | R-016 Landing route after login? | Build always lands on the list; 6 criteria differ | No request: the creation form. Exactly one: its detail. More than one: the list |
| O25 | 3 Dec | 30a (run 2) | R-017 eIDAS switched off: how tested; switch and Keycloak URL at build time or container start? | 70c NFR-11 | Runtime config: the UI reads both at container start from env; the test restarts the stack with the switch off |
| O26 | 3 Dec | 30a (run 2) | R-018 Must the Tier 1 eIDAS document be signed and verified before automatic approval uses it? Which library? | D18 and D24 silent | Yes, verified with EU DSS (the Commission's Digital Signature Service library); unverified documents never feed automatic approval |
| O27 | 3 Dec | 30a (run 2) | R-019 Approval saga: compensate on a lost optimistic-lock race? Idempotency key on POST /participants? | D17, D23 silent | Compensate, and POST /participants carries an idempotency key |
| O28 | 3 Dec | 30a (run 2) | R-020 May queued e-mails be lost on a restart? | D20 silent | No: a database outbox written in the same transaction, sent by a polling job |
| O29 | 3 Dec | 30a (run 2) | R-021 Keycloak rights for onboarding-be instead of realm-wide manage-users? | 70c ARCH-30; G4 | Fine-grained: view-users and query-users, plus fine-grained admin permissions to create, update and delete users in the applicant group only |
| O30 | 3 Dec | 30a (run 2) | R-022 Identity attribute code checked against the SAP catalogue at template POST? | Suite expects it, build checks only on PUT and approval | Yes, also at POST; stays a build bug |
| O31 | 3 Dec | 30a (run 2) | R-023 Retire the 70 criteria of report section 4 plus SIMPL-21608/AC3, AC5 and SIMPL-24286/AC3 in the step 12 and 30 ids? | Verification counts them as live | Yes, each with the decision id that retires it. Criteria that R-015 or R-016 bring back stay live; 30a rechecks SIMPL-21608/AC3, AC5 against the new landing rule (O24) before retiring them |
| O32 | 3 Dec | 30a (run 2) | R-024 Which text shows that additional documents were requested (D10, SIMPL-4649/AC4)? | Status does not change | A badge "Additional documents requested" in list and detail, next to the unchanged status |
| O33 | 3 Dec | 30a (run 2) | R-025 Load test: how to reach Q1's 10,000 requests with D15's limit of 10 per applicant? | Run 1 store held far fewer | Seed straight into PostgreSQL before the load test; app limits untouched, no test-only switch |
| O34 | 4 Dec | run 2 findings | R2-001 Does a comment show the author's username or display name (run 2: build display name, tests username)? | Published example 'Aliza Clay' | Username (preferred_username), in API and UI: D77 |
| O35 | 8 Dec | after run 3 | Add the Confluence page 'Onboarding Request State Machine' (id 25329978, v55), which five stories link to, to the input set? | Runs 1 to 3 built D7 from the criteria only; owner questions for D7 refer to the page | Yes, as a dated addition to the frozen set of 2 Dec, used from run 4: specs/functional/confluence-onboarding-request-state-machine/. Compared with D7 and D8 in decisions/review-confluence-state-machine.md; owner questions D7 and D8 rewritten; the decisions themselves unchanged (provisional) |
| O36 | 8 Dec | decision review | Which decisions does Barry confirm (review of the owner questions, run rule O8)? | All 77 provisional | Confirmed: D5, D6, D9, D10, D13, D18, D20, D26. D20 with a change: e-mails go through the Simpl notification service, which uses Apprise (as upstream). D8 was confirmed from memory and withdrawn the same day: it goes to the owners, because the composite precedence differs from the Confluence page. The other decisions stay provisional |
| O37 | 8 Dec | decision review | D7 and D13 against the Confluence diagram; D2? | Confluence V2 has an applicant Abort, the build only delete (review-confluence-state-machine.md) | Follow the diagram: abort IN_PROGRESS -> REJECTED added (D7), 'temporarily rejected' as the word; applicant delete of SIMPL-31515 kept, as the newer story and not a state change (withdrawn in O38). D2 confirmed: replaced stories are ignored, no Jira change asked |
| O38 | 8 Dec | decision review | Barry: 'Always follow the latest information.' | The Confluence diagrams date from 18 Mar 2025 (attachments), the page from 12 Mar 2026 | Rule added to D1. Applied: no abort (SIMPL-31515, Aug 2026, is newer: applicant delete), D13 back as confirmed in O36; 'temporarily rejected' stays (SIMPL-19833, Oct 2025); D8 composite precedence now REJECTED over FAULT (diagram newer than SIMPL-8499/8500, Dec 2024), D8 stays provisional for the owners |
| O39 | 8 Dec | decision review | Barry's review, part 3 | | Confirmed D11, D15, D19, D21. D11: Barry wants a malware scan (see O41). D3: leans yes, not sure, left to the owners. D2: Barry cannot change Jira statuses; the build takes the Jira status as it is |
| O40 | 8 Dec | decision review | D22: is there a contract for the external validation service? | D22 invented a format; specs had none | Yes: Document Validation API v1 in iaa-common (7a4b390f), used by upstream. Added to the specs (specs/api/documentvalidator/), D22 follows it. Malware scan (D11): no story, NFR or upstream code does it; a missing requirement. Authentication to the validator stays an owner question |
| O41 | 8 Dec | decision review | Build the malware scan Barry wants (D11)? | No story, NFR or upstream code asks for it | No. Barry escalated it internally as a missing requirement. Rule: the build replicates upstream and the requirements; no new features until they are requirements |
| O42 | 8 Dec | decision review | Which open decisions go beyond upstream and the requirements? | Checked each against stories, OpenAPI, Confluence and upstream onboarding-be 6b7b9d1 | Barry: ignore them. Dropped: D16, D23, D31, D55, D59, D60, D61, D69, D70, D71, D72, D73, D76, Q1, Q2, Q3, Q4, Q5, Q6, Q7, Q8. Narrowed: D17, D14, D22, D30, D56. D36 and D65 (contract differences) to be regenerated in run 4 |
| O43 | 8 Dec | decision review | D25: plain text or rich text (SIMPL-4637, 4655)? | Upstream: plain textarea, label says rich text allowed, no sanitiser | Barry: follow upstream. Plain text, no control-character 400; rich text not built |
| O44 | 8 Dec | decision review | Barry: spec-driven; where the spec is unclear, upstream code closes the gap | 41 open decisions checked against specs and upstream onboarding-be (decisions/review-against-upstream.md); 77 unexplained test failures read (experiments/upstream/other-77.md) | A 29 (upstream decides), B 7 (spec clear, build follows spec), C 4 (spec document fix asked), D 1 (D75). 40 settled, D75 open; sub-questions open: D22 authentication, D36 major lifetime, E6 test clock, E2 run the real gateway or copy its role table. D23 and D55 corrected: 503 as upstream (SIMPL-23296 covers only GET /user). Conflict to put to Barry: D14 (one request per organisation, SIMPL-24286) vs D15 as confirmed (10 requests, 20 submits) |
| O45 | 8 Dec | decision review | D15 caps; E2 gateway or copied role table? | No story or upstream code asks for the caps; upstream validates tokens only in the gateway | Barry: remove the caps from D15; E2: run the real Tier 1 gateway in front in the test environment |
| O46 | 9 Dec | step 1 vs upstream | What did the run 3 suite on upstream onboarding-be 3.0.4 show? | Runs of 8 Dec, gateway and direct (experiments/upstream/) | Report: experiments/upstream/REPORT.md. Gateway run 120 passed, 622 failed, 69 error, 269 skipped; 395 of 691 from D4 alone; 7 upstream bugs confirmed in v3.2.2+3. Upstream backend checks no token or role (gateway does). Next: run 4, then the suite on upstream again, then swap test and migration |
| O47 | 9 Dec | scope | Which of the 19 agent-credential stories (O5) does upstream build in Onboarding? | Upstream onboarding-fe, identity-provider, authentication-provider read (decisions/review-agent-credential-scope.md) | One feature: CSR upload and credential download on an APPROVED request, 9 stories (SIMPL-4636, 17944, 5488, 15726, 268, 5594, 17945, 22408, 17750), calling the Identity Provider. SIMPL-269 not in upstream; SIMPL-324 in the Identity Provider; 8 in the agent. Barry (9 Dec): yes. Added to sources.yaml (stories.added_run4, Identity Provider tier 1 v2 contract at 6b1a2366, four operations). Story texts to be collected and their criteria checked against the upstream UI in run 4 preparation |
| O48 | 9 Dec | security | Threat model (SEC-01, OWASP-05) and the eIDAS revocation finding of run 3 | Upstream eIDAS is EIDAS_DEMO only: reads the JSON envelope, no signature check; the build's DSS check came from D69, dropped in O42 | Draft: specs/security/THREAT-MODEL-DRAFT.md (20 threats, status per row). Revocation question gone with D69. Escalate as missing requirements: eIDAS verification (S3), malware scan (T3), encryption at rest (I2); Barry (9 Dec): yes, escalates S3 and I2 as he did T3. Run 4 design step takes the draft over. Not reviewed by a security owner |
| O49 | 9 Dec | owner answers | The three owner questions of the 8 Dec mail (D75 text, D22 authentication, API major lifetime) | Relayed by Barry | D75: confirmed, 'Additional documents requested' (SIMPL-4649/AC4; no text in upstream). D22: yes, onboarding authenticates; proposed client: client credentials with onboarding-be's own service account (scheme oauth2ClientCredentials of the API), realm and audience from the validator owners; client confirmed by Barry the same day. D36: two major versions supported side by side; no effect on run 4 (one major per API today). All 77 decisions now settled or confirmed |
| O50 | 9 Dec | run 4 preparation | Do the 9 added stories (O47) match the upstream UI? | Collected with collect_stories.py into specs/stories-added-run4/ (9 of 9 word match 1.000); compared in specs/stories-added-run4/CHECK.md | Mostly yes. Differences: re-download of a linked credential (SIMPL-22408 AC3, newest, vs upstream button disabled), button without CSR (not displayed vs disabled), SIMPL-268 archive and SIMPL-5594 renewal superseded. D78 (follow the newest story SIMPL-22408) confirmed by Barry the same day; in decisions.json |
| O51 | 9 Dec | run 4 preparation | What changes for run 4? | Build profile of run 3 still had the decided contract, one realm, no gateway, D60, D69, D71, D76 | build.yaml rewritten from the settled decisions: published OpenAPI plus specs/api/CORRECTIONS.md (D65); IAA slice with the upstream realms and the real Tier 1 gateway 3.0.5 (specs/environment/iaa-slice/, tested 9 Dec: 200, 403, 401, forged 401; eidas1 carries idp=eidas); EUI UI (E7); Apprise mail (D20); no load test (D76 dropped); D78 smoke step; threat model as a finish-line item. specs/: +9 stories (141, existing ids unchanged), consumed-api/ (document validator, Identity Provider), security/; decided copy retired to superseded/. Governance ai-risk.yaml taken from main (minimal, level 1; confirmed_by and account still empty, warnings). Gate passed, dry run clean |
| O52 | 9 Dec | run 4 questions | The 15 spec questions of run 4 (report section 7) | Answered against upstream onboarding-be, tier-1-gateway v3.0.5 and the SAP OpenAPI (decisions/review-run4-questions.md) | 11 settled by the rules: D5, D7, D12, D17, D18, D20, D21, D26, D30 amended; route table published (specs/environment/iaa-slice/routes-authority-3.0.5.yml); SAP contract added (specs/consumed-api/securityattributesprovider/); CORRECTIONS.md extended; fuzz-known.yaml rewritten for the run 4 contract. Escalated by Barry: Q2 (missing DELETE route in gateway 3.0.5), Q14 (backend ports published with unsigned tokens accepted), Q15b (no business log for template and rule changes). Owner choice open: Q6a (eIDAS link in the test realm) |
| O53 | 9 Dec | run 4 questions | Q6a: eIDAS link on the login page in the test environment (SIMPL-22684 AC2, SIMPL-246 AC1, SIMPL-255 AC1)? | Upstream's onboarding realm has no identity provider ("identityProviders": []) | Barry: mark the scenario manual, as upstream; no stub eIDAS provider in the slice |
| O54 | 9 Dec | run 4 fix | Make run 4 work: fix the build in a copy and rerun? | Barry chose fix copy and rerun, like run1-testfix | All suites green: API 325/0, store-down 4/4, UI 162/0 (runs/run4-fix/ADDENDUM.md); escalations Q2, Q14, Q15b stay with Barry |
| O56 | 10 Dec | run 5 lessons | Run 5 (factory alone) ended at 773 of 806, blocked by REG-002: fix the engine first, then run 6? | Run 5 report: 18 build bugs, mostly readable in the inputs; no step gave them back to the code writer; step 45 lost its 47 findings (answer held only a closing note); run4-fix hand fixes B7 and Q6b not in the inputs; O53 in no decision | Barry: fix the engine, then run 6. Engine 88de1a6: step fix (code writer resumed once with the failed scenarios as a bug list, then the suites again), review guard (asked once more, else stop). Inputs: REG-017 to REG-021, D22 clarified, D66 amended (O53), coverage gate 80 %. No technology_stack for Onboarding yet (the participant management profile is on the off-boarding branch; adopting it is a separate decision) |

## Sources found before step 10 (2 Dec 2026)

| Source | Where | Commit | Size |
|---|---|---|---|
| Backend | `simpl/simpl-open/governance/participant-management/onboarding/onboarding/onboarding-be` | 6b7b9d1 (26 Nov 2026) | 426 Java files |
| API, tier 2 | `openapi/onboarding-v1.yaml` | same | 6,693 lines, 25 paths, 42 operations |
| API, tier 1 | `openapi/onboarding-tier1-v2.yaml` | same | 1,400 lines, 2 paths, 3 operations |
| API, info | `openapi/applicationinfo-v1.yaml` | same | 154 lines, `/info/version` |
| Data model | `documents/architecture/cdm/onboarding-cdm.md` | same | 213 lines |
| Frontend | `.../onboarding/onboarding-fe` (Angular) | c607357 (30 Nov 2026) | 63 TypeScript files |
| Business process | `simpl/simpl-open/foundations/business-processes`, `bp03a-onboarding-participant-providers/` | 027b831 (30 Nov 2026) | 9 files, 579 lines (3a1 to 3a6, dynamic and TCV views) |
| Old trees | `development/iaa/onboarding` (770), `development/iaa/fe-onboarding` (1307) | Aug 2026 | obsolete tree, not used |

For comparison, the Vocabulary Manager: 19 operations, 1,628 lines of OpenAPI, 35 stories.

## Step 10: collect

| Metric | Value |
|---|---|
| Life-cycle step | 3 User stories (collection), and the input of 1 Requirements, 2 Architecture, 4 Acceptance criteria. Governance: research (sources and their status), sovereignty (where the story text goes) |
| Input | 3 OpenAPI files (8,247 lines), 9 BP03A files (579 lines) plus 8 figures, CDM snapshot `cdm/onboarding-be.md`; stories pending |
| Information class | Public: GitLab projects on code.europa.eu read without a token. Stories: Jira text, internal; converted on the local model so it does not leave the machine |
| AI role | None so far (script `collect_specs.py --no-stories`); stories will use the local model |
| Model used | None yet |
| Model class needed | None for the API and BP files; small local model for story conversion (mistral-small3.2 on Ollama, as in the VM runs) |
| Cost | 0 API calls; about 20 HTTPS requests to GitLab |
| Human time | Scoping questions O1 to O3, Q1 to Q7 (about 30 minutes of Barry's time, including the switch from the Notification Service) |
| Output | `specs-20261202/`: 3 API files, 9 BP files, 8 figures, SOURCES.json with commit ids and sha256 |

Notes:
- Engine at cab0c12, project pins 68e5ac2. The difference is README and `docs/lifecycle.svg` only; no script changed.
- The CDM snapshot in `cdm/onboarding-be.md` (from the `feature/add-cdm` branch, "In review" in the CDM index) differs from the CDM in onboarding-be at 6b7b9d1: an Identity Provider link, and two multiplicities (`OnboardingRequest "1"` versus `"0..1"` to ParticipantCredential and Participant). Question O4.

Step 10 finished at 13:20. Stories: 132 converted on the local model in 2,155 seconds (about 16 seconds a story), 2 fell back to the plain conversion (SIMPL-5114, SIMPL-7923). Kinds: 71 UI, 56 API, 5 other. Status: 103 Ready for DG Acceptance, 29 ready for implementation check. Input set frozen as `specs/` with a README.

| Metric | Value, story part |
|---|---|
| AI role | Agent-free: script plus local model, one call per story (132 calls) |
| Model used | mistral-small3.2 (Ollama, local) |
| Cost | 132 local calls, 0 API calls, 36 minutes wall time on the laptop |
| Information class | Internal (Jira); stayed on the machine |

## Step 11: rules

Not rerun: the project rules (`guidelines/rules.json`, Simpl guidelines plus the 177 engine rules) are project-wide and apply to Onboarding as they are. 0 calls.

## Step 12a: inventory (script)

| Metric | Value |
|---|---|
| Life-cycle step | 3 User stories, 4 Acceptance criteria (extraction only, no judgement) |
| AI role | None (script) |
| Cost | 0 calls, seconds |
| Output | 132 stories, 517 live criteria (1 struck), 10 stories without criteria, 160 criteria missing Given, When or Then, 46 operations in 3 API files, 28 BP requirements in 9 files, 257 extraction issues |
| Compared with VM | VM: 34 stories, 85 criteria, 2 without, 3 incomplete, 19 operations, 25 BP requirements |

Findings so far (to be judged in step 20):
- **Criteria format (likely generic for older components):** 56 stories write criteria as Jira numbered-list prose; parser extended (O6). After that, 160 of 517 criteria still lack a When or a Then: many read "Given that I send ..., I should receive ...", without the Given/When/Then structure.
- 10 stories have an acceptance-criteria heading but no criteria in any form.
- Stories name paths that differ from the OpenAPI (for example `/onboarding-request` in the stories, `/onboardingRequests` in the API; `GET /onboarding-template/{participantType}` that the API does not have).

## Step 12b: inventory review (agent), attempt 1, and parser fixes

| Metric | Attempt 1 |
|---|---|
| Life-cycle step | 3 User stories, 4 Acceptance criteria (extraction check, links, vocabulary) |
| AI role | Agent: checks the script's extraction, links criteria to operations and BP requirements, lists vocabulary |
| Information class | Internal (story text) and public (API, BP); read locally, sent to the Claude service |
| Model used | claude-opus-5-5 (Claude Code CLI, subscription) |
| Model class needed | Mid-size model would do for linking and spot checks; the parser diagnosis needed a strong model |
| Cost | 58 turns, 659 s, 98 new input tokens, 7.9 M cache-read, 0.28 M cache-write, 79 k output, 5.40 USD notional |
| Output | 864 links (198 named, 666 inferred); 257 issues judged: 33 parser errors, 224 real; spot check 8 of 10 OK |

Attempt 1 is kept in `inventory/attempt1/`. Its parser findings were fixed in `extract_inventory.py` (engine, local, not committed), under Barry's O6 decision to extend the parser:
- the story title was overwritten by a heading in the body (a bug for every component);
- the user-story fields were empty for 124 of 132 stories ("**I want** to" with the text on the next line);
- single-line scenarios "Given ..., when ..., then ..." in bold or upper case, and Jira emphasis `{*}`, `*WHEN`;
- a lower-case "when" or "then" at the start of a continuation line;
- a Given after a When starts a new scenario (one scenario per line, merged before);
- criteria written as plain list items without Given/When/Then, when a story has nothing else (one criterion per item, marked);
- "**Acceptance Criteria:**" with the colon inside the bold;
- paths after "METHOD request to", paths without a leading slash, a trailing underscore, and a server base path in front (`/v1`, `/tier1/v2`), matched with a note.

Regression on the other components (their committed inventories restored afterwards, because their later steps use the old ids):

| Component | Live criteria before / after | Without criteria | Incomplete | Issues before / after |
|---|---|---|---|---|
| Vocabulary Manager | 85 / 85 | 2 / 2 | 3 / 3 | 7 / 7 |
| Catalogue | 77 / 77 | 3 / 3 | ? / 7 | 24 / 24 |
| Schema Manager | 210 / 210 | 0 / 0 | ? / 1 | 34 / 36 |
| Contract Management | 138 / 198 | 1 / 0 | ? / 61 | 14 / 73 |

**Generic finding:** Contract Management, an older component too, had 60 criteria hidden in merged one-line scenarios; the earlier CM checks saw 138 instead of 198. The Vocabulary Manager, the newest, is parsed the same. Older stories and newer stories are written differently; a parser tuned on a new component under-reads the older ones.

Onboarding after the fixes: 608 live criteria, 1 story without criteria, 233 criteria without a When or a Then (real: "Given ..., I should see ..."), 348 issues. Step 12b is rerun on this inventory (attempt 2), because criterion ids changed.

## Step 12b, attempt 2

| Metric | Attempt 2 |
|---|---|
| Model used | claude-opus-5-5; the agent split the work over four sub-agents by itself |
| Cost | 1,399 s, 13.32 USD notional. Turns and tokens: not usable, because the CLI reports usage of the main loop only (1 turn, 224 output tokens) while the cost covers the sub-agents too |
| Output | 348 issues: 49 parser errors, 299 real. 520 links (195 named, 325 inferred); 211 of 608 criteria, 7 operations and 14 requirements without a link. Spot check 8 of 10 OK |

Compared with attempt 1 (one agent, 864 links, 65 of 517 criteria without a link), the split over sub-agents linked far less. **Noise finding:** the same step on nearly the same input gave very different link coverage depending on how the agent organised its work. From now on agents run without sub-agents (`--disallowedTools Agent Task`), so runs are comparable and their usage is measured.

Parser follow-up: 41 of the 49 parser errors were nested `##`/`###` items in SIMPL-2815 and SIMPL-3910 counted as separate criteria; now appended to the item above. Vocabulary Manager still identical (85, 2, 3, 7). Onboarding now: 567 live criteria, 1 story without criteria, 192 incomplete, 307 issues.

## Step 12b, attempt 3 (the one used)

| Metric | Attempt 3 |
|---|---|
| Model used | claude-opus-5-5, one agent, no sub-agents |
| Cost | 79 turns, 684 s, 96 new input tokens, 8.37 M cache-read, 0.30 M cache-write, 80 k output, 5.66 USD notional |
| Output | 307 issues: 3 parser errors, 304 real. 747 links (188 named, 559 inferred); 111 of 567 criteria without a link |
| Model class needed | Mid-size would do for the links; most of the time goes into reading 132 stories |

Three attempts of 12b cost 24.38 USD notional together; one clean attempt costs about 5.5 USD on this component (VM: not measured separately).

## Steps 20a to 23a: scripted checks

| Step | Output | Cost |
|---|---|---|
| 20a criteria | 567 live criteria, 309 with a finding, 541 findings: AC-S03 187, AC-W03 118, AC-S02 98, AC-S09 64, AC-S10 64, AC-S04 52, AC-W01 41, AC-S01 31, others 9; 128 info | 0 calls, under a second |
| 21a API | 8 findings in 67 places | 0 calls, 1 s |
| 22a business process | 28 process items; 5 of 12 steps and 9 of 16 detailed requirements covered; 61 findings (BP-01 7, BP-03 54) | 0 calls |
| 23a domain | 7 findings (DDD-04 6, DDD-06 1) | 0 calls, 1 s |

Life-cycle steps 1, 2 and 4; AI role none; public and internal information stays local.

## Steps 20b to 23b: agent checks

| Step | Life-cycle step | Findings (blocker / major / minor) | Cost | Model class needed |
|---|---|---|---|---|
| 20b criteria | 1, 4 | 83 (14 / 56 / 13); 20a triage: 77 of 541 pointers real | 44 turns, 822 s, 94 k output, 7.16 M cache-read, 5.76 USD notional | Strong model: judging testability and consistency across 132 stories |
| 21b API | 2 | 25 (1 / 13 / 11); rules not met include OWASP API1-5, Belgif, MACH-08, MSV-09 | 63 turns, 556 s, 62 k output, 4.55 M cache-read, 3.69 USD notional | Strong or mid-size; rule checking is mechanical, the security reading is not |
| 22b business process | 1 | 15 (5 / 7 / 3); 22a triage: of 7 uncovered requirements 4 belong to other components, 3 are real gaps | 33 turns, 292 s, 32 k output, 2.34 M cache-read, 2.26 USD notional | Mid-size would do |
| 23b domain language | 1, 2 | 23 (2 / 11 / 10); glossary 53 terms: 6 agreed, 38 proposed, 9 open | 39 turns, 630 s, 73 k output, 4.58 M cache-read, 4.11 USD notional | Strong model for the naming conflicts |

All four: model claude-opus-5-5 through Claude Code, one agent each, no sub-agents. Information: internal story text and public API and BP text, sent to the Claude service; nothing sensitive in the input.

Top findings (to be marked generic or specific in the report):
- The request state machine exists only as a Confluence link outside the input set (20b F-005): no transition can be checked. **Likely generic:** state machines in Confluence, not in the spec.
- Rule outcomes ERROR, FAULT, REJECTED, REJECTION used inconsistently; the OpenAPI has no ERROR (F-006). "Rejected" names a final decision, a rule outcome and a temporary return to IN_PROGRESS (23b D-005).
- Paths and methods in stories differ from the OpenAPI; SIMPL-5190 and SIMPL-5193 use the same `POST .../document` for two actions by two roles (F-011). **Generic** (also seen in the four earlier components: stories versus OpenAPI).
- "Applicant" is an organisation in the business process and a person everywhere else (23b D-003). **Generic** (identity names differ, seen before).
- The business process has no automatic evaluation step; it starts over from BP03A.01 where the stories return the request to IN PROGRESS (22b B-003); identity attributes after approval in the BP, before approval in the stories (B-004); no state after APPROVED (B-005). **Specific** to Onboarding, but the pattern (BP and stories describe different processes) is generic.
- API: no required fields on the main create body; applicant from token or body unclear (21b).

Pipeline note: step 23a reported "no CDM" because the project CDM inventory (`cdm/inventory.json`) only covers files in the CDM register; the repo CDM copied in for O4 is not in it. 23b matched schemas to CDM classes by hand. Rerunning extract_cdm did not change that, so it is left as is.

## Step 29: spec feedback (script)

146 findings (22 blocker, 87 major, 37 minor) in `validation/spec-feedback.md`, for the spec owners. 0 calls. Gate before step 30: not passed (22 blockers open, 47 terms undecided, 87 majors without a default).

Compared with the earlier components (17 Nov checks, blockers): VM 13, SM 16, CM 20, CAT 21, **Onboarding 22**; but Onboarding has 4 times the stories, so per story it is lower than CM and CAT.

## Step 30a: decisions (agent), running
Extra instruction for O8: every decision provisional and marked 'not approved by an owner or by the operator'; most conservative reading where only an owner could close a blocker; a default for every major.

## Step 30a: decisions (agent)

| Metric | Value |
|---|---|
| Life-cycle step | 1 Requirements, 2 Architecture, 4 Acceptance criteria (closing gaps); governance: research |
| AI role | Agent drafts every decision; none approved by a person (O8) |
| Model used | claude-opus-5-5, one agent |
| Cost | 52 turns, 644 s, 71 k output, 5.34 M cache-read, 4.25 USD notional |
| Model class needed | Strongest model: weighing conflicting sources and choosing conservative readings |
| Output | 51 decisions: 36 D (behaviour), 7 E (environment), 8 Q (quality targets), all provisional; glossary with every term chosen; owner questions per decision |
| Gate (30b, script) | Passed: blockers open 0, terms undecided 0, majors without default 0, one error body format |

Not run: 30c (comparison with a run 1 digest): Onboarding has no run 1.

Notes:
- The agent read Barry's global instructions (the Claude Code CLI loads the user's CLAUDE.md even with hooks off) and added a line to Barry's work log by itself. Harmless here, but a factory agent should not see the operator's personal setup: for a lab sandbox, agents run under their own user without personal instructions.
- Key decisions: D13 state machine (APPROVED and REJECTED final, 409 otherwise); D14 account first, applicant from the token; D17 identity attributes chosen before the decision; D26 every operation needs a token; E1 Keycloak realm 'simpl' with roles APPLICANT, NOTARY, T2IAA_M; E3 PostgreSQL 16; E4 no Kafka; E6 WireMock stubs for the other components, Mailpit for mail.

## Build profile and run 1 (steps 40 to 70)

`build.yaml` written by Claude from E1 to E7, with the same stack as the Vocabulary Manager runs (Java 21, Spring Boot 4, Keycloak, Vue 3 with PrimeVue and Tailwind) so the runs compare; host ports 8390 to 8399 and 4633. Engine change (local, not committed): `fuzz_api.py` takes a `base_url` in the fuzz section, because the Onboarding API is served under `/v1`. gitleaks is not installed, so the export checks file names only (as in earlier runs).

Run started 2 Dec 2026 about 16:30: `./factory run onboarding run1` (agents 40 and 50 in parallel, then 45, stack, suites, 60, store down, scans, fuzz, load, verify, 70c, report, export). State per step in the run's `RUN.json`.

Run 1 stopped at step write (16:05 to 16:42): "You've hit your monthly spend limit", 5-hour limit resets 19:00. Partial work of the test and code writers is in the run folders. Resume: `SCHEMATHESIS=~/src/spec-factory-runs/_tools/schemathesis/.venv/bin/schemathesis ./factory run onboarding run1 --from write` (run.py tells the agents to keep sound partial work). Finding for the lab: a full run on a component this size does not fit in one subscription window; the lab needs API access with a budget (needs list, item 9).

## Run 1, steps 40 to 70: result (finished 2 Dec 2026, 22:54)

Full report: `runs/run1/report/REPORT.md` (exported, 785 files). State per step: `runs/run1/RUN.json`.

| Step | Life-cycle step | AI role | Turns | Time | Notional USD | Output |
|---|---|---|---|---|---|---|
| 40 test writer | 4, 7 | agent, blind to the code | 35 (resumed part) | 4 min | 2.15 | API suite, load test |
| 50 code writer | 5, 6 | agent, blind to the tests | 199 | 43 min | 20.85 | backend, UI, Keycloak, WireMock, compose; kept the partial work of the attempt that hit the limit |
| 45 suite review + fix | 7 | two agents | 54 + 59 | 17 min | 11.74 | suite corrected before judging the build |
| suite (API) | 7 functional, integration, security | script | | 2.5 min | 0 | 513 of 552 API and store-down scenarios pass (93%) |
| 60 UI test writer + UI suite | 5, 7 UI, accessibility | agent + Playwright, axe | | 2 h 21 min | in total | 116 of 246 UI scenarios pass (47%) |
| store down | 7 resilience | script | | 26 s | 0 | 7 of 8 pass |
| scans | 7 security | Trivy | | 5 s | 0 | 0 CRITICAL; 5 HIGH, all in the reused Keycloak image, accepted with a reason |
| fuzz | 7 security, robustness | Schemathesis | | 5 min | 0 | 0 server errors; 46 findings, 43 from an OpenAPI that does not carry the decided behaviour |
| load | 7 performance | script | | 12 min | 0 | latency far under Q1; error rate 1.0% against 0.1% (409 on concurrent writes) |
| verify | 7 traceability | script | | seconds | 0 | 298 of 567 criteria fully passing (53%), 463 with a scenario (82%); 10 of 51 decisions fully passing |
| 70c design review | 2 Architecture | agent | 25 | 5 min | 2.47 | 52 MUST rules: 24 met, 19 partly, 5 not, 4 n/a |
| 70b report | 8 Documentation | agent | 34 | 7 min | 3.38 | REPORT.md with 25 new owner questions (R-001 to R-025) |

Test types and results: **functional API** (513 of 552 with store-down, 93%; 24 of the 33 API failures are test bugs, 6 build bugs, 3 a spec gap), **UI** (116 of 246; 41 failures are screens the build marked not built), **accessibility** WCAG 2.1 AA (8 of 11), **resilience** store down (7 of 8) and failing dependencies (9 of 9), **security** (OWASP API3 92 scenarios pass, Trivy 0 critical, fuzzing 0 server errors), **performance** (load test, error rate missed), **unit and mutation** inside the build (line coverage 88.4%, mutation score 91.2%).

Agent cost of the build run: 40.59 USD notional, plus the first write attempt that stopped on the limit (not recorded). Wall time 3 h 45 min from write to report (UI 2 h 21 min).

### The whole run in numbers

| Phase | Notional USD | Wall time | Human time |
|---|---|---|---|
| 10 collect (local model) | 0 | 36 min | scoping questions |
| 12b inventory review (3 attempts, 1 used) | 24.38 (one clean attempt 5.66) | 51 min | O6, O7 |
| 20b to 23b checks | 15.82 | 38 min | none |
| 30a decisions | 4.25 | 11 min | none (O8: provisional) |
| 40 to 70 build and verify | 40.59 + first attempt | 3 h 45 min + 37 min | none |
| **Total** | **about 85 USD notional** (subscription, no API spend) | **about 7 h** | about 1 hour of Barry's time for 9 decisions on method and scope |

### Compared with the Vocabulary Manager (run 13)

| Measure | Vocabulary Manager run 13 | Onboarding run 1 |
|---|---|---|
| Stories, criteria, operations | 34, 85, 19 | 132, 567, 46 |
| Decisions | 221 (after 13 runs) | 51 (first run) |
| Scenarios passed | 551 of 552 | 629 of 798 (API 93%, UI 47%) |
| Agent cost per build run | about 58 USD | about 41 USD (plus the stopped attempt) |
| Spec findings, blockers | 94, 14 | 146, 22 |

A first run is not comparable with a thirteenth: the VM failures fell from 7 to 1 over 10 runs as decisions grew from 52 to 221. Onboarding run 1 sits where the VM was around run 4 for the API, and well below for the UI.

### Generic or specific

| Finding | Generic for Simpl spec-driven development | Specific to Onboarding |
|---|---|---|
| Older stories use other formats (numbered prose, criteria without Given/When/Then); a parser tuned on a new component under-reads them (CM too) | yes | |
| State machine only in Confluence, outside the specs | yes (seen before: life cycle undefined) | |
| Stories and OpenAPI disagree on paths and methods | yes (all five components) | |
| One word for several things: Applicant (organisation and person), Rejected (decision, rule outcome, return) | yes (identity names, main object several names) | the words themselves |
| Business process and stories describe different flows (automatic evaluation, attributes before or after approval, no state after APPROVED) | pattern yes | details yes |
| OpenAPI does not carry the behaviour the decisions fix (codes, constraints): fuzzing finds the gap | yes | |
| UI criteria are the weakest part to build from: missing editors, confirmations, texts | yes (VM needed several runs for the UI too) | |
| Concurrency on one request (409 under load), approval saga across components | | yes |
| eIDAS document trusted without a signature for automatic approval | | yes, security question for the owners |
| A full run on a large component does not fit in one subscription window; agents read the operator's personal instructions | yes, for the lab setup | |

Next run (run 2): fix the three test-suite placeholder bugs and the null body, answer or decide R-001 to R-025 as a 30a addendum, then rerun 40 to 70.

## Run 1 addendum (3 Dec 2026): test bugs fixed

Barry asked why the test bugs were not fixed; answer: step 70 measures, it does not repair, and fixing tests after seeing results is kept out of the run's own numbers. At his request the 4 test bugs were then fixed in a copy of the suite (`runs/run1-testfix/`, diff and `ADDENDUM.md`) and the API suite rerun on the run 1 stack: 530 of 544 API scenarios pass (was 506), API plus store-down 97% (was 93%), all scenarios 82% (was 79%). The 9 remaining failures are exactly the 6 build bugs and 3 spec-gap scenarios the report named. No regressions.

## Run 2, step 30a addendum (3 Dec 2026)

The 25 owner questions of run 1 (R-001 to R-025) became findings in `validation/run-findings.json` (check RUN-70, major). The operator answered all 25 (question log O9 to O33), so this addendum was written by hand from those answers, not by a fresh 30a agent: D52 to D76, one per question, all provisional with approval 'decided by the operator'. Earlier decisions they change carry `refined_by` and `later_change` (24 decisions; their text is unchanged). Five glossary terms added (D66, D69, D71, D72, D75). Gate: passed, 76 decisions, majors with a default 112 of 112.

Still to do before steps 40 to 70 run again:
- D65: write the decided OpenAPI copy (`specs/api/decided/`) and shrink the D36 known-list.
- D74: mark the retired criteria in the step 12 and 30 ids; check SIMPL-21608/AC3, AC5 and SIMPL-24286/AC3 against D67 first.
- Fold `runs/run1-testfix/testfix.diff` into the test writer's input.

### Run 2 preparation (3 Dec 2026, evening)

- **D74, retired criteria.** 72 criteria retired, listed in D74's new field `retires` (criterion id to decision): the 70 of run 1 report section 4, plus SIMPL-21608/AC5 (against D15) and SIMPL-24286/AC3 (against D14). SIMPL-21608/AC3 stays live: its landing on the creation form agrees with D67, its form fields are read as D14. None of the criteria D66 or D67 names is retired.
- **Engine change, `pipeline/verify.py`:** criteria a decision retires (`retires`) leave the live count, reported as "Criteria retired by a decision". Checked on the run 1 addendum results: 495 live criteria (567 less 72). Not committed.
- **D68 refined** (text of a run 2 decision, before any run used it): the eIDAS-off case runs on a second backend and UI with the switch off, next to the normal ones, so no restart is needed in the middle of a run.
- **Build profile for run 2:** compose project `ob-factory-run2`; ports `api_eidas_off` 8394 and `ui_eidas_off` 4634; https validation stub (D60) and signed eIDAS test documents (D69); load seed (D76); the decided OpenAPI as contract and for fuzzing (D65); `lessons_from_run1` with the four harness lessons of `runs/run1-testfix/testfix.diff`, written as rules for the harness, not as test content. Run 1's profile is kept in the run 1 export.
- **Run 1 stack stopped** (`bash stack.sh down`), so run 2 can use the same ports.
- **D65, decided OpenAPI copy:** written by a separate agent into `specs/api/decided/`, with `fuzz-known.yaml`.
- D65 result: all 46 operations changed, 177 status codes added and 3 removed (204 on getOnboardingTemplate, 422 on createMimeType, 504 on deleteApplicantUser), one strict Problem schema; validated with openapi_spec_validator. `fuzz-known.yaml` has 10 entries. Note: the four `invalidInput` entries on the template operations (D73) are broad and may hide a real fuzz finding; look at them when reading the fuzz result.
- Run 2 started on 3 Dec 2026 with `./factory run onboarding run2`, log in `logs/run2.log`.


## Run 2 stopped at step 45b (3 Dec 2026, night)

Steps 40 (write code), 50 (write tests) and 45a (test review) finished. Step 45b (fix tests) stopped: the Claude monthly spend limit was reached. Nothing after 45b ran (no stack, suite, fuzz or report). Resume with `./factory run onboarding run2 --from review` once the limit allows it.

## Run 2 results (4 Dec 2026)

Resumed from step 45 on 4 Dec; the fuzz step stopped once on a missing Schemathesis path (needs `SCHEMATHESIS=~/src/spec-factory-runs/_tools/schemathesis/.venv/bin/schemathesis`) and was resumed with it. Finished at export (runs/run2, 317 files). Recorded agent cost 90 to 93 USD (subscription, no extra spend).

| Measure | Run 1 | Run 2 |
|---|---|---|
| API scenarios | 506 of 539 (93%; 97% after test fixes) | 521 of 527 (99%) |
| UI scenarios | 116 of 246 (47%) | 233 of 245 (95%) |
| Store down | 7 of 8 | 6 of 6 |
| All scenarios | 82% (after test fixes) | 760 of 802 (95%), 18 failed, 24 skipped |
| Live criteria all passing | n/a (567 live) | 446 of 495 (90%); 72 retired by D74 |
| Decisions all passing | | 40 of 76 |
| Fuzz | | 0 server errors, 9 findings (all ST202, 400 on a schema-valid request), 1 explained |

The 18 failures:
- Comment author (2 API, 2 UI): build returns the display name, tests expect the username. Gap in D10/D31: owner question.
- Identity attribute codes CONTRACT_SIGNER, ONBOARDER_M not in the UI dialog (6 UI): the report says no identity attribute catalogue in the contract.
- Accessibility (3 UI): select and label without accessible name. Build.
- Document Name not marked required (SIMPL-8887 AC1, UI). Build.
- traceparent and compensation deletion (2 API): test bugs, harness reads the WireMock journal newest first.
- Composite rule depth 3 gives 400 (D8): spec gap, flagged at step 45.
- Changing a document template's type gives 200 (D21): build bug.

Fuzz: the broad D73 invalidInput entries in fuzz-known.yaml matched none of the 9 findings, so they hid nothing. The 9 are mostly decided strictness the decided OpenAPI does not carry (unknown codes D73, validTo after validSince, id equals path id, NUL characters); GET /mimeTypes "page must be an integer" on a schema-valid value needs a look.

Load: the load step ran 0 s. Cause: LOAD_PSQL (the psql command for the D76 seed) was not in build.yaml tests.environment, so seed.py exited 2 and run.py does not stop on a failed suite run. Rerun by hand with LOAD_PSQL set to the run 2 postgres container (step 70 measures; no code change). Engine gap: s_load should fail when no load.json is written. Build.yaml for run 3 needs LOAD_PSQL.

Design review 70c: 52 MUST rules, 18 met, 26 partly, 4 not met (DB superuser, realm-wide Keycloak rights, a code-only response field, unbounded job queries; compensation log-and-forget).

### Run 2 load test, rerun by hand (4 Dec 2026, 02:13 to 02:24)

To get the load test to run:
- LOAD_PSQL was set to `docker exec -i ob-factory-run2-postgres-1 psql -U onboarding -d onboarding -At`.
- The database held no APPROVED or REJECTED request, because the suite cleans up after itself. A second API run passed the same 521 and also left nothing behind. So smoke.sh created one request and an SQL update set it to APPROVED, as the template the seed copies.
  - smoke.sh itself fails on its third document: 400 "content does not match the document's MIME type". This is a stale smoke test against D69/D63.
- Test fix in seed.py: the clones copied `organization_key`, which breaks the unique index ux_request_owner_org. Each clone now gets 'load seed n'. The original is in logs/seed.py.orig.
- The official api.json was kept (logs/api-run2-official.json).

Result (report/load.json):
- 10,000 requests seeded, 50 users for 10 minutes, 19.89 rps (Q2 passes).
- Every operation is within its p95 limit, for example list 25 ms, approve 340 ms and 10 MiB upload 180 ms.
- One 409 on patch_expiration out of 322 requests, an error rate of 0.31% against a limit of 0.1%. That makes the Q1 verdict false for that operation only. The probable cause is a version conflict between two users patching the same request: a test-design or D61 question, not speed.

Engine and profile gaps for run 3:
- build.yaml tests.environment needs LOAD_PSQL.
- run.py s_load should fail when no load.json is written.
- The seed needs a final-state row that survives the suite, or should create its own.

## Run 3 preparation (4 Dec 2026)

Barry agreed the run 2 harness fixes.
- Engine:
  - run.py passes build.yaml tests.environment to every suite run as real environment variables.
  - The load step now fails when no reports/load.json is written.
  - fuzz_api.py finds Schemathesis in <runs>/_tools/schemathesis/.venv when it is not on the PATH.
- build.yaml (run 2 copy in the session scratchpad):
  - compose_project is ob-factory-run3.
  - LOAD_PSQL is in tests.environment. The store line names the postgres service and the onboarding database and user.
  - lessons_from_run2 adds 3 rules for the test writer: the seed makes its own final-state request; a clone changes every column a unique index covers; run.sh load is run once for real.
  - A new finish_line item: smoke.sh passes against the finished build, with documents whose content matches their MIME type.
  - compare_with points to run 2.
- Still open before run 3: the comment author owner question (D10 and D31: username or display name).

## Run 3 started (4 Dec 2026)

Started with `./factory run onboarding run3`. The output goes to logs/run3.log. The run 2 stack was stopped first.
- Engine: onboarding-run2 branch at 26dcf13 (project.yaml still pins 68e5ac2).
- Inputs: decisions D1 to D77 with levels, and the build profile for run 3 (LOAD_PSQL, lessons_from_run2, the smoke test item).
- Baseline: run 2.

## Run 3 stopped at step 60 (4 Dec 2026)

Steps 40 to 55 and the API suite ran; the UI writer (60) stopped on the monthly spend limit. Resume with: ./factory run onboarding run3 --from ui

## Run 3 results (4 Dec 2026)

Resumed from the UI step after the usage reset and finished (exit 0). Agent cost of the resumed part: about 107 USD. Report: runs/run3/report/REPORT.md.

| Measure | Run 2 | Run 3 |
|---|---|---|
| Scenarios | 760 of 802 (95%) | 1009 of 1080 (93%) |
| API | 521 of 527 (99%) | 778 of 810 (96%); 797 of 810 (98.4%) without the log reader cause |
| UI | 233 of 245 (95%) | 222 of 239 (93%) |
| Live criteria with a passing scenario | 446 of 495 (90%) | 447 of 495 (90%); 434 pass fully |
| Load | 0 s in the pipeline; Q2 pass and one 409 by hand | all targets pass in the pipeline, 20.1 rps, 0 errors |
| Fuzz | 0 server errors, 9 findings | 1 server error (POST /mimeTypes, NUL byte), 8 findings |
| Trivy | | 0 HIGH or CRITICAL in shipped images |

- The run 2 harness fixes worked: the load step ran for real and passed.
- 19 API failures share one test harness cause: obtest/logs.py reads the D60 network sidecar (ob-factory-run3-backend-net-1) instead of the backend. The backend's stdout holds the decided events. Fix: name the log container in the build profile (LOGS_CMD); D29 does not say which container.
- Spec gap: where a request's rule snapshot can be read before the first submit (6 scenarios, D8 and D52). Owner question.
- Build bugs: whitespace-only rejection cause accepted, empty PATCH accepted (SIMPL-22405/AC4, AC8), NUL byte gives a 500, and 7 UI bugs (axe aria-valid-attr-value, Submit stays after a template load failure, review upload text, Retry Failed Rules hangs, document template delete, eIDAS label, saved attributes not shown).
- Test bugs: escaped whitespace in an examples cell, eIDAS-off setup, tampering a JAdES document (eIDAS document format not decided).
- Design review (70c): in-house parts missing from REUSE.md, no threat model, eIDAS revocation checks off in code, trace id breaks at the evaluation pool, 7 methods over the Q6 limit of 50 lines.
- More scenarios than run 2 (1080 against 802), so the percentages are not like for like.

## Run 4 results (9 Dec 2026)

Started at 08:58 with `./factory run onboarding run4` (engine 9de98d6), output in logs/run4.log. Finished at 15:06. Agent cost about 116 USD (test writer 20, code writer 49, review and fix 30, UI 10, the rest for design review and report). Report: runs/run4/report/REPORT.md.

- What changed from run 3: the build follows upstream (E2, O44). The Tier 1 gateway checks tokens and roles, the backend only decodes the claims. The IAA slice (Keycloak 26.4.7, tier-1-gateway 3.0.5) runs unchanged in the stack. The 9 credential stories are in (O47, O50). Q1 to Q8 are dropped (O42), so there is no load test.
- Interruptions:
  - The UI step (60) hit the 5-hour usage limit. Its results were complete.
  - The scan step stopped on the image reference "(local" from stack.sh. Fixed in the engine (scans take only image references, pushed at 14:18), then resumed from the rerun step.

| Measure | Run 3 | Run 4 |
|---|---|---|
| Scenarios | 1,009 passed, 49 failed, 22 not run, of 1,080 | 420 passed, 43 failed, 29 not run, of 492 |
| API | 778 of 810 | 292 passed, 28 failed, 13 not run, of 333 |
| UI | 222 of 239 | 128 passed, 15 failed, 16 not run, of 159 |
| Live criteria with a scenario | 491 of 495 | 480 of 530 |
| Live criteria all passing | 434 of 495 | 414 of 530 |
| Decisions all passing | 29 of 77 | 18 of 78 |
| Load | all targets passed, 20.1 rps | not run (Q1 to Q8 dropped) |
| Fuzz | 1 server error, 8 findings (direct) | 0 server errors, 82 findings (through the gateway) |
| Trivy | 0 HIGH or CRITICAL in shipped images | 0 in own images; 155 HIGH and 9 CRITICAL in the mandated Keycloak, gateway and Apprise images |

- Not like for like: run 4's suite checks the upstream behaviour and is about half the size.
- Acceptance is blocked: none of REG-001 to REG-016 has a scenario in the suite.
- The 43 failures:
  - 14 build bugs. The empty PATCH (SIMPL-22405) comes back from run 3. Others: SIMPL-7928 AC3, D15 rejected names, D20 mail label and cause, D30 readiness, accessibility, T2IAA_M landing, applicant data, requested-document messages, UI procedure save.
  - 10 test bugs. 7 template POSTs leave out the required identityAttributes.
  - 19 from 6 spec gaps: D26 against the gateway route table (6 scenarios), timeframe 0, missing SAP contract, PUT semantics, HTML mail, eIDAS in the test environment.
- Design review (70c): the full API is reachable on host ports 8397 and 8394 without the gateway, with unsigned tokens. REUSE.md is not accurate. No CI and no linters.
- Coverage 80.2% of lines. The stack check did not run (no technology_stack in build.yaml).
- The run 3 lessons worked: LOGS_CMD fixed the business-log scenarios (6 passed, 0 failed, 1 not run).
- Report section 7 holds 15 new spec questions for step 30, section 6 ten candidate regressions.
- Next: answer the 15 questions in step 30, decide on the candidate regressions, run the run 4 suite on upstream onboarding-be 3.0.4 (experiments/upstream).

## Run 4 fix (9 Dec 2026, journal O54)

Run 4 fixed in a copy and rerun, like run 1's test fix: `runs/run4-fix/ADDENDUM.md`, with build and test diffs and the final reports. API 325 passed, 0 failed (run 4: 292, 28). Store down 4 of 4. UI 162 passed, 0 failed (run 4: 128, 15). The suite grew (REG-001 to REG-016, O52 answers), so not like for like.

- Build agent: B1 to B10 except B5 (upstream has no readiness group), Q1, Q2, Q6b. Test agent: REG scenarios in the run 4 vocabulary, four test bugs. Claude: Q3 catalogue check (backend and both UI popups), Q4 PUT replaces, Q10, Q12, B7 reworked, D75 badge for the NOTARY, REG-015 label, two test races.
- Lesson: spec answers must reach the code writer before a fix round; the build agent got its scope before O52, which caused 4 of the 6 API failures after the first rerun.
- Lesson: a fix round runs the full suite. The agent's B7 fix passed its target and broke SIMPL-271 AC3.
- Escalations, not built: Q2 (gateway 3.0.5 has no DELETE route for requests), Q14 (backend ports published with unsigned tokens accepted), Q15b (no business log for template changes, upstream).

## Run 5 started (9 Dec 2026, journal O55)

Barry asked for a clean run 5: the factory alone, no hand fixes, to show it reaches the run4-fix result (API 325/0, UI 162/0, store-down 4/4).
- Inputs: decisions with the O52 and O53 answers, REG-001 to REG-016, build profile with compose_project ob-factory-run5 and lessons_from_run4 (identityAttributes in template POSTs, REG scenarios taken over, full suite in a fix round).
- Engine: onboarding-run2 branch at edb6541 (with the off-boarding run 6 lessons in the test writer brief); project.yaml still pins 68e5ac2.
- The run 4 stack (ob-factory-run4) was stopped first, not removed. Stack unchanged from run 4 (no technology_stack file for Onboarding, so the stack check does not run).
- Baseline: run 4 and run4-fix. Off-boarding run 6 was still finishing in parallel.
- Started with `./factory run onboarding run5`, output in logs/run5.log.

## Run 5 results (10 Dec 2026)

Stopped at 00:41 on the 5-hour usage limit in the UI step, resumed at about 10:25 with `--from ui` (engine 8860eb4), finished at 11:35. Agent cost about 116 USD. Report: runs/run5/report/REPORT.md.

- 773 passed, 23 failed, 10 not run, of 806. API 594 of 610, UI 179 of 196, store down 7 of 7. No unstable scenarios. Line coverage 85.8%.
- Better than run 4: 453 of 530 live criteria and 29 of 78 decisions with all scenarios passing (run 4: 414 and 18). Short of run4-fix.
- Acceptance blocked: REG-002 came back (the backend does not read the incoming traceparent; checked directly on 8397, not the gateway). 26 of 27 regression scenarios pass.
- 18 build bugs, 5 spec or input gaps, 0 test bugs. API: rule type change accepted (4, same class as REG-004), eIDAS attributes error text (2), empty 200 from the validator taken as SUCCESS against D22 (1), REG-002 (1).
- Lessons for the engine and inputs:
  - Hand fixes of run4-fix did not reach the run 5 inputs: B7 (access denied for T2IAA_M) and Q6b (idp mapper on frontend-cli) failed again.
  - The O53 answers are not in any decision text, so the suite kept a scenario run4-fix made @manual.
  - Step 45 wrote no findings file: 47 findings (4 blockers) reached nobody.
  - No fix round after verify; no coverage target and no technology_stack in build.yaml, so neither gate ran.
- Open for the owner: the backend also reads roles from realm_access.roles (DEVIATIONS.md B).

## Run 6 started (10 Dec 2026, journal O56)

Run 5 again, with the engine and input fixes of O56: the fix round, the review guard, REG-001 to REG-021, D22 and D66 amended, the coverage gate (80 %).
- Engine: onboarding-run2 branch at 88de1a6; project.yaml still pins 68e5ac2.
- The run 5 stack (ob-factory-run5) was stopped first, not removed.
- Baseline: run 5 (773 of 806, blocked by REG-002) and run4-fix.
- Started with `./factory run onboarding run6`, output in logs/run6.log.

## 10 Dec 2026: good enough bar, run6 is the baseline

The engine now judges runs by one definition (pipeline/acceptance.py): a run is good enough when no earlier bug comes back, fuzzing causes no server error, and at least 90 % of the tested criteria pass all their tests; everything else is a known issue and never decides. run6 is judged GOOD ENOUGH and is the baseline of this cycle. Fixes are patches on it (./factory baseline), at most 2 rounds; a new full run only when the specification changes.
