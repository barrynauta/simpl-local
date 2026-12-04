@ui
Feature: SIMPL-31018 UI Applicant deletes an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-31018_AC1 @D13
  Scenario: SIMPL-31018 AC1 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' status (currently, these are the only statuses other than 'APPROVED' and 'REJECTED')
      """
    When the UI user does
      """
      I open the onboarding request details page (application/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see a "Delete" button that is enabled
      """

  @ui @AC_SIMPL-31018_AC2 @D13
  Scenario: SIMPL-31018 AC2 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And the onboarding request is in 'APPROVED' or 'REJECTED' status
      """
    When the UI user does
      """
      I open the onboarding request details page (application/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see a "Delete" button that is disabled
      """

  @ui @AC_SIMPL-31018_AC3 @D13
  Scenario: SIMPL-31018 AC3 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' status
      """
    When the UI user does
      """
      I click the "Delete" button
      """
    Then the UI shows
      """
      Then a confirmation modal appears with the message "You are about to delete this onboarding request for the organisation organizationName. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"
      """

  @ui @AC_SIMPL-31018_AC4 @D13
  Scenario: SIMPL-31018 AC4 GIVEN that the confirmation modal is displayed When I confirm the deletion Then the onboar
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the confirmation modal is displayed
      """
    When the UI user does
      """
      I confirm the deletion
      """
    Then the UI shows
      """
      Then the onboarding request and its associated documents are deleted (by invoking the DELETE v1/onboardingRequests/onboardingRequestId API) AND I am redirected to the onboarding request list
      """

  @ui @AC_SIMPL-31018_AC5 @D13
  Scenario: SIMPL-31018 AC5 GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal Then the
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the confirmation modal is displayed
      """
    When the UI user does
      """
      I cancel or dismiss the modal
      """
    Then the UI shows
      """
      Then the onboarding request is not deleted And I remain on the onboarding request details page
      """
