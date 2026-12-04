@ui
Feature: SIMPL-4653 UI Applicant dataspace participant view all the documents attached to an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4653_AC1 @D11
  Scenario: SIMPL-4653 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a section on the page that displays all the documents attached to the onboarding request.
      """

  @ui @AC_SIMPL-4653_AC2 @D11
  Scenario: SIMPL-4653 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, wanting to download a document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to click on a download link or button and download the document to my local machine.
      """

  @ui @AC_SIMPL-4653_AC3 @D11
  Scenario: SIMPL-4653 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, wanting to download a document
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should provide the document in its original format and with its original contents.
      """
