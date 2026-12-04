# Off-boarding: a new business process through all eight steps, journal

Started 4 Dec 2026. Operator and approver: Barry Nauta. Engine: ~/src/spec-factory. Repository folder: simpl-local/simpl-offboarding, one sub-folder per step (Barry, 4 Dec).

Purpose: the first run that writes steps 1 to 5 (requirements, architecture, user stories, acceptance criteria, UX and UI) as well as steps 6 to 8 (code, tests, documentation). It tests the claim on the AI mini-lab deck (slide 19) that people write the early steps with AI checking, and AI writes the later steps with people checking.

Scope: the agreed minimum. It is a new business process for Simpl-Open, written from scratch. Earlier proposals and contract positions are not inputs. The step 1 input is written fresh from the requirements alone, with no names and no history.

| Step | Who writes | Approver | Status |
|---|---|---|---|
| 1 Requirements | People (the agreed minimum), with an AI check | Barry | approved 4 Dec: Q1 to Q10 yes, Q4 drafts can no longer be activated (OB-R10), Q7 changed to an e-mail to the participant (OB-R12) |
| 2 Architecture | AI, following Simpl patterns and API guidelines | Barry | not started |
| 3 User stories | AI | Barry | not started |
| 4 Acceptance criteria | People write the main criteria, AI adds the corner cases | Barry | not started |
| 5 UX and UI | AI | Barry | not started |
| 6 to 8 Code, tests, docs | Factory steps 10 to 70 | Gates | not started |

## Step 1 business process views (4 Dec 2026)

Barry: step 1 mirrors the existing Onboarding (BP03A): a high-level and a detailed business process, drawn in ArchiMate. Added `01-requirements/business-process/`: README in the BP03A structure, the ArchiMate model in the Open Group exchange format (`bp-ob-offboarding.xml`), and figure 1 (overview, happy path) and figure 2 (detailed, failure exits) drawn from the same model by `views.py`. The process id BP-OB is provisional. The architecture agent was told not to write business process views in step 2.
