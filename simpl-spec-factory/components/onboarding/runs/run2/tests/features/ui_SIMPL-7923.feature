@ui
Feature: Governance Authority manages content check validation rules on onboarding procedure template
  UI criteria of SIMPL-7923. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-7923_AC1 @D22
  Scenario: SIMPL-7923 AC1 See SIMPL-7923/AC1
    # See SIMPL-7923/AC1
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows "No rules have been created"

  @ui @AC_SIMPL-7923_AC2 @D22
  Scenario: SIMPL-7923 AC2 See SIMPL-7923/AC2
    # See SIMPL-7923/AC2
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active content check rule "listed" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows "listed-{RID}"

  @ui @AC_SIMPL-7923_AC3 @D22
  Scenario: SIMPL-7923 AC3 See SIMPL-7923/AC3
    # See SIMPL-7923/AC3
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name | mandatory |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows text matching "(no|cannot|can't|can not).{0,40}rules?.{0,80}documents?|documents?.{0,80}(before|first).{0,40}rules?"
    And the page does not show the control "Edit Rules"

  @ui @AC_SIMPL-7923_AC4 @D22
  Scenario: SIMPL-7923 AC4 See SIMPL-7923/AC4
    # See SIMPL-7923/AC4
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows the control "Edit Rules"

  @ui @AC_SIMPL-7923_AC5 @D22
  Scenario: SIMPL-7923 AC5 See SIMPL-7923/AC5
    # See SIMPL-7923/AC5
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the page shows the control "Content check"

  @ui @AC_SIMPL-7923_AC6 @D22
  Scenario: SIMPL-7923 AC6 See SIMPL-7923/AC6
    # See SIMPL-7923/AC6
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "Content check"
    Then the page shows the fields "Rule Name, Rule Description, Document, Enabled, Required, Autoapprove, endpoint"

  @ui @AC_SIMPL-7923_AC7 @D22
  Scenario: SIMPL-7923 AC7 See SIMPL-7923/AC7
    # See SIMPL-7923/AC7
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active content check rule "listed" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    Then the field "Rule Name" is editable
    And the field "Rule Description" is editable
    And the field "Document" is editable
    And the page does not show the field "Rule type"

  @ui @AC_SIMPL-7923_AC8 @D22
  Scenario: SIMPL-7923 AC8 See SIMPL-7923/AC8
    # See SIMPL-7923/AC8
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active content check rule "listed" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the first "Rule Description" field with "Updated {RID}"
    And the user clicks "Add Rules"
    And the user clicks "Content check"
    And the user fills the last "Rule Name" field with "new-{RID}"
    And the user fills the last "Rule Description" field with "New rule {RID}"
    And the user selects "Document A" in the last "Document" field
    And the user fills the last "Valid From" field with "2026-01-01T00:00"
    And the user fills the last "endpoint" field with "{VALIDATION:new}"
    And the user clicks "Save Changes"
    Then the template for "APPLICATION_PROVIDER" has a rule whose name starts with "new-{RID}"
    And the template for "APPLICATION_PROVIDER" has a rule with the description "Updated {RID}"
