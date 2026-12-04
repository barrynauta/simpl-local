# SIMPL-6273: [API] Manage the Onboarding Request states as a state machine
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-16, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6273 (collected 2026-12-02)

## Description and acceptance criteria

**As a**

Dataspace Governance Authority

**I want** to

manage state changes using the state machine described here [https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine]

**So that**

the transition between states is enforced by considering the current state and the role of the user (APPLICANT or NOTARY)

Acceptance Criteria\
# the system logic related to approval (SIMPL-5504), rejection (SIMPL-5505), submission (SIMPL-6284), request for revision (SIMPL-6270) of an onboarding request uses the state machine to validate state changes\
# the system keeps track of the timestamp of the latest state change
