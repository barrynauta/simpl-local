# SIMPL-6620: [API] Event Log for status changes
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-25, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6620 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

Dataspace Governance authority

**I want** to

be sure that the onboarding app keeps track of all the status changes of an onboarding request (see [https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine])

**So that**

I am able to better reconstruct the workflow of the onboarding request and lays the groundwork for a notification/warning system that helps the parties involved in the onboarding request (e.g. notify the NOTARY when the request transitions to IN REVIEW or notify the APPLICANT when the request transitions to IN PROGRESS, REJECTED or APPROVED).

Acceptance Criteria\
# When the state of the onboarding request changes due to an action of the involved parties, an event of type STATUS CHANGED must be inserted in the event log table described here [https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+Event+Log]
