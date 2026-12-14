@ui @SIMPL-31019
Feature: SIMPL-31019 [UI] Governance authority deletes an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-31019_AC1
  Scenario: SIMPL-31019 AC1 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED'
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED' or 'REJECTED' status
      """
    When the UI user does
      """
      When I open the onboarding request details page (identity-provider/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see a "Delete" button that is enabled
      """

  @AC_SIMPL-31019_AC2
  Scenario: SIMPL-31019 AC2 GIVEN that I am logged in with the NOTARY role And the onboarding request is in a status o
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the onboarding request is in a status other than 'APPROVED' or 'REJECTED' (currently 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING')
      """
    When the UI user does
      """
      When I open the onboarding request details page (identity-provider/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see a "Delete" button that is disabled
      """

  @AC_SIMPL-31019_AC3
  Scenario: SIMPL-31019 AC3 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'REJECTED'
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'REJECTED' status
      """
    When the UI user does
      """
      When I click the "Delete" button
      """
    Then the UI shows
      """
      Then a confirmation modal appears with the message "You are about to delete a rejected onboarding request for the organisation organizationName. Do you wish to proceed?" And I am redirected away from the onboarding request details page
      """

  @AC_SIMPL-31019_AC4
  Scenario: SIMPL-31019 AC4 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED'
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED' status
      """
    When the UI user does
      """
      When I click the "Delete" button
      """
    Then the UI shows
      """
      Then a confirmation modal appears with the message "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation organizationName will keep operating in the data space. Do you wish to proceed?"
      """

  @AC_SIMPL-31019_AC5
  Scenario: SIMPL-31019 AC5 GIVEN that the confirmation modal is displayed When I confirm the deletion Then the onboar
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the confirmation modal is displayed
      """
    When the UI user does
      """
      When I confirm the deletion
      """
    Then the UI shows
      """
      Then the onboarding request and its associated documents are deleted (by invoking the DELETE /onboardingRequests/onboardingRequestId API) And I am redirected to the onboarding request list
      """

  @AC_SIMPL-31019_AC6
  Scenario: SIMPL-31019 AC6 GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal Then the
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the confirmation modal is displayed
      """
    When the UI user does
      """
      When I cancel or dismiss the modal
      """
    Then the UI shows
      """
      Then the onboarding request is not deleted And I remain on the onboarding request details page
      """
