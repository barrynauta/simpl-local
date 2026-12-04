@ui
Feature: Governance Authority manages presence check validation rules on onboarding procedure template
  UI criteria of SIMPL-10511. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-10511_AC1 @D8
  Scenario: SIMPL-10511 AC1 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the read only
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the
    # read only screen of an onboarding procedure template AND no rules have been created
    # WHEN the Rules tab is opened, THEN a message is displayed saying that "No rules have
    # been created"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows "No rules have been created"

  @ui @AC_SIMPL-10511_AC2 @D8
  Scenario: SIMPL-10511 AC2 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the read only
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the
    # read only screen of an onboarding procedure template AND rules have been created
    # WHEN the Rules tab is opened, THEN I should see the list of the already created
    # rules
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "listed" on "Document A" with required true and auto approval false
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows "listed-{RID}"

  @ui @AC_SIMPL-10511_AC3 @D8
  Scenario: SIMPL-10511 AC3 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the read only
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the
    # read only screen of an onboarding procedure template AND no document templates have
    # been defined, WHEN the Rules tab is opened, THEN I should see a message saying that
    # no rules can be created if there are no documents
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name | mandatory |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows text matching "(no|cannot|can't|can not).{0,40}rules?.{0,80}documents?|documents?.{0,80}(before|first).{0,40}rules?"
    And the page does not show the control "Edit Rules"

  @ui @AC_SIMPL-10511_AC4 @D8
  Scenario: SIMPL-10511 AC4 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the read only
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to the
    # read only screen of an onboarding procedure template AND a document template has
    # been defined, WHEN the Rules tab is opened, THEN I should see an "Edit Rules" button
    # that allows me to enter the rule editor mode.
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows the control "Edit Rules"

  @ui @AC_SIMPL-10511_AC5 @D8
  Scenario: SIMPL-10511 AC5 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to rule tab of an
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M) AND I navigate to
    # rule tab of an onboarding procedure template WHEN I click the Edit Rules button THEN
    # I should see a button that allows me to create a new Presence Check Rule
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the page shows the control "Presence check"

  @ui @AC_SIMPL-10511_AC6 @D8
  Scenario: SIMPL-10511 AC6 GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M), navigating to the Rules tab in
    # GIVEN I am logged in as Tier 2 authorization Manager (T2IAA M), navigating to the
    # Rules tab in edit mode, WHEN I click on the button to create a PRESENCE CHECK rule,
    # THEN I should see a section that allows me to input the rule name, rule description,
    # document template, enabled flag, required flag and the autoapprove flag
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "Presence check"
    Then the page shows the fields "Rule Name, Rule Description, Document, Enabled, Required, Autoapprove"

  @ui @AC_SIMPL-10511_AC7 @D8
  Scenario: SIMPL-10511 AC7 GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAA M) navigating to the Rules tab of a
    # GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAA M) navigating to the
    # Rules tab of an onboarding procedure template AND at least one rule has been defined
    # WHEN I click the "Edit Rules" button THEN the form to update the rule is shown and I
    # can modify all the fields except from the rule type
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "listed" on "Document A" with required true and auto approval false
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    Then the field "Rule Name" is editable
    And the field "Rule Description" is editable
    And the field "Document" is editable
    And the page does not show the field "Rule type"

  @ui @AC_SIMPL-10511_AC8 @D8
  Scenario: SIMPL-10511 AC8 GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAA M) navigating to the Rules tab of a
    # GIVEN I am logged in as Tier 2 Authorisation Manager (T2IAA M) navigating to the
    # Rules tab of an onboarding procedure template AND I clicked the Edit rules button
    # WHEN I click the "Save Changes" button THEN the existing rules are updated and the
    # new ones are created.
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "listed" on "Document A" with required true and auto approval false
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the first "Rule Description" field with "Updated {RID}"
    And the user clicks "Add Rules"
    And the user clicks "Presence check"
    And the user fills the last "Rule Name" field with "new-{RID}"
    And the user fills the last "Rule Description" field with "New rule {RID}"
    And the user selects "Document A" in the last "Document" field
    And the user fills the last "Valid From" field with "2026-01-01T00:00"
    And the user clicks "Save Changes"
    Then the template for "APPLICATION_PROVIDER" has a rule whose name starts with "new-{RID}"
    And the template for "APPLICATION_PROVIDER" has a rule with the description "Updated {RID}"
