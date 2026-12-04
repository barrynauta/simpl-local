# SIMPL-1152: [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-06-28, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-1152 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the Tier 2 authorization operator role, in the onboarding administration dashboard, viewing the paginated table list of Identity Attributes available to be distributed to the applicant participant with all selected Identity Attributes

**I want** to

unselect a subset of the shown item

**So that**

I decide what are the ABAC permissions for the applicant participant

Acceptance Criteria:\
# Given that the user is logged in with the NOTARY role, and is viewing the paginated table list of Identity Attributes available to be distributed to the applicant participant, when the user unselects a subset of the shown Identity Attributes, then the system updates the selection status of the unselected Identity Attributes to "not selected".\
# Given that the user unselects a subset of the shown Identity Attributes, then the system updates the display of the selected Identity Attributes to reflect the changes, and ensures that only the selected Identity Attributes are displayed as "selected" to the applicant participant.\
# Given that the user unselects o select back a subset of the shown Identity Attributes, and clicks on "Approve" button, then the system assign the selected Identity Attributes to the applicant participant
