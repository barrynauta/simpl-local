Feature: REG-005 Template page: the Document Name field is marked mandatory

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 2 suite (verbatim), see ../REGRESSIONS.md.

  # from run 2 ui_SIMPL-8887.feature
  @regression @REG-005 @ui @AC_SIMPL-8887_AC1 @D21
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
