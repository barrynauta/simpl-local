# SIMPL-7923: [UI] Governance Authority manages content check validation rules on onboarding procedure template
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-11-28, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-7923 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role, viewing details of an onboarding template for a given participant type.

**I want** to

via UI, manage the list of CONTENT CHECK validation rules for each onboarding procedure template

So that

I can define the parameters supporting the automatic validation of the content of a document and support the users with NOTARY role during the approval or rejection process of onboarding requests

Acceptance Criteria\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M) AND I navigate to the read only screen of an onboarding procedure template AND no rules have been created WHEN the Rules tab is opened,  THEN a message is displayed * *saying that "No rules have been created". **\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M) AND I navigate to the read only screen of an onboarding procedure template AND rules have been created WHEN the Rules tab is opened, THEN I should see the list of the already created rules **\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M) AND I navigate to the read only screen of an onboarding procedure template AND no document templates have been defined, WHEN the Rules tab is opened, THEN I should see a message saying that no rules can be created if there are no documents\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M) AND I navigate to the read only screen of an onboarding procedure template AND a document template has been defined, WHEN the Rules tab is opened, THEN I should see an "Edit Rules" button that allows me to enter the rule editor mode.\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M) AND I navigate to rule tab of an onboarding procedure template WHEN I click the Edit Rules button THEN I should see a button that allows me to create a new Content Check Rule\
**Given** I am logged in as Tier 2 authorization Manager (T2IAA_M), navigating to the Rules tab in edit mode, WHEN I click on the button to create a CONTENT CHECK rule, THEN I should see a section that allows me to input the rule name, rule description, document template, enabled flag, required flag, autoapprove flag and the HTTP endpoint of the external validation service\
**Given** I am logged in as Tier 2 Authorisation Manager (T2IAA_M) navigating to the Rules tab of an onboarding procedure template AND at least one rule has been defined WHEN I click the "Edit Rules" button THEN the form to update the rule is shown and I can modify all the fields except from the rule type\
**Given** I am logged in as Tier 2 Authorisation Manager (T2IAA_M) navigating to the Rules tab of an onboarding procedure template AND I clicked the Edit rules button WHEN I click the "Save Changes" button THEN the existing rules are updated and the new ones are created.{}
