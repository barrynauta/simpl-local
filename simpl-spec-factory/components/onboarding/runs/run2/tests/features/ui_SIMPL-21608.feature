@ui
Feature: Applicant creates or resumes onboarding process after eIDAS login
  UI criteria of SIMPL-21608. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-21608_AC3 @D67
  Scenario: SIMPL-21608 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # Decision override (D14): the creation form has organisation name, contact e-mail and participant type only; first name, last name and e-mail come from the token.
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation When I complete the eIDAS Login Then I am redirected to the new
    # onboarding request creation page And the page contains a form that requires the
    # input of first name, last name, email, organisation name and participant type
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "eidas1" has no onboarding request
    And "eidas1" is logged in to the onboarding UI
    Then the page shows the request creation form
    And the page shows the fields "Organisation name, contact email, Participant type"
    And the page does not show the field "First name"
    And the page does not show the field "Last name"

  @ui @AC_SIMPL-21608_AC4 @D67
  Scenario: SIMPL-21608 AC4 GIVEN that I am an applicant user wanting to resume an onboarding request created in the past u
    # Decision override (Data (D67)): use newuser1 (no request) for the creation-form landing.
    # GIVEN that I am an applicant user wanting to resume an onboarding request created in
    # the past using my eID account When I complete the eIDAS Login Then I am redirected
    # to the onboarding request details page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "eidas1" has no onboarding request
    And "eidas1" has created an onboarding request "R" for "CONSUMER"
    And "eidas1" is logged in to the onboarding UI
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-21608_AC7 @D67
  Scenario: SIMPL-21608 AC7 GIVEN that the onboarding creation form is completed with all the information When I click on t
    # GIVEN that the onboarding creation form is completed with all the information When I
    # click on the submit button Then the POST tier1/v2/onboardingRequests is invoked
    # (SIMPL-21602) And the user is redirected to the newly created onboarding request (1)
    # By default, this feature is disabled on the component, and should be enabled at
    # deployment time by the IT Administrators installing the component into the agent
    # (see last AC). NOTE FOR TESTERS: the integration with the onboarding frontend will
    # be completed in sprint 29 and in the meantime must be considered a preview.
    # Activating it may invalidate some operations on the onboarding administration pages.
    # We recommend to disable it after testing this feature.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "eidas1" has no onboarding request
    And "eidas1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the browser sent "POST" to a path ending in "/tier1/v2/onboardingRequests"
    And the page shows the detail of the newest onboarding request of "eidas1"
