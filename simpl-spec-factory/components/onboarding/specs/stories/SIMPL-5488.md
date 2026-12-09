# SIMPL-5488: [API] Applicant dataspace participant submits the credentials creation
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-01, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5488 (collected 2026-12-09)

## Description and acceptance criteria

**As A**\
user responsible for an onboarded participant logged in to the Public Dataspace Onboarding Site (APPLICANT) with a previously generated CSR ([https://confluence.simplprogramme.eu/x/EUobAQ])\
**I want** to\
via an API, submit the CSR\
**So that**\
I can receive the credentials and join the agent in the dataspace

Acceptance Criteria:\
# Given that the user is logged in and authorized with access to the Public Dataspace Onboarding Site, when the user sends a PUT request to /participants/{participantId}/csr with a valid CSR in PEM format and a reference to a participant identifier, the response status code is 201 Created, and the response body contains the information contained in the uploded CSR.\
# Given that the user is submitting a request for credential creation, the CSR provided in the request body must be in PEM-encoded format. If the CSR is not properly formatted (e.g., incomplete or not in PEM format), the response status code is 400 Bad Request.\
# Given that the user includes an onboarding request identifier in the API call, the system must verify that the onboarding request is:\
## Approved.\
## Belongs to the user making the API call.\
# Given that the user submits a valid CSR and participant identifier that belongs to the applicant user, then the system process the CSR and store it, related to the approved participant.\
# If the onboarding request is not approved or does not belong to the user, the response status code is 401 Unauthorized.\
**Given** that the participant identifier is invalid or non-existent, when the user submits a PUT request with the identifier, the response status code is 404 Not Found.*
