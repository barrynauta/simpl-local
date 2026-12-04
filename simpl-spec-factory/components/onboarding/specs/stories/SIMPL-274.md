# SIMPL-274: [UI] Onboarding administration dashboard for NOTARY role – requests are present
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-274 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard

**I want** to

see the onboarding requests table list with this heading:\
- status (in progress/accepted/rejected);\
- requester email;\
- participant type;\
- request date.

**So that**

I view a paginated list of onboarding requests

Linked Sovereign X US ID: ARU_US_031

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".\
# Given that the onboarding administration dashboard displays a list of onboarding requests, when there are requests present, the table should populate with relevant data for each request, including the status (in progress/accepted/rejected), requester email, participant type, and request date.\
# Given that the onboarding administration dashboard displays a list of onboarding requests, when I navigate to subsequent pages of the paginated list, if pagination is implemented, I should be able to view additional requests on each page, ensuring that all requests are accessible and manageable within the dashboard.
