@ui @SIMPL-4699
Feature: SIMPL-4699 [UI] Applicant dataspace participant see rejection cause in the reject onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4699_AC1
  Scenario: SIMPL-4699 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the rejected onboarding request summary page, I should see the onboarding request status as "Rejected".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4699_AC2
  Scenario: SIMPL-4699 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page, I should see a section displaying the rejection cause written by the dataspace governance authority user.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4699_AC3
  Scenario: SIMPL-4699 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page, the rejection cause section should also display the timestamp and username of the dataspace governance authority user who rejected the onboarding request.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
