# Off-boarding: a new business process through all eight steps, journal

Started 4 Dec 2026. Operator and approver: Barry Nauta. Engine: ~/src/spec-factory. Repository folder: simpl-local/simpl-offboarding, one sub-folder per step (Barry, 4 Dec).

Purpose: the first run that writes steps 1 to 5 (requirements, architecture, user stories, acceptance criteria, UX and UI) as well as steps 6 to 8 (code, tests, documentation). It tests the claim on the AI mini-lab deck (slide 19) that people write the early steps with AI checking, and AI writes the later steps with people checking.

Scope: the agreed minimum. It is a new business process for Simpl-Open, written from scratch. Earlier proposals and contract positions are not inputs. The step 1 input is written fresh from the requirements alone, with no names and no history.

| Step | Who writes | Approver | Status |
|---|---|---|---|
| 1 Requirements | People (the agreed minimum), with an AI check | Barry | approved 4 Dec: Q1 to Q10 yes, Q4 drafts can no longer be activated (OB-R10), Q7 changed to an e-mail to the participant (OB-R12) |
| 2 Architecture | AI, following Simpl patterns and API guidelines | Barry | draft 4 Dec: 18 decisions (AD-01 to AD-18), 24 questions (A1 to A24), 4 OpenAPI files; waiting for the approver |
| 3 User stories | AI | Barry | not started |
| 4 Acceptance criteria | People write the main criteria, AI adds the corner cases | Barry | not started |
| 5 UX and UI | AI | Barry | not started |
| 6 to 8 Code, tests, docs | Factory steps 10 to 70 | Gates | not started |

## Step 1 business process views (4 Dec 2026)

Barry: step 1 mirrors the existing Onboarding (BP03A): a high-level and a detailed business process, drawn in ArchiMate. Added `01-requirements/business-process/`: README in the BP03A structure, the ArchiMate model in the Open Group exchange format (`bp-ob-offboarding.xml`), and figure 1 (overview, happy path) and figure 2 (detailed, failure exits) drawn from the same model by `views.py`. The process id BP-OB is provisional. The architecture agent was told not to write business process views in step 2.

## Step 2 review, first answers (4 Dec 2026)

- A1: OpenAPI 3.0.3, as guideline API-04 and the Onboarding OpenAPI (version line changed in the four files).
- A18: yes, recorded as an assumption in AD-09 and the known limits.
- A2: to be validated. A separate agent checked the public architecture and code: holds partly. The GA can call another agent over Tier 2, but does not know the addresses of a participant's agents (no URL or FQDN in the Identity Provider's participant record; only providers' connector endpoints in their catalogue offerings; one agent per role). Still open, with a proposal to record each agent's Tier 2 FQDN when its credential is issued.
- Barry: write dynamic views in ArchiMate linking the business process steps to the application components, as for Onboarding. Added `02-architecture/dynamic-views/`: README with the trace, four views (BP-OB.01; .02 to .04; .05; .06 and .07) and one combined ArchiMate model with the step 1 views, drawn by `dynamic_views.py`.
- A2 approved: the Identity Provider records each agent's Tier 2 FQDN from the CSR when it issues a credential, with a one-time backfill from issued certificates (new decision AD-19). Carried into the Identity Provider OpenAPI changes (ParticipantAgent, agents on the participant), the sequence, the component table, the known limits and dynamic views 1 and 2.
- Remaining questions: A5 (all but TERMINATED, plus open negotiations), A7 (IATTR_M only), A8 (Tier 2 credentials and Tier 1 accounts; Users and Roles added to dynamic view 3), A11 (201 with result STOPPED) and A16 (the Catalogue refuses an inactive issuer) decided one by one as recommended; the other 15 accepted as proposed. All 24 questions answered.

## Step 2 approved, step 3 started (4 Dec 2026)

Step 2 approved and committed (1cf0f4d9). Barry: changing course is part of the test; a later decision is made in its own step, carried to every step that traces to it, and the code is rebuilt. Every step therefore names the ids it traces to. Step 3 brief written (engine authoring/03-user-stories.md); stories use the key OFFB and carry a Traces to line; no acceptance criteria yet (step 4).

## Step 3 user stories, and what went back to steps 1 and 2 (4 Dec 2026)

24 stories (OFFB-1 to OFFB-24): Offboarding service 12, Identity Provider 5, participant list UI 3, Catalogue 2, Contract Manager 2. Every requirement, process step, interface and OpenAPI operation is covered. Writing them showed 12 points (S1 to S12); Barry accepted every proposed answer. Seven went back into step 2, two only into step 1 and 2 wording. This is the first evidence for the test: a later step found gaps in two approved earlier steps.

| Point | Found by story | Changed in | Change |
|---|---|---|---|
| S1 | OFFB-10 | step 2: AD-05, interface I13, known limits | Tier 1 accounts disabled through Users and Roles (searchUsers by organisation, updateUserById enabled false); failure makes the attempt Interrupted |
| S2 | OFFB-6 | step 2: I3, Identity Provider OpenAPI | participantRoles (provider, consumer) on the participant read |
| S4 | OFFB-11 | step 2: section 6, offboarding OpenAPI | e-mail state kept in the outbox entry, the attempt record never changes |
| S5 | OFFB-11 | step 2: section 4.2, section 6, model, offboarding OpenAPI | refused calls go to the log only, no attempt (A19) |
| S6 | OFFB-15, OFFB-16 | step 2: Identity Provider OpenAPI | CSR, reactivation and automatic renewal operations with 409, CSR without dNSName gives 400 |
| S8 | OFFB-22 | step 2: I9, catalogue OpenAPI | reverse issuer mapping through the credential subject |
| S10 | OFFB-5 | step 2: AD-09 | "never held a credential" = no recorded agent and no credential in any status |
| S11 | | step 2: catalogue and contract manager OpenAPI | stale "open in A3, A5, A6" removed |
| S12 | | steps 1 and 2: status lines | approved, not draft |
| S3, S7, S9 | OFFB-12, OFFB-19, OFFB-23 | stories only | enabler task for the deployment team; no attempt history; connector state names still to confirm before step 4 |

## Step 4 acceptance criteria, and what went back to steps 2 and 3 (4 Dec 2026)

204 acceptance criteria for the 24 stories: 108 main and 96 corner. The deck splits step 4 as "people write the main criteria, AI adds the corner cases"; in this run the approver asked AI to draft the main criteria as well, for his review, so the main criteria were drafted by AI instead of written by people. Writing them raised 26 questions (C1 to C26 in `04-acceptance-criteria/QUESTIONS.md`). C3 to C26 were accepted as proposed and carried into every step they affect; step 1 needed no change. C1 (the EDC connector's negotiation state names, S9) and C2 (how an expired contract leaves FINALIZED) stay open: both need the contract owners, outside this run. The criteria use only what A5 decided, and the count stays 204, because the answers changed existing criteria and added none.

| Question | In a few words | Changed in | Change |
|---|---|---|---|
| C3 | two agents: one FAILED, one unreachable | step 2: AD-09, section 4.5, offboarding OpenAPI CheckOutcome; step 3: OFFB-5 note; step 4: OFFB-7 AC3 | NOT_POSSIBLE without activeCount, never a partial count |
| C4 | which recorded agents are asked | step 2: AD-19, section 6, I10, section 9, Identity Provider OpenAPI (agents, ParticipantAgent, CSR), dynamic views; step 3: OFFB-5, OFFB-16 notes; step 4: OFFB-5 AC4, OFFB-16 AC5 | ask every tier2Fqdn whose latest credential is VALID or SUSPENDED; one entry per FQDN, pointing to the latest credential |
| C5 | 401, 403 or a malformed body from the Contract Manager | step 2: section 6, AD-09, section 4.5, dynamic views; step 3: OFFB-7 note; step 4: OFFB-7 AC7 | any answer other than 200 with a valid body is NOT_POSSIBLE |
| C6 | what happens at the 60 second limit | step 2: section 6, AD-09, section 4.1 (par), A22 refined, dynamic views; step 3: OFFB-7 note; step 4: OFFB-7 AC10 | agents and Catalogue called in parallel; no answer at the limit is NOT_POSSIBLE, result STOPPED |
| C7 | which errors are retried | step 2: section 6, AD-09, section 4.5, A22 refined; step 3: OFFB-7 note; step 4: OFFB-7 AC6, AC9 | retry timeout, connection failure, 502, 503, 504; not 500, 4xx, TLS failure, open circuit |
| C8 | setting OFFBOARDING fails after the checks | step 2: section 3, section 6, AD-03, offboarding OpenAPI ServiceUnavailable, A19 refined; step 4: OFFB-3 AC6, README | 503 dependencyUnavailable, no attempt, log line; counts as before any change |
| C9 | errors after the first change | step 2: section 3, 4.1, 4.7, section 6, AD-03, offboarding OpenAPI (post, InternalServerError, ServiceUnavailable); step 3: OFFB-9 note; step 4: OFFB-3 AC6, AC7, OFFB-9 AC4, README | after the mark every error ends INTERRUPTED and is recorded; OFFBOARDED only once record and outbox can be written, else 503 and the participant stays OFFBOARDING |
| C10 | Tier 1 accounts in the attempt record | step 2: section 6, section 7, AD-05, offboarding OpenAPI Offboarding (disabledAccounts, required, examples); step 3: OFFB-10, OFFB-11 notes; step 4: OFFB-1 AC1, OFFB-8 AC1, OFFB-10 AC1, OFFB-11 AC1 | new property disabledAccounts |
| C11 | token and match for searchUsers and updateUserById | step 2: I13, AD-05, section 4.1, section 6, section 9, A12 refined; step 3: OFFB-10 note; step 4: OFFB-1 AC7, OFFB-10 AC1, AC7 | the operator's token; exact, case-sensitive organisation match, spelling and case kept as a known limit |
| C12 | no applicantEmail | step 2: section 4.1, section 6, AD-13, offboarding OpenAPI NotificationState (NO_ADDRESS) and example, A13 refined, dynamic views; step 3: OFFB-12 note; step 4: OFFB-1 AC1, OFFB-12 AC3, README | off-boarding completes, no EmailNotification, notification NO_ADDRESS |
| C13 | duplicate e-mail after a relay crash | step 2: section 6, AD-13, section 9, offboarding OpenAPI NotificationState; step 3: OFFB-12 note; step 4: OFFB-12 AC1, AC6 | accepted; the message carries the attempt id |
| C14 | body with status ACTIVE on the status change | step 2: Identity Provider OpenAPI updateParticipantStatus, BadRequest; step 3: OFFB-14 reworded, with note; step 4: OFFB-14 AC10, README | 400 invalidInput for ACTIVE; 409 only for OFFBOARDED to OFFBOARDING and ACTIVE to OFFBOARDED |
| C15 | list operation and statusChangeTimestamp of existing participants | step 2: Identity Provider OpenAPI (listParticipants with statuses, ParticipantPagedResponse, ParticipantStatus, statusChangeTimestamp), I3; step 3: OFFB-13, OFFB-20 notes and traces, README; step 4: OFFB-13 AC3 to AC5, README | listParticipants with statuses (array, unknown value 400); existing participants get the migration time |
| C16 | CSR with several or invalid dNSNames | step 2: AD-19, I7, Identity Provider OpenAPI updateParticipantCSR, BadRequest; step 3: OFFB-16 note; step 4: OFFB-16 AC2 | exactly one valid dNSName, else 400 invalidInput |
| C17 | which credentials the migration reads | step 2: AD-19, section 9, Identity Provider OpenAPI description; step 3: OFFB-17 note; step 4: OFFB-17 AC6 | VALID and SUSPENDED only; certificate without dNSName gives no agent and goes into a migration report |
| C18 | attempt id of another participant | step 2: offboarding OpenAPI getOffboarding, NotFound, A19 refined; step 3: OFFB-11 note; step 4: OFFB-11 AC6 | 404 resourceNotFound |
| C19 | lock across instances and after a crash | step 2: AD-16, section 6, A22 refined; step 3: OFFB-4 note; step 4: OFFB-4 AC2, AC4 | lock in the shared store, expiry 120 seconds |
| C20 | who sees the Off-board action, confirmation on repeat | step 3: OFFB-18, OFFB-19 notes; step 4: OFFB-18 AC6, OFFB-19 AC6 (step 5 to follow) | hidden without IATTR_M and for isAuthority; repeat asks for confirmation again |
| C21 | no issuer id, descriptions waiting for approval | step 2: AD-08, catalogue OpenAPI, A3 refined; step 3: OFFB-21 note; step 4: OFFB-21 AC1, AC2 | no issuer id gives 0; waiting descriptions are not counted |
| C22 | Catalogue refusal when the status cannot be read | step 2: AD-14, I9, section 4.8, section 6, catalogue OpenAPI, A16 refined; step 3: OFFB-22 note; step 4: OFFB-22 AC5 | 503 dependencyUnavailable when unreadable, 409 invalidState when the issuer maps to no participant |
| C23 | attribute that identifies the governance authority | step 2: AD-07, I10, contract manager OpenAPI x-simpl-abac and Forbidden; step 3: OFFB-24 note; step 4: OFFB-24 AC1, AC2 | participant type GOVERNANCE_AUTHORITY, carried by the governance authority's own credential |
| C24 | 1..2 check outcomes in the model | step 2: section 7 | 0..2 |
| C25 | Forbidden "recorded", 400 and 406 missing | step 2: offboarding OpenAPI Forbidden and ServiceUnavailable, section 6, A19 refined; step 3: OFFB-11 note; step 4: OFFB-11 AC4 | "written to the log only"; 400 and 406 (and 500, after C9) listed as creating no attempt |
| C26 | step 3 README out of date | step 3: README (index of OFFB-10, OFFB-13, OFFB-15, OFFB-16, OFFB-20; OB-R07; operation and interface tables; coverage result) | I13, searchUsers, updateUserById, the four credential operations and listParticipants added; 13 interfaces |

Earlier answers in step 2 QUESTIONS.md were not rewritten; A2, A3, A12, A13, A16, A19 and A22 carry "refined by Cn" in their approver cell. One point is not reconciled: C4 says agents with only REVOKED or EXPIRED credentials are not asked, but not what the contract check gives when no agent is left to ask; it is listed under "Not checked" in the step 4 README for the validation. The attribute named for C23 (participant type GOVERNANCE_AUTHORITY) comes from the public Identity Provider documentation; that the ephemeral proof carries it should be confirmed with the IAA owners.

## Step 5 UX and UI, and what went back to steps 2 to 4 (4 Dec 2026)

Step 5 (`05-ux-ui/`) holds the screens and dialogs in SCREENS.md: the changed participant list (S1) and participant detail (S2) of the Identity Provider frontend, one new off-boarding dialog (D1) with its states D1.1 to D1.7 (confirmation, repeat confirmation, running, completed, stopped, interrupted, error), and the e-mail to the participant (E1). It also holds 111 texts (90 new, 21 existing and assumed) in texts.json, with TEXTS.md as the catalogue; 18 wireframes (SVG and PNG, drawn by `wireframes/wireframes.py` from texts.json); the shared patterns P1 to P8 (PATTERNS.md); and the navigation per role (NAVIGATION.md). The 26 UI criteria of step 4 (OFFB-18 to OFFB-20) were mapped to screen elements; with the six criteria added below the mapping now covers 32. Designing them raised 17 questions (U1 to U17 in `05-ux-ui/QUESTIONS.md`). U2 to U17 were accepted as proposed and carried into every step they affect; step 1 and the ArchiMate files needed no change. U1 (the real layout and texts of the existing Identity Provider frontend) stays open: it needs the frontend itself, outside this run.

| Question | In a few words | Changed in | Change |
|---|---|---|---|
| U2 | Off-board hidden or disabled with a reason | step 5: PATTERNS P2, SCREENS mapping of OFFB-18 AC6 | kept hidden, as C20 decided; no change in steps 3 and 4 |
| U3 | closing the dialog or leaving the page while it runs | step 5: SCREENS D1.3 and D1 actions, PATTERNS P4 | the dialog cannot be closed while running, leaving asks first; the call goes on and the status column shows the outcome |
| U4 | no answer from the gateway or browser | step 2: AD-10, section 6, offboarding-v1.yaml offboardParticipant, A22 refined; step 4: OFFB-19 AC15, C6 refined; step 5: SCREENS D1.3, D1.7, PATTERNS P4, P8 | the Tier 1 gateway's limit is above 60 seconds; the UI waits at most 75 seconds, then shows that no answer came and reads the status again |
| U5 | two 409 invalidState cases with one problem type | step 5 only (SCREENS D1.7) | the text is chosen from the participant read again, no API change |
| U6 | source of data space name and contact address, content of EmailNotification | step 2: AD-13, I12, section 6, A13 refined; step 3: OFFB-12 note (also in the step 4 copy); step 5: SCREENS E1, TEXTS.md | the Offboarding service renders subject and body from the step 5 texts; two new configuration values (data space name, governance authority contact address); the authority's name from the participant with isAuthority true |
| U7 | NO_ADDRESS and the counts not checked in the UI | step 3: OFFB-19 note; step 4: OFFB-19 AC12 (new), C12 refined, README; step 5: SCREENS mapping, wireframes | new corner criterion: NO_ADDRESS tells the operator to inform the participant another way, with the counts of revoked credentials and disabled accounts |
| U8 | existing actions on an Offboarding or Offboarded participant | step 2: AD-06, section 3; step 3: OFFB-20 widened ("I want", "So that", traces OB-R06, AD-06), README; step 4: OFFB-20 AC8, AC9 (new), README; step 5: SCREENS S1, S2, PATTERNS P2, wireframes | Offboarding: Revoke stays, Suspend, Re-activate and Renew disabled with a reason; Offboarded: all four disabled with a reason; the API is unchanged (suspend not refused, reactivation and renewal already 409) |
| U9 | status filter kept after the dialog and the way back | step 5 only (SCREENS S1, NAVIGATION) | filter kept in the page address; page 1 when the filter changes |
| U10 | NOT_POSSIBLE has causes the operator cannot tell apart | step 2: section 9 known limits; step 4: README "Not checked" row; step 5: text `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS`, SCREENS D1.5, wireframe | minimum scope: one help text naming both causes; the optional `reason` on CheckOutcome is recorded as a later change and not added; the "no agent left" outcome stays open in step 4 |
| U11 | languages | step 2: AD-13 (English); step 5: already English only | English only; keys ready for translation |
| U12 | INTERRUPTED also covers a failed disabling of Tier 1 accounts | step 2: offboarding-v1.yaml OffboardingResult, offboardParticipant, ParticipantStatus, section 3; step 3: S1 refined; step 5: text already names both | OpenAPI text names the Tier 1 accounts next to the credentials |
| U13 | read-only users and the trace of OFFB-20 | step 3: OFFB-20 "As a", README roles; step 4: OFFB-20 AC1 (Given and trace), AC3 (trace), README listParticipants row; step 5: SCREENS S1, wireframes | every user who can read the list sees the status; AC1 and AC3 trace to listParticipants |
| U14 | OFFB-19 AC10 cannot be met for 404 | step 3: OFFB-19 note; step 4: OFFB-19 AC10 reworded, README; step 5: SCREENS mapping | after 404 the participant is removed from the list and the detail page goes back to the list |
| U15 | typing the name to confirm | step 5 only (PATTERNS P1) | no: one confirmation with Cancel focused and the participant id shown |
| U16 | date format and time zone | step 2: AD-13, section 6, A13 refined; step 3: OFFB-12 note; step 5: SCREENS S2, E1 | screen: existing format, user's time zone; e-mail: date only, written out in English, governance authority's time zone |
| U17 | 401, 400, 406, unknown answer, no answer | step 3: OFFB-19 note; step 4: OFFB-19 AC13 to AC15 (new), README; step 5: SCREENS mapping, wireframes README | one criterion each for 401 (existing login), for 400, 406 and an unknown answer, and for no answer (with U4) |

Step 4 now holds 210 criteria (110 main, 100 corner): six new (OFFB-19 AC12 to AC15, OFFB-20 AC8 and AC9), one reworded (OFFB-19 AC10) and two retraced (OFFB-20 AC1, AC3). Earlier answers were not rewritten: A13 and A22 (step 2), S1 (step 3), C6 and C12 (step 4) carry "refined by Un". The texts changed in one place (the NOT_POSSIBLE help of the contract check, U10); the count stays 111 and the 18 wireframes were drawn again. Not reconciled: the outcome of a contract check with no agent left to ask, which U10 asks to settle in step 4 first, is still open (step 4 README, "Not checked"); and Re-activate and Renew are assumed to sit in the existing credentials section of S2, which only U1 can confirm.
