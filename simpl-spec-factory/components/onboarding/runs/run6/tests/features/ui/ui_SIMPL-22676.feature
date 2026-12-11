@ui @SIMPL-22676
Feature: SIMPL-22676 [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-22676_AC1
  Scenario: SIMPL-22676 AC1 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I have not created onboarding requests in the past
      """
    When the UI user does
      """
      When I click on the Access Onboarding Portal in the Onboarding home page (onboarding/application/info) And I login using my account
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request list page (/onboarding/application/onboarding-requests) And I see a message stating "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info." And I see a button to create my first onboarding request
      """

  @AC_SIMPL-22676_AC2
  Scenario: SIMPL-22676 AC2 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I have created onboarding requests in the past
      """
    When the UI user does
      """
      When I click on the Access Onboarding Portal in the Onboarding home page (onboarding/application/info) And I login using my account
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request list page (/onboarding/application/onboarding-requests) And I see a button to create a new onboarding request And I see the paginated list of my onboarding requests And for each onboarding request, I see the columns Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions And I can filter the list by Request Status and Organisation name And I can sort by Organisation Name, Request Date and Last change date
      """

  @AC_SIMPL-22676_AC3
  Scenario: SIMPL-22676 AC3 GIVEN that I am logged in as an Applicant And I navigate to the list of my onboarding requ
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as an Applicant And I navigate to the list of my onboarding requests
      """
    When the UI user does
      """
      When I click on the eye icon in the Actions column
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request details page (/onboarding/application/onboarding-requests/onboardingRequestId)
      """

  @AC_SIMPL-22676_AC4
  Scenario: SIMPL-22676 AC4 GIVEN that I am logged in as an Applicant When I open the legacy page (/onboarding/applica
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as an Applicant
      """
    When the UI user does
      """
      When I open the legacy page (/onboarding/application/additional-request)
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request list page (/onboarding/application/onboarding-requests)
      """

  @AC_SIMPL-22676_AC5
  Scenario: SIMPL-22676 AC5 GIVEN that I am logged in as applicant When I navigate to the onboarding request details p
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as applicant
      """
    When the UI user does
      """
      When I navigate to the onboarding request details page (/onboarding/application/onboarding-requests/onboardingRequestId) And the onboarding request does not belong to me or does not exist
      """
    Then the UI shows
      """
      Then I see a page stating that the user does not have the permissions to see the page
      """

  @AC_SIMPL-22676_AC6
  Scenario: SIMPL-22676 AC6 GIVEN that I am logged in as applicant When I create a new onboarding request Then I am re
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as applicant
      """
    When the UI user does
      """
      When I create a new onboarding request
      """
    Then the UI shows
      """
      Then I am redirected to the newly created onboarding request detailed page
      """
