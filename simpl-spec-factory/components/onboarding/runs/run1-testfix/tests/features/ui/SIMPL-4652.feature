@ui
Feature: SIMPL-4652 UI Dataspace Governace Authority view all the documents attached to an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4652_AC1 @D11
  Scenario: SIMPL-4652 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a spec
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a section on the page that displays all the documents attached to the onboarding request.
      """

  @ui @AC_SIMPL-4652_AC2 @D11
  Scenario: SIMPL-4652 AC2 Given that I am a dataspace governance authority user with the NOTARY role, wanting to dow
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, wanting to download a document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to click on a download link or button and download the document to my local machine.
      """

  @ui @AC_SIMPL-4652_AC3 @D11
  Scenario: SIMPL-4652 AC3 Given that I am a dataspace governance authority user with the NOTARY role, wanting to dow
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, wanting to download a document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should provide the document in its original format and with its original contents.
      """

  @ui @AC_SIMPL-4652_AC4 @D11
  Scenario: SIMPL-4652 AC4 Given that I am a dataspace governance authority user with the NOTARY role and I have fini
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role and I have finished reviewing a document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to update the onboarding request status accordingly, write a new comment or ask for more documents.
      """
