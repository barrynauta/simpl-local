@ui
Feature: Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template
  UI criteria of SIMPL-8227. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-8227_AC1 @D17
  Scenario: SIMPL-8227 AC1 ()GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the details page
    # ()GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the
    # details page of a newly created onboarding template for a given participant type
    # WHEN I open the Identity Attributes tab THEN I should see an empty list of identity
    # attributes AND an "Edit Attributes" button that allow me to add them to the
    # template()()(())
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Identity Attributes"
    Then the page shows the control "Edit Attributes"
    And the page does not show "{CODE:6}"

  @ui @AC_SIMPL-8227_AC2 @D17
  Scenario: SIMPL-8227 AC2 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the details page o
    # GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the
    # details page of a newly created onboarding template for a given participant type
    # WHEN I open the Identity Attributes tab and click the "Edit Attributes" button THEN
    # I should see an empty list of identity attributes AND an "Add Attribute" button that
    # allow me to add them to the template
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Identity Attributes"
    And the user clicks "Edit Attributes"
    Then the page shows the control "Add Attribute"
    And the page does not show "{CODE:6}"

  @ui @AC_SIMPL-8227_AC3 @D17
  Scenario: SIMPL-8227 AC3 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the Identity Attri
    # GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the
    # Identity Attributes tab of an onboarding template for a given participant type WHEN
    # I click the "Add Attribute" button THEN I should see a pop-up window that allows me
    # to choose a subset of identity attributes pre-defined for the data space
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Identity Attributes"
    And the user clicks "Edit Attributes"
    And the user clicks "Add Attribute"
    Then the dialog shows "{CODE:6}"
    And the dialog shows "{CODE:7}"

  @ui @AC_SIMPL-8227_AC4 @D17
  Scenario: SIMPL-8227 AC4 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the Identity Attri
    # GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the
    # Identity Attributes tab of an onboarding template for a given participant type AND
    # open the pop-up window with the list of available identity attributes WHEN I select
    # one or more attributes and I click the add button THEN the popup closes and the
    # attribute is added to the identity attributes of the onboarding template AND by
    # clicking the SAVE button I confirm the selected attributes
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Identity Attributes"
    And the user clicks "Edit Attributes"
    And the user clicks "Add Attribute"
    And the user picks "{CODE:6}" in the dialog
    And the user clicks "Add" in the dialog
    Then no dialog is shown
    And the page shows "{CODE:6}"
    When the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" has the identity attribute "{CODE:6}"

  @ui @AC_SIMPL-8227_AC5 @D17
  Scenario: SIMPL-8227 AC5 GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the Identity Attri
    # GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA M) navigating to the
    # Identity Attributes tab of an onboarding template for a given participant type and
    # seeing the list of the identity attributes for the onboarding template WHEN I click
    # on the "trash" icon to delete an identity attributes from the Onboarding Template
    # and click the SAVE button to confirm THEN the deleted identity attributes will be
    # unlinked from the onboarding procedure template and the Identity Attributes section
    # switches in the read only state by showing the "Edit attributes" button
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the onboarding procedure template for "APPLICATION_PROVIDER" has the identity attributes "{CODE:6}"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Identity Attributes"
    And the user clicks "Edit Attributes"
    And the user clicks the trash icon of "{CODE:6}"
    And the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" has no identity attribute
    And the page shows the control "Edit Attributes"
