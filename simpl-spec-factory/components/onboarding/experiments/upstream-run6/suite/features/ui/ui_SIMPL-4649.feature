@ui @SIMPL-4649
Feature: SIMPL-4649 [UI] Dataspace Governace Authority request more documents for an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4649_AC1
  Scenario: SIMPL-4649 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing the in
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing the information page of a specific onboarding request that is not yet approved or rejected, when I request additional documents, I should see a form to specify the additional documents required.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4649_AC2
  Scenario: SIMPL-4649 AC2 Given that I am specifying the additional documents required, for each document, I should
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am specifying the additional documents required, for each document, I should be able to enter the expected mime type of the document (following RFC6838) and a description to explain the purpose of the requested document.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4649_AC3
  Scenario: SIMPL-4649 AC3 Given that I have specified the additional documents required, when I try to submit the fo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have specified the additional documents required, when I try to submit the form, the system does not permit to finish the action if any of the fields are not filled.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4649_AC4
  Scenario: SIMPL-4649 AC4 Given that I have successfully submitted the request for additional documents, when I view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have successfully submitted the request for additional documents, when I view the onboarding request information page, I should see an update to the onboarding request status indicating that additional documents are requested.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
