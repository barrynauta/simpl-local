@ui @SIMPL-4697
Feature: SIMPL-4697 [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4697_AC1
  Scenario: SIMPL-4697 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a spec
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page not yet approved or rejected, willing to reject the onboarding request, I should see a "Reject" button on the page.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4697_AC2
  Scenario: SIMPL-4697 AC2 Given that I am a dataspace governance authority user with the NOTARY role, clicking the "
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, clicking the "Reject" button, I should see a text box or text area that allows me to write the rejection cause.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4697_AC3
  Scenario: SIMPL-4697 AC3 Given that I am a dataspace governance authority user with the NOTARY role, willing to wri
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, willing to write the rejection cause, I should be able to type in the text box or text area and enter the rejection cause.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4697_AC4
  Scenario: SIMPL-4697 AC4 Given that I am a dataspace governance authority user with the NOTARY role, having written
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, I should be able to save or submit the rejection cause and see the onboarding request status changed to "Rejected".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4697_AC5
  Scenario: SIMPL-4697 AC5 Given that I am a dataspace governance authority user with the NOTARY role, having written
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, the rejection cause should be saved and displayed in the onboarding request information page, with a timestamp and my username.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
