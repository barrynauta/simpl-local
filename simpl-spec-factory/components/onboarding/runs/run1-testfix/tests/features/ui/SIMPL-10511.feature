@ui
Feature: SIMPL-10511 UI Governance Authority manages presence check validation rules on onboarding procedure template
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-10511_AC1 @D8
  Scenario: SIMPL-10511 AC1 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND no rules have been created
      """
    When the UI user does
      """
      the Rules tab is opened
      """
    Then the UI shows
      """
      THEN a message is displayed saying that "No rules have been created"
      """

  @ui @AC_SIMPL-10511_AC2 @D8
  Scenario: SIMPL-10511 AC2 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND rules have been created
      """
    When the UI user does
      """
      the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see the list of the already created rules
      """

  @ui @AC_SIMPL-10511_AC3 @D8
  Scenario: SIMPL-10511 AC3 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND no document templates have been defined
      """
    When the UI user does
      """
      the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see a message saying that no rules can be created if there are no documents
      """

  @ui @AC_SIMPL-10511_AC4 @D8
  Scenario: SIMPL-10511 AC4 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND a document template has been defined
      """
    When the UI user does
      """
      the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see an "Edit Rules" button that allows me to enter the rule editor mode.
      """

  @ui @AC_SIMPL-10511_AC5 @D8
  Scenario: SIMPL-10511 AC5 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to rule tab o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to rule tab of an onboarding procedure template
      """
    When the UI user does
      """
      I click the Edit Rules button
      """
    Then the UI shows
      """
      THEN I should see a button that allows me to create a new Presence Check Rule
      """

  @ui @AC_SIMPL-10511_AC6 @D8
  Scenario: SIMPL-10511 AC6 GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab in edit mode
      """
    When the UI user does
      """
      I click on the button to create a PRESENCE CHECK rule
      """
    Then the UI shows
      """
      THEN I should see a section that allows me to input the rule name, rule description, document template, enabled flag, required flag and the autoapprove flag
      """

  @ui @AC_SIMPL-10511_AC7 @D8
  Scenario: SIMPL-10511 AC7 GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab of an onboarding procedure template AND at least one rule has been defined
      """
    When the UI user does
      """
      I click the "Edit Rules" button
      """
    Then the UI shows
      """
      THEN the form to update the rule is shown and I can modify all the fields except from the rule type
      """

  @ui @AC_SIMPL-10511_AC8 @D8
  Scenario: SIMPL-10511 AC8 GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab of an onboarding procedure template AND I clicked the Edit rules button
      """
    When the UI user does
      """
      I click the "Save Changes" button
      """
    Then the UI shows
      """
      THEN the existing rules are updated and the new ones are created.
      """
