@ui
Feature: SIMPL-4655 UI Dataspace Governace Authority write comments into an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4655_AC1 @D16 @D25
  Scenario: SIMPL-4655 AC1 Given that I am a dataspace governance authority user with NOTARY role, viewing a specific
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, viewing a specific onboarding request information page, where the onboarding request is not yet approved or rejected
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a comment box or text area on the page that allows me to write a rich text comment.
      """

  @ui @AC_SIMPL-4655_AC2 @D16 @D25
  Scenario: SIMPL-4655 AC2 Given that I am a dataspace governance authority user with NOTARY role, wanting to write a
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, wanting to write a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to type in the comment box or text area and enter my comment.
      """

  @ui @AC_SIMPL-4655_AC3 @D16 @D25
  Scenario: SIMPL-4655 AC3 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to save or submit the comment and see it displayed below the comment box or text area.
      """

  @ui @AC_SIMPL-4655_AC4 @D16 @D25
  Scenario: SIMPL-4655 AC4 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to see the comment should be saved and displayed in the onboarding request information page, with a timestamp and my username.
      """

  @ui @AC_SIMPL-4655_AC5 @D16 @D25
  Scenario: SIMPL-4655 AC5 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to view the comment history, including all previous comments made by me, other dataspace governance authority NOTARY users and the applicant dataspace participant.
      """
