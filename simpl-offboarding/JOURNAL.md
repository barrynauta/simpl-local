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
