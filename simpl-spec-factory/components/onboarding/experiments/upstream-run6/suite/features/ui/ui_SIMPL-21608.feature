@ui @SIMPL-21608
Feature: SIMPL-21608 [UI] Applicant creates or resumes onboarding process after eIDAS login

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-21608_AC3 @D14 @D74
  Scenario: SIMPL-21608 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I complete the eIDAS Login
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page And the page contains a form that requires the input of first name, last name, email, organisation name and participant type Decision reading: The form asks only the organisation, the participant type and the contact e-mail (D14, D74); first and last name are not asked.
      """

  @AC_SIMPL-21608_AC4
  Scenario: SIMPL-21608 AC4 GIVEN that I am an applicant user wanting to resume an onboarding request created in the p
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am an applicant user wanting to resume an onboarding request created in the past using my eID account
      """
    When the UI user does
      """
      When I complete the eIDAS Login
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request details page
      """

  @AC_SIMPL-21608_AC7
  Scenario: SIMPL-21608 AC7 GIVEN that the onboarding creation form is completed with all the information When I click
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the onboarding creation form is completed with all the information
      """
    When the UI user does
      """
      When I click on the submit button
      """
    Then the UI shows
      """
      Then the POST tier1/v2/onboardingRequests is invoked (SIMPL-21602) And the user is redirected to the newly created onboarding request (1) By default, this feature is disabled on the component, and should be enabled at deployment time by the IT Administrators installing the component into the agent (see last AC). NOTE FOR TESTERS: the integration with the onboarding frontend will be completed in sprint 29 and in the meantime must be considered a preview. Activating it may invalidate some operations on the onboarding administration pages. We recommend to disable it after testing this feature.
      """
