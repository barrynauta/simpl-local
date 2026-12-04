@ui
Feature: Deprecate the legacy onboarding request creation page
  UI criteria of SIMPL-23304. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-23304_AC1 @D66 @D67
  Scenario: SIMPL-23304 AC1 GIVEN that I am an applicant user wanting to create a new onboarding request or resume my exist
    # GIVEN that I am an applicant user wanting to create a new onboarding request or
    # resume my existing ones When I open the public onboarding page Then I see an "Access
    # the onboarding portal" button regardless eIDAS is enabled or not
    Given a visitor without a session opens the start page
    Then the page shows the control "Access the onboarding portal"
    Given a visitor without a session opens the start page of the eIDAS-off UI
    Then the page shows the control "Access the onboarding portal"

  @ui @AC_SIMPL-23304_AC2 @D66 @D67
  Scenario: SIMPL-23304 AC2 GIVEN that I am not logged in When I navigate to the legacy /onboarding/application/request (se
    # GIVEN that I am not logged in When I navigate to the legacy
    # /onboarding/application/request (see attached screenshot) Then I am redirected to
    # the Keycloak login page
    Given a visitor without a session opens the start page
    When the user opens the path "/onboarding/application/request"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-23304_AC3 @D66 @D67
  Scenario: SIMPL-23304 AC3 GIVEN that I am logged in as applicant And I have already created an onboarding request in the
    # Decision override (Data (D67)): the landing depends on the request count; use a user with a stated count.
    # GIVEN that I am logged in as applicant And I have already created an onboarding
    # request in the past When I navigate to the legacy /onboarding/application/request
    # Then I am redirected to the details of my onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has created an onboarding request "R" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the path "/onboarding/application/request"
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-23304_AC4 @D66 @D67
  Scenario: SIMPL-23304 AC4 GIVEN that I am logged in as an applicant And I have not created an onboarding request in the p
    # GIVEN that I am logged in as an applicant And I have not created an onboarding
    # request in the past When I navigate to the legacy /onboarding/application/request
    # Then I am redirected to the new onboarding request creation page (SIMPL-21608)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    When the user opens the path "/onboarding/application/request"
    Then the page shows the request creation form
