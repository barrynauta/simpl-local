@ui
Feature: SIMPL-4649 UI Dataspace Governace Authority request more documents for an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4649_AC1 @D11
  Scenario: SIMPL-4649 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing the in
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, viewing the information page of a specific onboarding request that is not yet approved or rejected
      """
    When the UI user does
      """
      I request additional documents
      """
    Then the UI shows
      """
      I should see a form to specify the additional documents required.
      """

  @ui @AC_SIMPL-4649_AC2 @D11
  Scenario: SIMPL-4649 AC2 Given that I am specifying the additional documents required, for each document, I should
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am specifying the additional documents required, for each document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to enter the expected mime type of the document (following RFC6838) and a description to explain the purpose of the requested document.
      """

  @ui @AC_SIMPL-4649_AC3 @D11
  Scenario: SIMPL-4649 AC3 Given that I have specified the additional documents required, when I try to submit the fo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      Given that I have specified the additional documents required, when I try to submit the form, the system does not permit to finish the action if any of the fields are not filled.
      """

  @ui @AC_SIMPL-4649_AC4 @D11 @manual
  Scenario: SIMPL-4649 AC4 Given that I have successfully submitted the request for additional documents, when I view
    # @manual: D10 keeps the status unchanged when a document is requested; no decision names the UI text that shows 'additional documents requested'. Question: the indicator text.
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have successfully submitted the request for additional documents
      """
    When the UI user does
      """
      I view the onboarding request information page
      """
    Then the UI shows
      """
      I should see an update to the onboarding request status indicating that additional documents are requested.
      """
