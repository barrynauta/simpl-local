@ui @SIMPL-4690
Feature: SIMPL-4690 [UI] Applicant dataspace participant write comments into an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4690_AC1
  Scenario: SIMPL-4690 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page, when accessing an onboarding request that is not yet approved or rejected, I should see a comment box or text area on the page that allows me to write a rich text comment.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4690_AC2
  Scenario: SIMPL-4690 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, want
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, wanting to write a comment, I should be able to type in the comment box or text area and enter my comment.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4690_AC3
  Scenario: SIMPL-4690 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment, I should be able to submit and save the comment and see it displayed below the comment box or text area.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4690_AC4
  Scenario: SIMPL-4690 AC4 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment, I should be able to see the comment saved and displayed in the onboarding request summary page, with a timestamp and my username.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4690_AC5
  Scenario: SIMPL-4690 AC5 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment, I should be able to view the comment history, including all previous comments made by me and dataspace governance authority NOTARY users.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
