@ui @SIMPL-4655
Feature: SIMPL-4655 [UI] Dataspace Governace Authority write comments into an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4655_AC1
  Scenario: SIMPL-4655 AC1 Given that I am a dataspace governance authority user with NOTARY role, viewing a specific
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, viewing a specific onboarding request information page, where the onboarding request is not yet approved or rejected, I should see a comment box or text area on the page that allows me to write a rich text comment.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4655_AC2
  Scenario: SIMPL-4655 AC2 Given that I am a dataspace governance authority user with NOTARY role, wanting to write a
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, wanting to write a comment, I should be able to type in the comment box or text area and enter my comment.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4655_AC3
  Scenario: SIMPL-4655 AC3 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment, I should be able to save or submit the comment and see it displayed below the comment box or text area.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4655_AC4
  Scenario: SIMPL-4655 AC4 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment, I should be able to see the comment should be saved and displayed in the onboarding request information page, with a timestamp and my username.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4655_AC5
  Scenario: SIMPL-4655 AC5 Given that I am a dataspace governance authority user with NOTARY role, having written a c
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with NOTARY role, having written a comment, I should be able to view the comment history, including all previous comments made by me, other dataspace governance authority NOTARY users and the applicant dataspace participant.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
