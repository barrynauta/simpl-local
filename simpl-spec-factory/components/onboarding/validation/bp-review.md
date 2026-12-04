# Business process review (step 22b): onboarding

Review of BP03A (onboarding of a new data space participant) as a flow: order, parties, hand-overs, failure paths and abuse. Findings are in `bp-findings.json` (B-001 to B-015). Findings of 20b (F-), 21b (P-) are referred to, not repeated.

Choices made where the brief left room:

- **No step 30 decisions exist.** `decisions/decisions.json` and `decisions/glossary.md` are absent, and so are the 23b files (`domain-findings.json`, `glossary.md`). The states were therefore checked against the five statuses of the API (IN_PROGRESS, EVALUATING, IN_REVIEW, REJECTED, APPROVED, see F-033) and the transitions the stories state (SIMPL-6273, 6275, 7924, 10611, 10820, 6270, 5504, 5505, 6248, 12206). The state machine diagram the stories link to is outside the input set (F-005). When step 30 has run, the blockers here need a step 30 addendum.
- The dynamic view and the TCV dynamic view in `specs/functional/` were read as part of the process.
- 22a reports gaps at the detailed level only. The step-level gaps (BP03A.02, .04, .06, .07, .08, .10, .11) were triaged too, in the flow table.
- Severity follows the brief. A step that is on the main path and has open order or party is a blocker even when its requirement is only "Proposed" (B-002); the first option offered is to take it out of scope.

## Summary

| Severity | Count |
|---|---|
| blocker | 5 |
| major | 7 |
| minor | 3 |
| **total** | **15** |

The process reads well as a high-level story and the review loop of the stories is well specified (submit, evaluation, error handling, retry, stuck-job recovery). The open points sit at the edges of the component: where the flow starts (account and request), where it leaves the onboarding component (approval, credentials, monetisation) and the exits the process does not show (expiry, withdrawal).

The 5 findings with most impact:

1. **B-005** (blocker): after APPROVED, the hand-over for the CSR and the credential is described three ways, and the request has no state after APPROVED.
2. **B-003** (blocker): the process has no automatic evaluation step; its "start over from BP03A.01" contradicts the stories, which keep the same request.
3. **B-001** (blocker): three different orders for creating the account and the request.
4. **B-004** (blocker): identity attributes are identified after approval in the process and before approval in the stories; automatic approval skips them.
5. **B-006** (major): approval writes to three systems with no compensation when the second or third call fails.

## Blockers and their questions

| Id | Step | Question for the process owner |
|---|---|---|
| B-001 | BP03A.01 | Which order is binding: account first (self-registration or eIDAS, then create request and assign the role) or request first with an account created by onboarding? When the second half fails, is the request kept, rolled back or retried? |
| B-002 | BP03A.02, .04 | Is monetisation part of this build? If yes: is the agreement a precondition of submit or of approval, who starts BP14, and by API call or event? |
| B-003 | BP03A.03 | Should automatic evaluation be its own step with outcomes approve, temporarily reject (back to IN PROGRESS) and pass to review, and should "start over" read "the same request returns to IN PROGRESS"? |
| B-004 | BP03A.05 | Is attribute identification part of the review before the decision? On automatic approval, do template defaults apply, or does an empty set block auto-approval? |
| B-005 | BP03A.07 to .10 | Which component owns the CSR upload and credential download for an approved request, and does the onboarding request track the credential phase after APPROVED? |

## Flow table

States are the API statuses. "None" means no request exists yet. Parties: APPLICANT (applicant user), NOTARY (Governance Authority reviewer), T2IAA_M (Governance Authority configuration), system (background job of the onboarding component).

| Step | Party | Input | Output | Hand-over | Failure outcome | State before / after | Findings |
|---|---|---|---|---|---|---|---|
| Prerequisite (BP02): procedure configured | T2IAA_M | templates, document templates, rules, mime types, attributes | active procedure per participant type | API (`/onboardingProcedureTemplates`, `/mimeTypes`) | covered by stories outside this process | n/a | (BA-020 to BA-023, BA-025, BA-029 to BA-032, BA-034 to BA-042, BA-045 triaged here) |
| Trigger and BP03A.01 create | APPLICANT, Users and Roles, Keycloak | organisation name, participant type, contact email | request, account, APPLICANT role | API `POST /onboardingRequests` (tier1 v2); account side open | open when role or account creation fails | none / IN_PROGRESS | B-001, B-011 |
| BP03A.01 prepare and submit | APPLICANT | documents, comments, eIDAS attributes | submitted request | API `POST .../documents`, `.../comments`, `.../submit`; e-mail to NOTARY (SIMPL-19832) | missing documents: refused, stays IN_PROGRESS (SIMPL-6275/AC2) | IN_PROGRESS / EVALUATING (rules) or IN_REVIEW | B-003, B-012 |
| BP03A.02 monetisation agreement | APPLICANT, Governance Authority | model, options | recorded agreement | none defined | none defined | not tracked | B-002 |
| Automatic evaluation (no BP step) | system | rules, documents | rule results | internal job; external validation service | ERROR: to IN_REVIEW (SIMPL-10611/AC3); stuck: to IN_REVIEW (SIMPL-12206/AC2); retry by NOTARY (SIMPL-6362) | EVALUATING / IN_REVIEW, APPROVED or IN_PROGRESS | B-003, B-004 |
| BP03A.03 review | NOTARY | request, documents, rule results, comments | approve, reject with cause, request revision | API `.../approve`, `.../reject`, `.../requestRevision`; e-mail to applicant (SIMPL-19833) | reject and revision: defined; approve: open (B-006) | IN_REVIEW / APPROVED, REJECTED or IN_PROGRESS | B-003, B-006, B-007, B-013 |
| BP03A.04 trigger monetisation | Governance Authority or onboarding (open) | agreement, approval | BP14 started | none defined | none defined | APPROVED / APPROVED | B-002, B-007 |
| BP03A.05 identity attributes | NOTARY | template defaults, selection | attributes on request; assigned in Security Attributes Provider at approval | API `GET/PUT .../identityAttributes`; at approval sync call to Security Attributes Provider (TCV) | approval blocked without attributes (SIMPL-8228/AC6); assignment failure open | IN_REVIEW / IN_REVIEW (stories) or after APPROVED (process) | B-004, B-006 |
| BP03A.06 agent deployment | APPLICANT | Simpl-Open modules | running agent | none (applicant infrastructure) | out of scope | APPROVED / APPROVED | none (out of scope) |
| BP03A.07 keypair and CSR | applicant agent (Authentication Provider) | none | keypair in Vault, CSR | Participant Utility UI (other component) | out of scope | APPROVED / APPROVED | none (out of scope) |
| BP03A.08 create and sign credential | Identity Provider, EJBCA | CSR | Tier 2 credential | CSR upload: Onboarding UI, then Tier 1 gateway, then Identity Provider (TCV); or via onboarding (dynamic view) | none defined | APPROVED / APPROVED (no state) | B-005, B-012 |
| BP03A.09 provide credential | Identity Provider, Onboarding UI | credential | download link (SIMPL-4637/AC2); credentialId on request (SIMPL-22405) | open | none defined | APPROVED / APPROVED | B-005 |
| BP03A.10 store and install | applicant agent | credential | installed credential; Tier 1 key sent to Identity Provider | event "credential installed" on participant side; Tier 2 call to Identity Provider | out of scope | APPROVED / APPROVED | B-005, B-008 |
| BP03A.11 notice of success | not named | none | notice | not named; only e-mail at APPROVED exists | none defined | APPROVED / APPROVED | B-008 |
| BP03A.12 notice of rejection | system (e-mail) | rejection | e-mail with cause | e-mail (SIMPL-19833/AC3); sender open | none defined | REJECTED / REJECTED | B-007, B-009 |
| Expiry (no BP step) | system | expiration timeframe | rejected (SIMPL-6248) or deleted (SIMPL-19833/AC6) | internal job; e-mail | job error logged (SIMPL-6248/AC5) | IN_PROGRESS / REJECTED | B-009 |
| Withdrawal and deletion (no BP step) | APPLICANT, NOTARY, system | request id | request, documents, maybe account deleted | API `DELETE /onboardingRequests/{id}`; deletion job | what is undone is open | IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED / none | B-010, B-011 |

### Where the process and the states disagree

- **EVALUATING** is reached by no process step (B-003).
- **IN_PROGRESS after review** (revision, temporary rejection) is shown in the process as "start over from BP03A.01", which reads as a new request (B-003).
- **APPROVED without a NOTARY** (automatic approval) skips BP03A.05 (B-004).
- **No state after APPROVED**, while five process steps (.06 to .10) and the outcome "Participant onboarded" follow it (B-005).
- **REJECTED by expiry** and **deletion** are reached by no process step (B-009, B-010).
- **BP03A.02 and BP03A.04** change no state (B-002).

## 22a triage in numbers

| 22a check | Reported | Out of scope | Covered under another name | Placed in a process step | Outside the process | Real gap |
|---|---|---|---|---|---|---|
| BP-01 (detailed) | 7 | 4 | 0 | n/a | n/a | 3 |
| BP-02 | 0 | 0 | 0 | n/a | n/a | 0 |
| BP-03 (stories) | 54 | n/a | n/a | 20 | 27 | 7 |
| BP-04 | 0 | n/a | n/a | n/a | n/a | 0 |

**BP-01.** Out of scope: BA-001 (3A.4.1 credential creation: Identity Provider and EJBCA), BA-003 (3A.4.3 installation services: applicant agent), BA-005 (3A.4.5 installation status UI: Participant Utility UI), BA-007 (3A.4.7 attribute check: applicant agent and Security Attributes Provider). Real gaps: BA-002 and BA-004 (3A.4.2 credential request and 3A.4.4 tracking: the Onboarding UI shows the CSR and download, so ownership is open; B-005) and BA-006 (3A.4.6 notice of completion; B-008). The step-level gaps BP03A.06, .07, .08, .10 are out of scope; BP03A.02, .04 (B-002) and .11 (B-008) are real.

**BP-03, placed in a process step (20).**
- BP03A.01: SIMPL-259 (BA-010), 4653 (BA-017), 4690 (BA-019), 23296 (BA-044), 24271 (BA-049), 24290 (BA-050), 31308 (BA-054), 31476 (BA-057).
- BP03A.03: SIMPL-273 to 276 (BA-013 to BA-016), 4655 (BA-018), 5152 (BA-024), 24267 (BA-046), 24268 (BA-047), 31016 (BA-051), 31472 (BA-055), 31473 (BA-056).
- BP03A.09: SIMPL-22405 (BA-043, credentialId part; its expiry part belongs to the expiry exit).

**BP-03, outside the process (27).**
- Prerequisite BP02, procedure configuration (18): SIMPL-4746, 4747, 5114, 5115, 5691, 8410, 8887, 9745, 9746, 18234, 18235, 18911, 20516, 20517, 20519, 20532, 20637, 24176 (BA-020 to BA-023, BA-025, BA-029 to BA-032, BA-034, BA-035, BA-037 to BA-042, BA-045).
- Cross-cutting, access and audit (8): SIMPL-246, 255, 271, 272 (access, BA-008, BA-009, BA-011, BA-012), 6273 (state machine, BA-027), 6620, 31516, 32181 (logs, BA-028, BA-060, BA-061).
- Other component (1): SIMPL-18671, Participants Management (BA-036; see F-054).

**BP-03, real gap: no process step exists (7).** Expiry: SIMPL-5693 (BA-026; B-009). Withdrawal, deletion and retention: SIMPL-10115, 24269, 31018, 31019, 31514, 31515 (BA-033, BA-048, BA-052, BA-053, BA-058, BA-059; B-010).
