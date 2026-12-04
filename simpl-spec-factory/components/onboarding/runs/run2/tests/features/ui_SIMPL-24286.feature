@ui
Feature: [IMPROVEMENT] Create onboarding request by referencing the onboarding template id
  UI criteria of SIMPL-24286. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-24286_AC1 @D14 @manual
  Scenario: SIMPL-24286 AC1 GIVEN that I am logged in as Applicant And no onboarding procedure templates have been defined
    # Decision override (Data (D21)): use the APPLICATION_PROVIDER type for a type without a template.
    # GIVEN that I am logged in as Applicant And no onboarding procedure templates have
    # been defined for any of the participant types When I open the page to create an
    # onboarding request Then I see a message stating "The onboarding application has not
    # been configured yet. Please try again later" And the form to create the onboarding
    # request is not shown
    Given the criterion is checked by hand

  @ui @AC_SIMPL-24286_AC2 @D14
  Scenario: SIMPL-24286 AC2 GIVEN that I am logged in as Applicant And an onboarding procedure template has been defined fo
    # GIVEN that I am logged in as Applicant And an onboarding procedure template has been
    # defined for a participant type When I open the page to create an onboarding request
    # Then I see the onboarding request creation form And the list of participant types is
    # derived from the list of onboarding templates (GET /onboardingTemplates) And only
    # the participant type with an active onboarding template is listed in the dedicated
    # form item
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    Then the page shows the request creation form
    And the select "Participant type" offers exactly the participant types that have an onboarding procedure template
