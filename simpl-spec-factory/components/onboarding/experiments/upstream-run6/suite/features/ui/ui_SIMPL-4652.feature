@ui @SIMPL-4652
Feature: SIMPL-4652 [UI] Dataspace Governace Authority view all the documents attached to an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4652_AC1
  Scenario: SIMPL-4652 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a spec
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page, I should see a section on the page that displays all the documents attached to the onboarding request.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4652_AC2
  Scenario: SIMPL-4652 AC2 Given that I am a dataspace governance authority user with the NOTARY role, wanting to dow
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, wanting to download a document, I should be able to click on a download link or button and download the document to my local machine.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4652_AC3
  Scenario: SIMPL-4652 AC3 Given that I am a dataspace governance authority user with the NOTARY role, wanting to dow
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, wanting to download a document, the system should provide the document in its original format and with its original contents.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4652_AC4
  Scenario: SIMPL-4652 AC4 Given that I am a dataspace governance authority user with the NOTARY role and I have fini
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role and I have finished reviewing a document, I should be able to update the onboarding request status accordingly, write a new comment or ask for more documents.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
