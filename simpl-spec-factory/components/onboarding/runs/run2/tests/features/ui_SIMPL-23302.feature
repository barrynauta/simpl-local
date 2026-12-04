@ui
Feature: Remove applicant user information input fields in the onboarding creation form
  UI criteria of SIMPL-23302. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-23302_AC1 @D14
  Scenario: SIMPL-23302 AC1 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I have never created an onboarding request before When I click on
    # the "Access Onboarding Portal" button And I am redirected to the Keycloak Login page
    # And either I register with Keycloak registration form or via an external identity
    # provider (such as eIDAS) When the registration is completed Then I see the
    # onboarding request creation form And I see the form to fill only participant type
    # and organization name And the first name, the last name and the email are not
    # prompted
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "newuser2"
    Then the page shows the request creation form
    And the page shows the fields "Organisation name, Participant type"
    And the page does not show the field "First name"
    And the page does not show the field "Last name"
    And the page does not show the field "Email"

  @ui @AC_SIMPL-23302_AC2 @D14
  Scenario: SIMPL-23302 AC2 GIVEN that I inserted participant type and organization name When I submit the creation request
    # GIVEN that I inserted participant type and organization name When I submit the
    # creation request Then the applicant information is automatically linked to my
    # onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser1" has no onboarding request
    And "newuser1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the page shows the detail of the newest onboarding request of "newuser1"
    And the onboarding request "created-in-ui" names "newuser1" as its applicant
