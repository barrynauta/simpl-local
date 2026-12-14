@ui @SIMPL-7923
Feature: SIMPL-7923 [UI] Governance Authority manages content check validation rules on onboarding procedure template

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-7923_AC1
  Scenario: SIMPL-7923 AC1 Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND no rules have been created
      """
    When the UI user does
      """
      WHEN the Rules tab is opened
      """
    Then the UI shows
      """
      THEN a message is displayed saying that "No rules have been created".
      """

  @AC_SIMPL-7923_AC2
  Scenario: SIMPL-7923 AC2 Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND rules have been created
      """
    When the UI user does
      """
      WHEN the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see the list of the already created rules
      """

  @AC_SIMPL-7923_AC3
  Scenario: SIMPL-7923 AC3 Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND no document templates have been defined
      """
    When the UI user does
      """
      WHEN the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see a message saying that no rules can be created if there are no documents
      """

  @AC_SIMPL-7923_AC4
  Scenario: SIMPL-7923 AC4 Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to the read only screen of an onboarding procedure template AND a document template has been defined
      """
    When the UI user does
      """
      WHEN the Rules tab is opened
      """
    Then the UI shows
      """
      THEN I should see an "Edit Rules" button that allows me to enter the rule editor mode.
      """

  @AC_SIMPL-7923_AC5
  Scenario: SIMPL-7923 AC5 Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to rule tab o
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM) AND I navigate to rule tab of an onboarding procedure template
      """
    When the UI user does
      """
      WHEN I click the Edit Rules button
      """
    Then the UI shows
      """
      THEN I should see a button that allows me to create a new Content Check Rule
      """

  @AC_SIMPL-7923_AC6
  Scenario: SIMPL-7923 AC6 Given I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM), navigating to the Rules tab in edit mode
      """
    When the UI user does
      """
      WHEN I click on the button to create a CONTENT CHECK rule
      """
    Then the UI shows
      """
      THEN I should see a section that allows me to input the rule name, rule description, document template, enabled flag, required flag, autoapprove flag and the HTTP endpoint of the external validation service
      """

  @AC_SIMPL-7923_AC7
  Scenario: SIMPL-7923 AC7 Given I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab of an onboarding procedure template AND at least one rule has been defined
      """
    When the UI user does
      """
      WHEN I click the "Edit Rules" button
      """
    Then the UI shows
      """
      THEN the form to update the rule is shown and I can modify all the fields except from the rule type
      """

  @AC_SIMPL-7923_AC8
  Scenario: SIMPL-7923 AC8 Given I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 Authorisation Manager (T2IAAM) navigating to the Rules tab of an onboarding procedure template AND I clicked the Edit rules button
      """
    When the UI user does
      """
      WHEN I click the "Save Changes" button
      """
    Then the UI shows
      """
      THEN the existing rules are updated and the new ones are created.
      """
