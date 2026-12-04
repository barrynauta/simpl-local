# SIMPL-8410: [API] Add the "name" attribute to document templates
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-12-09, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-8410 (collected 2026-12-02)

## Description and acceptance criteria

Description\
**When** creating a document validation rule (see [https://jira.simplprogramme.eu/browse/SIMPL-6364]) the user must select the document associated with the rule (see the foreign key between the validation_rule and the document_template table in the [Data Model](https://confluence.simplprogramme.eu/display/SIMPL/8921+-+Onboarding+Request+Validation%2C+Tracking+and+Monitoring#id-8921OnboardingRequestValidation,TrackingandMonitoring-DataModel]).

Currently, the only readable attribute of a document template is the "Description" (see the document_template table in the [Physical Data Model](https://confluence.simplprogramme.eu/pages/viewpage.action?pageId=28148033) of Onboarding Microservice), which may be too long to be rendered in a dropdown menu for the document selection during the creation of an onboarding rule.

To help the user read a short meaningful name in the dropdown menu of a rule creation section, add the required "name" attribute to the Document Template entity so that the document template name is shown to the user instead of the document template description.

![image-2024-12-11-12-33-38-719.png](image-2024-12-11-12-33-38-719.png)

**As A**

Dataspace governance authority user with the _Tier 2 authorization manager (T2IAA_M)_ role, viewing details of an onboarding template for a given participant type.

**I want** to

via API, be able to add a document name to a document template

**So that**

a short descriptive name can be read and used whenever a pointer to a document must be shown

Acceptance Criteria\
# Given that I am logged in as Dataspace governance authority user with the _Tier 2 authorization manager (T2IAA_M)_ I want to create an onboarding procedure template via PUT /onboarding-template/{participantType} and be able to define a name for each document template and the name is stored in the document template data along the description\
# Given that I am logged in as Dataspace governance authority user with the _Tier 2 authorization manager (T2IAA_M)_ I want to update an onboarding procedure template via PUT /onboarding-template/{participantType} and be able to update a name for each document template and the name is stored in the document template data along the description\
# Given that I am logged in as Dataspace governance authority user with the _Tier 2 authorization manager (T2IAA_M)_ I want to GET /onboarding-template/{participantType} and be able to read a name for each document template attached to the onboarding procedure template
