# The 19 agent-credential stories against upstream (9 December 2026)

Question: journal O5 left 19 stories out of the Onboarding build (epics SIMPL-2257, SIMPL-32450, SIMPL-32443) as "credentials in the participant agent, probably other components". Under the rule "replicate upstream, no new features" (O41), which of them does upstream build in Onboarding?

Method: read the upstream code. Onboarding UI `onboarding-fe` (applicant), Identity Provider `identity-provider-be` and `identity-provider-fe` (authority admin), Authentication Provider `authentication-provider-be` and `authentication-provider-fe` (the participant agent). First check, by code reading per story title; acceptance criteria not yet read one by one.

## Result

Upstream Onboarding builds one feature from this set, on the applicant's request page: **upload a CSR and download the credential once the request is APPROVED.** The factory build (run 3) does not have it. The other stories live in the Identity Provider or in the agent and stay out.

### In the Onboarding UI upstream (9 stories): gap in the build

`onboarding-fe/src/app/application/onboarding-request/onboarding-request.component.{ts,html}`:
- Shown only when the request status is APPROVED (html line 6).
- Upload CSR: `participantService.updateParticipantCSR(participantId, {csr})`, an Identity Provider tier 1 v2 call (ts lines 592-620). Disabled once a credential exists (html lines 8-10).
- Download credential: if the request has no credentialId, `createCredential(participantId)` at the Identity Provider, then `PATCH /v1/onboardingRequests/{id}` with the new credentialId, then download as PEM; else `getCredential(credentialId)` (ts lines 638-652). Disabled until a CSR is installed and once the credential is installed (html lines 16-19).

| Story | Title (short) | Note |
|---|---|---|
| SIMPL-4636 | Applicant submits a credentials request for the approved request | CSR upload |
| SIMPL-17944 | Applicant submits a credentials request (refactor) | CSR upload |
| SIMPL-5488 | [API] Applicant submits the credentials creation | API is the Identity Provider's (updateParticipantCSR); the UI call is in Onboarding |
| SIMPL-15726 | Prevent CSR upload if credentials are installed | disabled state |
| SIMPL-268 | Applicant with approved request downloads credentials | download |
| SIMPL-5594 | Participant downloads credentials | download |
| SIMPL-17945 | Participant downloads credentials (refactor) | download |
| SIMPL-22408 | Participant downloads credentials (improvement) | download |
| SIMPL-17750 | Disable download once the credential is installed | disabled state |

The backend part the build already has: `credentialId` on the request and the PATCH that stores it (SIMPL-22405, in scope).

### Not in upstream at all (1 story)

| Story | Title | Note |
|---|---|---|
| SIMPL-269 | Applicant with a rejected request downloads credentials | Upstream shows the credential block only for APPROVED. Old story; newer download stories have no rejected case |

### In the Identity Provider (1 story): out of scope

| Story | Title | Where upstream |
|---|---|---|
| SIMPL-324 | NOTARY initialises the credentials creation | identity-provider-fe, participant detail page |

### In the participant agent (8 stories): out of scope

Upstream: authentication-provider-be and authentication-provider-fe (agent configuration, key pair, credentials, OCSP).

| Story | Title |
|---|---|
| SIMPL-13973 | Setting up the agent for the first time: install credentials |
| SIMPL-282 | Onboarded participant installs the credentials (Tier 2) |
| SIMPL-5595 | Participant installs the newer credential |
| SIMPL-15669 | Agent verifies credential validity via OCSP before installation |
| SIMPL-14459 | Agent communicates its Tier 1 public key to the governance authority |
| SIMPL-14685 | Agent notifies the governance authority before credential installation |
| SIMPL-4042 | Agent communicates the Keycloak public key to the governance authority |
| SIMPL-2837 | Participant initialises the local attribute copy |

## What it means

- The scope gap shrinks from 19 stories to one UI feature (9 stories) on the applicant page, calling the Identity Provider's published tier 1 v2 API.
- Proposed: add the 9 stories to the input set for run 4, as a dated addition like O35. The Identity Provider calls go to a stub in the factory test stack and to the real Identity Provider in the full R4.1 stack.
- SIMPL-269 stays out (upstream does not do it; newer stories win, D1).
- SIMPL-324 and the 8 agent stories stay out: other components.
- To do before run 4: read the acceptance criteria of the 9 stories, and check them against the upstream UI.

Decision: Barry said yes on 9 December 2026 (journal O47). Added to sources.yaml for run 4.
