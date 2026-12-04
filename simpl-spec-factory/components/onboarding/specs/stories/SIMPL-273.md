# SIMPL-273: [UI] Onboarding administration dashboard for NOTARY role – no requests
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-273 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard without any onboarding requests

**I want** to

see an empty table list with this heading:\
- status (in progress/accepted/rejected);\
- requester email;\
- participant type;\
- request date.

**So that**

I view an empty paginated list of onboarding requests

Linked Sovereign X US ID: ARU_US_031

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".\
# Given that I am viewing the onboarding administration dashboard, when there are no onboarding requests present, the table should display a message indicating that there are no requests available, ensuring clarity for the user.
