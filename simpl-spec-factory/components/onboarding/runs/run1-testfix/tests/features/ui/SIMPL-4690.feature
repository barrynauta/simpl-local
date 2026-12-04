@ui
Feature: SIMPL-4690 UI Applicant dataspace participant write comments into an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4690_AC1 @D16 @D25
  Scenario: SIMPL-4690 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page
      """
    When the UI user does
      """
      accessing an onboarding request that is not yet approved or rejected
      """
    Then the UI shows
      """
      I should see a comment box or text area on the page that allows me to write a rich text comment.
      """

  @ui @AC_SIMPL-4690_AC2 @D16 @D25
  Scenario: SIMPL-4690 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, want
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, wanting to write a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to type in the comment box or text area and enter my comment.
      """

  @ui @AC_SIMPL-4690_AC3 @D16 @D25
  Scenario: SIMPL-4690 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to submit and save the comment and see it displayed below the comment box or text area.
      """

  @ui @AC_SIMPL-4690_AC4 @D16 @D25
  Scenario: SIMPL-4690 AC4 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to see the comment saved and displayed in the onboarding request summary page, with a timestamp and my username.
      """

  @ui @AC_SIMPL-4690_AC5 @D16 @D25
  Scenario: SIMPL-4690 AC5 Given that I am a user responsible for onboarding an applicant dataspace participant, havi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to view the comment history, including all previous comments made by me and dataspace governance authority NOTARY users.
      """
