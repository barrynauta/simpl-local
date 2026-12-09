# The 9 credential stories against the upstream UI (9 December 2026)

Collected 9 Dec 2026 with `collect_stories.py` (Jira PAT, mistral-small3.2 local, 9 of 9 word match 1.000). Added for run 4 by journal O47. Compared with upstream `onboarding-fe/src/app/application/onboarding-request/onboarding-request.component.{ts,html}` (repo head).

Newest story first, as rule D1 says (newest live story wins):

| Story | Created | Short |
|---|---|---|
| SIMPL-22408 | 2025-12-15 | Download: issue once, store credentialId, then re-download the same credential |
| SIMPL-17944 | 2025-09-08 | CSR upload through PUT tier1/v2/participants/{id}/csr |
| SIMPL-17945 | 2025-09-08 | Download through POST tier1/v2/participants/{id}/credentials |
| SIMPL-17750 | 2025-09-03 | Download disabled, with a tooltip, once the agent has an installed credential |
| SIMPL-15726 | 2025-07-16 | CSR upload disabled, with a message, once the agent has an installed credential |
| SIMPL-5594 | 2024-10-02 | Download after CSR; latest renewed credential |
| SIMPL-5488 | 2024-10-01 | [API] PUT /participants/{id}/csr: an Identity Provider operation |
| SIMPL-4636 | 2024-09-13 | CSR upload with RFC 5967 validation and messages |
| SIMPL-268 | 2024-04-30 | Download a compressed credentials archive |

## Where upstream and the stories agree

- The block shows only on an APPROVED request (html line 6; SIMPL-22408, 17945, 5594).
- CSR upload calls the Identity Provider `updateParticipantCSR` (PUT tier1/v2/participants/{participantId}/csr); a success and an error message (ts lines 592-620; SIMPL-17944, 4636). The CSR check itself (PEM, RFC 5967; 400 on a bad CSR) is the Identity Provider's (SIMPL-5488), not Onboarding's.
- First download: `createCredential` (POST tier1/v2/participants/{participantId}/credentials), then `PATCH /v1/onboardingRequests/{id}` with the credentialId, then download (ts lines 645-652; SIMPL-22408 AC2).
- File name `certificate.pem` and a success message (ts lines 659-665; SIMPL-22408 AC4).
- "CSR uploaded" is read from the Identity Provider `getParticipantCredentials` field `installedCSR` (ts lines 248-250).

## Where they differ

1. **Re-download.** SIMPL-22408 AC3 (newest): when a credential is already linked to the request, the button downloads it again with GET /credentials/{credentialId}, with no new credential. Upstream has that code (ts lines 639-643), but disables the button as soon as the request has a credentialId (html lines 16-19), so the re-download can never be clicked. SIMPL-17750 (older) disables the download once the credential is **installed in the agent**. Neither the Onboarding API nor the Identity Provider API says whether a credential is installed; upstream reads "credentialId set" as "installed".
2. **Button without a CSR.** SIMPL-22408 AC5 (newest) and SIMPL-5594: the download button is **not displayed** while no CSR is uploaded. SIMPL-17945: **disabled**. Upstream: shown, disabled, with the tooltip "upload CSR first".
3. **Archive.** SIMPL-268 asks for a compressed archive; every newer story and upstream download one PEM file. Superseded by SIMPL-22408 (D1).
4. **Renewal.** SIMPL-5594 AC2 asks for "the latest renewed credential". Newer SIMPL-22408 downloads the credential linked to the request; renewal is the Dataspace Governance Authority's work (SIMPL-15726, 17750). Superseded.

## Decision D78 (confirmed by Barry, 9 December 2026)

Spec first, newest story wins (D1), upstream fills the gaps (O44):
- CSR upload: as upstream; disabled with the message once the request has a credentialId (upstream's reading of "installed", SIMPL-15726; no other signal exists).
- Download: first click issues and links the credential (as upstream). Once linked, the button stays enabled and downloads the same credential again (SIMPL-22408 AC3, newest). This differs from upstream (unreachable branch) and from older SIMPL-17750; the upstream behaviour is logged as an upstream bug.
- Without a CSR: button not displayed (SIMPL-22408 AC5, newest).
- SIMPL-268 archive and SIMPL-5594 renewal: superseded, not built.
- SIMPL-5488: Identity Provider operation; the factory test stack stubs it with its published answers (201, 400, 401, 404).
