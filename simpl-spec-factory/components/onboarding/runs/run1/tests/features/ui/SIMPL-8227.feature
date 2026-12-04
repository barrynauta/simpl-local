@ui
Feature: SIMPL-8227 UI Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-8227_AC1 @D17
  Scenario: SIMPL-8227 AC1 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the details pa
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the details page of a newly created onboarding template for a given participant type
      """
    When the UI user does
      """
      I open the Identity Attributes tab
      """
    Then the UI shows
      """
      THEN I should see an empty list of identity attributes AND an "Edit Attributes" button that allow me to add them to the template
      """

  @ui @AC_SIMPL-8227_AC2 @D17
  Scenario: SIMPL-8227 AC2 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the details pa
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the details page of a newly created onboarding template for a given participant type
      """
    When the UI user does
      """
      I open the Identity Attributes tab and click the "Edit Attributes" button
      """
    Then the UI shows
      """
      THEN I should see an empty list of identity attributes AND an "Add Attribute" button that allow me to add them to the template
      """

  @ui @AC_SIMPL-8227_AC3 @D17
  Scenario: SIMPL-8227 AC3 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity A
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity Attributes tab of an onboarding template for a given participant type
      """
    When the UI user does
      """
      I click the "Add Attribute" button
      """
    Then the UI shows
      """
      THEN I should see a pop-up window that allows me to choose a subset of identity attributes pre-defined for the data space
      """

  @ui @AC_SIMPL-8227_AC4 @D17
  Scenario: SIMPL-8227 AC4 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity A
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity Attributes tab of an onboarding template for a given participant type AND open the pop-up window with the list of available identity attributes
      """
    When the UI user does
      """
      I select one or more attributes and I click the add button
      """
    Then the UI shows
      """
      THEN the popup closes and the attribute is added to the identity attributes of the onboarding template AND by clicking the SAVE button I confirm the selected attributes
      """

  @ui @AC_SIMPL-8227_AC5 @D17
  Scenario: SIMPL-8227 AC5 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity A
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorization Manager (T2IAAM) navigating to the Identity Attributes tab of an onboarding template for a given participant type and seeing the list of the identity attributes for the onboarding template
      """
    When the UI user does
      """
      I click on the "trash" icon to delete an identity attributes from the Onboarding Template and click the SAVE button to confirm
      """
    Then the UI shows
      """
      THEN the deleted identity attributes will be unlinked from the onboarding procedure template and the Identity Attributes section switches in the read only state by showing the "Edit attributes" button
      """
