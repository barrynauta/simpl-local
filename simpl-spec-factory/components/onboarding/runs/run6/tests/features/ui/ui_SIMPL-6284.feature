@ui @SIMPL-6284
Feature: SIMPL-6284 [UI] Applicant submits onboarding request for review

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-6284_AC1
  Scenario: SIMPL-6284 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT, navigating to the onboarding request summary page of a request, if the status of the request is IN PROGRESS there should be a button "Submit".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6284_AC2
  Scenario: SIMPL-6284 AC2 Given the presence of the "Submit" button, when I click on the button, the system should p
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given the presence of the "Submit" button, when I click on the button, the system should prompt me to confirm the action before proceeding.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
