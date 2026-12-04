@ui
Feature: SIMPL-4697 UI Dataspace Governace Authority write a rejection cause in a rejected onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4697_AC1 @D35 @D7
  Scenario: SIMPL-4697 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a spec
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page not yet approved or rejected, willing to reject the onboarding request
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a "Reject" button on the page.
      """

  @ui @AC_SIMPL-4697_AC2 @D35 @D7
  Scenario: SIMPL-4697 AC2 Given that I am a dataspace governance authority user with the NOTARY role, clicking the "
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, clicking the "Reject" button
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a text box or text area that allows me to write the rejection cause.
      """

  @ui @AC_SIMPL-4697_AC3 @D35 @D7
  Scenario: SIMPL-4697 AC3 Given that I am a dataspace governance authority user with the NOTARY role, willing to wri
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, willing to write the rejection cause
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to type in the text box or text area and enter the rejection cause.
      """

  @ui @AC_SIMPL-4697_AC4 @D35 @D7
  Scenario: SIMPL-4697 AC4 Given that I am a dataspace governance authority user with the NOTARY role, having written
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to save or submit the rejection cause and see the onboarding request status changed to "Rejected".
      """

  @ui @AC_SIMPL-4697_AC5 @D35 @D7
  Scenario: SIMPL-4697 AC5 Given that I am a dataspace governance authority user with the NOTARY role, having written
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, the rejection cause
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should be saved and displayed in the onboarding request information page, with a timestamp (no name of the user who rejected, D35).
      """
