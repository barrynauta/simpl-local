@ui
Feature: [IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule
  UI criteria of SIMPL-18911. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-18911_AC1 @D21
  Scenario: SIMPL-18911 AC1 GIVEN that I am authenticated with the T2IAA M (Tier 2 authorization manager) role And a docume
    # GIVEN that I am authenticated with the T2IAA M (Tier 2 authorization manager) role
    # And a document template of an onboarding procedure template is linked to a
    # validation rule When I try to delete a document template from the onboarding
    # procedure Then I see a message stating that the document cannot be deleted because
    # it is linked to one or more validation rules
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "linked" on "Document A" with required true and auto approval false
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks the trash icon of "Document A"
    And the user clicks "Save Changes" when it is shown
    Then the page shows text matching "rules?.{0,60}(cannot|can't|can not) be (deleted|removed)|(cannot|can't|can not) be (deleted|removed).{0,80}rules?"
    And the template for "APPLICATION_PROVIDER" exists with the document template "Document A"
