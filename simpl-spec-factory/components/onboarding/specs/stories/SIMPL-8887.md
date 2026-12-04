# SIMPL-8887: [UI] Add the "name" attribute to document templates
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-12-20, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-8887 (collected 2026-12-02)

## Description and acceptance criteria

Description\
**When** creating a document validation rule (see [https://jira.simplprogramme.eu/browse/SIMPL-6364]) the user must select the document associated with the rule (see the foreign key between the validation_rule and the document_template table in the [Data Model](https://confluence.simplprogramme.eu/display/SIMPL/8921+-+Onboarding+Request+Validation%2C+Tracking+and+Monitoring#id-8921OnboardingRequestValidation,TrackingandMonitoring-DataModel]).

Currently, the only readable attribute of a document template is the "Description" (see the document_template table in the [Physical Data Model](https://confluence.simplprogramme.eu/pages/viewpage.action?pageId=28148033) of Onboarding Microservice), which may be too long to be rendered in a dropdown menu for the document selection during the creation of an onboarding rule. Additionally, while the description is useful for a user with the APPLICANT role to understand precisely which document has to be uploaded, the governance authority representative needs a short name to identify the document templates and reference them in other sections of the onboarding request template (i.e. rule templates as explained below).

To help the governance authority representative read a short meaningful name in the dropdown menu of a rule creation section, add the required "name" attribute to the Document Template entity so that the document template name is shown to the user instead of the document template description.

![image-2025-01-15-16-13-50-463.png|width=861,height=340]

**As A**

Dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role, viewing details of an onboarding template for a given participant type.

**I want** to

via a UI, be able to add a document name to a document template

**So that**

a short descriptive name can be read and used whenever a pointer to a document must be shown

Acceptance Criteria\
# Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) when navigating to the Documents tab of an onboarding procedure template I want to create one or more document templates and see a mandatory input field where I can insert a name for each template\
# Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) when navigating to the Documents tab of an onboarding procedure template I want to update a document template and modify the mandatory input field where I can modify the name for each template\
# Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) when navigating to the Documents tab of an onboarding procedure template I want to see the list of document templates and for each document template I should see the name attribute
