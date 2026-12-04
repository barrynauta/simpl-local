# SIMPL-4649: [UI] Dataspace Governace Authority request more documents for an onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-13, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-4649 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier2 authorization operator_ _(NOTARY)_ role, viewing the information page of a specific onboarding request that is not yet approved nor rejected

**I want** to

request additional documents that the applicant dataspace participant has to provide to continue the onboarding procedure

**So that**

I can analyze the onboarding request and the applicant dataspace participant can review and provide feedback to the request

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, viewing the information page of a specific onboarding request that is not yet approved or rejected, when I request additional documents, I should see a form to specify the additional documents required.\
# Given that I am specifying the additional documents required, for each document, I should be able to enter the expected mime type of the document (following [RFC6838](https://datatracker.ietf.org/doc/html/rfc6838)) and a description to explain the purpose of the requested document.\
# Given that I have specified the additional documents required, when I try to submit the form, the system does not permit to finish the action if any of the fields are not filled.\
# Given that I have successfully submitted the request for additional documents, when I view the onboarding request information page, I should see an update to the onboarding request status indicating that additional documents are requested.
