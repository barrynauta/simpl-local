@ui
Feature: [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template
  UI criteria of SIMPL-18234. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-18234_AC1 @D21
  Scenario: SIMPL-18234 AC1 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When I open the
    # GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When
    # I open the Onboarding Procedure Template creation page Then I want to see a
    # non-mandatory textarea field where I can insert multiline application instructions
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    Then the field "Application instructions" is a multi-line text field
    And the field "Application instructions" is optional

  @ui @AC_SIMPL-18234_AC2 @D21
  Scenario: SIMPL-18234 AC2 GIVEN I am creating an Onboarding Procedure Template with application instructions When I click
    # GIVEN I am creating an Onboarding Procedure Template with application instructions
    # When I click the button to save changes Then the template is successfully saved with
    # the application instructions included
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user fills "Expiration timeframe" with "10"
    And the user selects "Day" in "unit"
    And the user fills "Application instructions" with "First line {RID}\nSecond line"
    And the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" has the application instructions "First line {RID}\nSecond line"

  @ui @AC_SIMPL-18234_AC3 @D21
  Scenario: SIMPL-18234 AC3 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When I open the
    # GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When
    # I open the Onboarding Procedure Template update page Then I want to see a
    # non-mandatory textarea field where I can update multiline application instructions
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Edit"
    Then the field "Application instructions" is a multi-line text field
    And the field "Application instructions" is optional

  @ui @AC_SIMPL-18234_AC4 @D21
  Scenario: SIMPL-18234 AC4 GIVEN I am updating an Onboarding Procedure Template with application instructions When I click
    # GIVEN I am updating an Onboarding Procedure Template with application instructions
    # When I click the button to save changes Then the template is successfully saved with
    # the application instructions included
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Edit"
    And the user fills "Application instructions" with "Updated line {RID}\nSecond line"
    And the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" has the application instructions "Updated line {RID}\nSecond line"

  @ui @AC_SIMPL-18234_AC5 @D21
  Scenario: SIMPL-18234 AC5 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When I open the
    # GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When
    # I open the Onboarding Procedure Template update page And navigate to the documents
    # or rules tab Then I want to see a warning that suggests "Make sure the application
    # instructions info accurately explains the required documents and rules defined in
    # this section."
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    Then the page shows "Make sure the application instructions info accurately explains the required documents and rules defined in this section."

  @ui @AC_SIMPL-18234_AC6 @D21
  Scenario: SIMPL-18234 AC6 GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When I open the
    # GIVEN that I am logged in with the Tier 2 authorization manager (T2IAA M) role When
    # I open the Onboarding Procedure Template detail page And the application instruction
    # field has been filled Then I want to see the application instructions for that
    # onboarding template
    Given the onboarding procedure template for "CONSUMER" has the application instructions "Read the statutes {RID}"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page shows "Read the statutes {RID}"
