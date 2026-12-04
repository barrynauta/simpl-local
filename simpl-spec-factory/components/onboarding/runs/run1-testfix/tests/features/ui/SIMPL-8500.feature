@ui
Feature: SIMPL-8500 UI Governance Authority manages composite validation rules on onboarding procedure template
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-8500_AC1 @D8
  Scenario: SIMPL-8500 AC1 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND composite rules have been created
      """
    When the UI user does
      """
      the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see the list of the already created rules and the composite rules can be expanded to see child rules
      """

  @ui @AC_SIMPL-8500_AC2 @D8
  Scenario: SIMPL-8500 AC2 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template
      """
    When the UI user does
      """
      I click on a composite rule preview title
      """
    Then the UI shows
      """
      THEN I should see the composite rule detail preview along the child rules
      """

  @ui @AC_SIMPL-8500_AC3 @D8
  Scenario: SIMPL-8500 AC3 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template
      """
    When the UI user does
      """
      I click on the "Edit rules" button
      """
    Then the UI shows
      """
      THEN I should be able to modify the heading of the composite rule by modifying the rule name, rule description, enabled flag, required flag, autoapprove flag
      """

  @ui @AC_SIMPL-8500_AC4 @D8
  Scenario: SIMPL-8500 AC4 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      I click the edit icon of a child rule
      """
    Then the UI shows
      """
      THEN I should see the child rule in edit mode and the rule menu on the side highlights the currently selected rule
      """

  @ui @AC_SIMPL-8500_AC5 @D8
  Scenario: SIMPL-8500 AC5 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      I click the add child rule
      """
    Then the UI shows
      """
      THEN I should be able to add a child rule of type PRESENCE, CONTENT or COMPOSITE
      """

  @ui @AC_SIMPL-8500_AC6 @D8
  Scenario: SIMPL-8500 AC6 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      I click on the trash icon
      """
    Then the UI shows
      """
      THEN I should be prompted to confirm the removal of the child rule
      """

  @ui @AC_SIMPL-8500_AC7 @D8
  Scenario: SIMPL-8500 AC7 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      any validation error is detected in a presence check rule at any level (due to a missing or invalid parameter such as name, description, validation interval, document template)
      """
    Then the UI shows
      """
      THEN the error should be highlighted and the save button disabled
      """

  @ui @AC_SIMPL-8500_AC8 @D8
  Scenario: SIMPL-8500 AC8 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      any validation error is detected in a content check rule at any level (due to a missing or invalid parameter such as name, description, validation interval, document template, external validation endpoint)
      """
    Then the UI shows
      """
      THEN the error should be highlighted and the save button disabled
      """

  @ui @AC_SIMPL-8500_AC9 @D8
  Scenario: SIMPL-8500 AC9 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      any validation error is detected in a composite rule at any level (due to a missing or invalid parameter such as name, description, validation interval, document template or due to less than two child rules defined)
      """
    Then the UI shows
      """
      THEN the error should be highlighted and the save button disabled
      """

  @ui @AC_SIMPL-8500_AC10 @D8
  Scenario: SIMPL-8500 AC10 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule
      """
    When the UI user does
      """
      the nesting level has reached the configured maximum
      """
    Then the UI shows
      """
      THEN I should NOT be able to add a child rule
      """

  @ui @AC_SIMPL-8500_AC11 @D8
  Scenario: SIMPL-8500 AC11 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I am editing a composite rule and no validation error are detected in the rule at any level
      """
    When the UI user does
      """
      I Click on the Save Changes button
      """
    Then the UI shows
      """
      then the composite rule is persistent and the UI is back to the read only state
      """

  @ui @AC_SIMPL-8500_AC12 @D8
  Scenario: SIMPL-8500 AC12 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab in edit mode
      """
    When the UI user does
      """
      I click on the button to create a COMPOSITE rule
      """
    Then the UI shows
      """
      THEN I should see a section that allows me to input the rule name, rule description, enabled flag, required flag and the autoapprove flag
      """
