# SIMPL-8228: [UI] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-12-04, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-8228 (collected 2026-12-02)

## Description and acceptance criteria

This story, along with the related SIMPL-7929, replaces SIMPL-1152. In SIMPL-10175, identity attributes and their mapping with the participant type and the onboarding procedure template were moved from the Security Attributes Provider component to the Onboarding component. This change requires the implementation of new APIs and corresponding modifications to the UI.

---

**As A**

dataspace governance authority user with the **Tier2 authorization operator (NOTARY)** role viewing the information page of a specific onboarding request

**I want** to**

via UI, be able to select any identity attribute defined in the data space, while also being aware of the predefined attributes for the related onboarding procedure template

**So that**

I can finetune the access to functionalities and assets of the participant once fully onboarded

**Acceptance Criteria**

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template WHEN I navigate to the Recap tab of a newly created onboarding request associated with the template THEN I should see an overview of the default attributes for the Onboarding Request**

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template WHEN I navigate to the Identity Attributes tab of an onboarding request associated with the template THEN I should be able to click the "Add Attribute" button and see a pop-up window that shows the list of the data space identity attributes that are not currently assigned to the onboarding request**

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template WHEN I navigate to the Identity Attributes tab of an onboarding request associated with the template AND click the "Add Attribute" button THEN I can select a new attribute and add it to the onboarding request**

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template WHEN I add a new identity attribute to the onboarding request via pop-up window AND click on the SAVE button THEN the new attribute list is saved along the onboarding request**

# GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template WHEN I click the "trash" icon of an identity attribute AND click on the SAVE button THEN the identity attribute is deleted from the onboarding request

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN REVIEW AND neither default identity attributes nor custom ones are associated to the onboarding request WHEN I try to approve the onboarding request THEN I should see a pop-up message warning me that the participant will be onboarded without identity attributes.**

# **GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN REVIEW AND some selected identity attributes have been disabled from the data space WHEN I try to approve the onboarding request THEN I should see a pop-up message warning me that "Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes"?**
