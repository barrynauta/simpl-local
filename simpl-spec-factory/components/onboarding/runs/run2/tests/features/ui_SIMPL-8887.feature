@ui
Feature: Add the "name" attribute to document templates
  UI criteria of SIMPL-8887. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-8887_AC1 @D21
  Scenario: SIMPL-8887 AC1 Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization
    # Given that I am logged in as Dataspace governance authority user with the Tier 2
    # authorization manager (T2IAA M) when navigating to the Documents tab of an
    # onboarding procedure template I want to create one or more document templates and
    # see a mandatory input field where I can insert a name for each template
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the last "Document Name" field is required

  @ui @AC_SIMPL-8887_AC2 @D21
  Scenario: SIMPL-8887 AC2 Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization
    # Given that I am logged in as Dataspace governance authority user with the Tier 2
    # authorization manager (T2IAA M) when navigating to the Documents tab of an
    # onboarding procedure template I want to update a document template and modify the
    # mandatory input field where I can modify the name for each template
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user fills the first "Document Name" field with "Renamed {RID}"
    And the user clicks "Save Changes"
    Then the template for "APPLICATION_PROVIDER" exists with the document template "Renamed {RID}"

  @ui @AC_SIMPL-8887_AC3 @D21
  Scenario: SIMPL-8887 AC3 Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization
    # Given that I am logged in as Dataspace governance authority user with the Tier 2
    # authorization manager (T2IAA M) when navigating to the Documents tab of an
    # onboarding procedure template I want to see the list of document templates and for
    # each document template I should see the name attribute
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    Then the page shows "Document A"
