# SIMPL-1148: [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-06-28, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-1148 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier 2 authorization operator_ role, in the onboarding administration dashboard, viewing a specific onboarding request information page not yet approved or rejected

**I want** to

See a paginated table list of Identity Attributes assigned to the Participant Type selected by the applicant dataspace participant

**So that**

I view which Identity Attributes are available to be distributed to the applicant participant

Acceptance Criteria:\
# Given that the user is logged in with the NOTARY role, and is viewing a specific onboarding request information page not yet approved or rejected, then the system displays a paginated table list of enabled Identity Attributes assignable to the selected applicant participant (driven by the applicant participant selected Participant Type).\
# Given that the paginated table list of Identity Attributes is displayed, when the user navigates through the pagination, then the system loads the next set of Identity Attributes assignable to the applicant participant, and displays them in the table list.\
# Given that the paginated table list of Identity Attributes is displayed, then each row in the table list contains the following information: Identity Attribute Identifier, Code, and a boolean indicator showing whether the Identity Attribute is assignable to a participant's local role.
