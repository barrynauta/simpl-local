@ui
Feature: SIMPL-8228 UI Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-8228_AC1 @D17
  Scenario: SIMPL-8228 AC1 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity at
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template
      """
    When the UI user does
      """
      I navigate to the Recap tab of a newly created onboarding request associated with the template
      """
    Then the UI shows
      """
      THEN I should see an overview of the default attributes for the Onboarding Request
      """

  @ui @AC_SIMPL-8228_AC2 @D17
  Scenario: SIMPL-8228 AC2 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity at
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template
      """
    When the UI user does
      """
      I navigate to the Identity Attributes tab of an onboarding request associated with the template
      """
    Then the UI shows
      """
      THEN I should be able to click the "Add Attribute" button and see a pop-up window that shows the list of the data space identity attributes that are not currently assigned to the onboarding request
      """

  @ui @AC_SIMPL-8228_AC3 @D17
  Scenario: SIMPL-8228 AC3 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity at
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template
      """
    When the UI user does
      """
      I navigate to the Identity Attributes tab of an onboarding request associated with the template AND click the "Add Attribute" button
      """
    Then the UI shows
      """
      THEN I can select a new attribute and add it to the onboarding request
      """

  @ui @AC_SIMPL-8228_AC4 @D17
  Scenario: SIMPL-8228 AC4 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity at
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template
      """
    When the UI user does
      """
      I add a new identity attribute to the onboarding request via pop-up window AND click on the SAVE button
      """
    Then the UI shows
      """
      THEN the new attribute list is saved along the onboarding request
      """

  @ui @AC_SIMPL-8228_AC5 @D17
  Scenario: SIMPL-8228 AC5 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity at
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attributes have been defined for the onboarding template
      """
    When the UI user does
      """
      I click the "trash" icon of an identity attribute AND click on the SAVE button
      """
    Then the UI shows
      """
      THEN the identity attribute is deleted from the onboarding request
      """

  @ui @AC_SIMPL-8228_AC6 @D17
  Scenario: SIMPL-8228 AC6 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN REVIEW AND neither default identity attributes nor custom ones are associated to the onboarding request
      """
    When the UI user does
      """
      I try to approve the onboarding request
      """
    Then the UI shows
      """
      THEN I should see a pop-up message warning me that the participant will be onboarded without identity attributes.
      """

  @ui @AC_SIMPL-8228_AC7 @D17
  Scenario: SIMPL-8228 AC7 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN REVIEW AND some selected identity attributes have been disabled from the data space
      """
    When the UI user does
      """
      I try to approve the onboarding request
      """
    Then the UI shows
      """
      THEN I should see a pop-up message warning me that "Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes"?
      """
