@ui
Feature: SIMPL-23302 UI Remove applicant user information input fields in the onboarding creation form
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-23302_AC1 @D14
  Scenario: SIMPL-23302 AC1 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I have never created an onboarding request before
      """
    When the UI user does
      """
      I click on the "Access Onboarding Portal" button And I am redirected to the Keycloak Login page And either I register with Keycloak registration form or via an external identity provider (such as eIDAS) When the registration is completed
      """
    Then the UI shows
      """
      Then I see the onboarding request creation form And I see the form to fill only participant type and organization name And the first name, the last name and the email are not prompted
      """

  @ui @AC_SIMPL-23302_AC2 @D14
  Scenario: SIMPL-23302 AC2 GIVEN that I inserted participant type and organization name When I submit the creation re
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I inserted participant type and organization name
      """
    When the UI user does
      """
      I submit the creation request
      """
    Then the UI shows
      """
      Then the applicant information is automatically linked to my onboarding request
      """
