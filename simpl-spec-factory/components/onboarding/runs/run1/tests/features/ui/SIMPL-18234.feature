@ui
Feature: SIMPL-18234 UI IMPROVEMENT Governance Authority fills application instructions on an onboarding procedure template
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-18234_AC1 @D21
  Scenario: SIMPL-18234 AC1 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role When I open
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role
      """
    When the UI user does
      """
      I open the Onboarding Procedure Template creation page
      """
    Then the UI shows
      """
      Then I want to see a non-mandatory textarea field where I can insert multiline application instructions
      """

  @ui @AC_SIMPL-18234_AC2 @D21
  Scenario: SIMPL-18234 AC2 GIVEN I am creating an Onboarding Procedure Template with application instructions When I
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am creating an Onboarding Procedure Template with application instructions
      """
    When the UI user does
      """
      I click the button to save changes
      """
    Then the UI shows
      """
      Then the template is successfully saved with the application instructions included
      """

  @ui @AC_SIMPL-18234_AC3 @D21
  Scenario: SIMPL-18234 AC3 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role When I open
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role
      """
    When the UI user does
      """
      I open the Onboarding Procedure Template update page
      """
    Then the UI shows
      """
      Then I want to see a non-mandatory textarea field where I can update multiline application instructions
      """

  @ui @AC_SIMPL-18234_AC4 @D21
  Scenario: SIMPL-18234 AC4 GIVEN I am updating an Onboarding Procedure Template with application instructions When I
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am updating an Onboarding Procedure Template with application instructions
      """
    When the UI user does
      """
      I click the button to save changes
      """
    Then the UI shows
      """
      Then the template is successfully saved with the application instructions included
      """

  @ui @AC_SIMPL-18234_AC5 @D21
  Scenario: SIMPL-18234 AC5 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role When I open
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role
      """
    When the UI user does
      """
      I open the Onboarding Procedure Template update page And navigate to the documents or rules tab
      """
    Then the UI shows
      """
      Then I want to see a warning that suggests "Make sure the application instructions info accurately explains the required documents and rules defined in this section."
      """

  @ui @AC_SIMPL-18234_AC6 @D21
  Scenario: SIMPL-18234 AC6 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role When I open
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the Tier 2 authorization manager (T2IAAM) role
      """
    When the UI user does
      """
      I open the Onboarding Procedure Template detail page And the application instruction field has been filled
      """
    Then the UI shows
      """
      Then I want to see the application instructions for that onboarding template
      """
