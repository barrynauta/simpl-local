@ui
Feature: [IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request
  UI criteria of SIMPL-24262. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-24262_AC1 @D52
  Scenario: SIMPL-24262 AC1 See SIMPL-24262/AC1
    # Decision override (D52, D5): a rule a request has run cannot be deleted (409 resourceInUse, an 'in use' error is shown); only a rule no request has run is deleted.
    # See SIMPL-24262/AC1
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "used" on "Document A" with required true and auto approval false
    And the rule "used" has been run against an onboarding request of "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks the trash icon of "used-{RID}"
    And the user confirms the dialog
    And the user clicks "Save Changes" when it is shown
    Then the page shows text matching "in use|is used|used by|been (run|used)"
    And the template for "APPLICATION_PROVIDER" has a rule whose name starts with "used-{RID}"
