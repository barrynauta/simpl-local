# SIMPL-4697: [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-16, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-4697 (collected 2026-12-02)

## Description and acceptance criteria

This user story improves the actual rejection procedure putting the rejection cause. Related to SIMPL-278

**As A**

dataspace governance authority user with the Tier2 authorization operator (NOTARY) role viewing the information page of a specific onboarding request that is not yet approved nor rejected, willing to reject the onboarding request,

**I want** to

write the rejection cause after clicking the reject button

**So that**

the onboarding request will be closed and the rejection cause will be available to the applicant dataspace participant

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page not yet approved or rejected, willing to reject the onboarding request, I should see a "Reject" button on the page.\
# Given that I am a dataspace governance authority user with the NOTARY role, clicking the "Reject" button, I should see a text box or text area that allows me to write the rejection cause.\
# Given that I am a dataspace governance authority user with the NOTARY role, willing to write the rejection cause, I should be able to type in the text box or text area and enter the rejection cause.\
# Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, I should be able to save or submit the rejection cause and see the onboarding request status changed to "Rejected".\
# Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, the rejection cause should be saved and displayed in the onboarding request information page, with a timestamp and my username.
