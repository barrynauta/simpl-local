@ui
Feature: SIMPL-20243 UI Applicant uploads and reads eIDAS document on their onboarding procedure
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-20243_AC1 @D24
  Scenario: SIMPL-20243 AC1 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request (see SIMPL-20519)
      """
    When the UI user does
      """
      I open my onboarding request
      """
    Then the UI shows
      """
      Then I see the eIDAS document input form in the list of onboarding request documents
      """

  @ui @AC_SIMPL-20243_AC2 @D24
  Scenario: SIMPL-20243 AC2 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application via eIDAS using my eID credentials And the onboarding request is in the IN PROGRESS status
      """
    When the UI user does
      """
      I open my onboarding request
      """
    Then the UI shows
      """
      Then I see the eIDAS document input form in the list of onboarding request documents And I see an enabled button "Retrieve My eIDAS Data"
      """

  @ui @AC_SIMPL-20243_AC3 @D24
  Scenario: SIMPL-20243 AC3 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application via eIDAS using my eID credentials And the onboarding request is in the IN PROGRESS status
      """
    When the UI user does
      """
      I click on the "Retrieve My eIDAS Data"
      """
    Then the UI shows
      """
      Then the eID information is fetched in the background And the "View My eIDAS Data" button appears
      """

  @ui @AC_SIMPL-20243_AC4 @D24
  Scenario: SIMPL-20243 AC4 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application via eIDAS using my eID credentials And I have uploaded my eID attributes
      """
    When the UI user does
      """
      I click on the "View My eIDAS Data" button
      """
    Then the UI shows
      """
      Then I see a pop-up window that shows the eIDAS identity attributes shared with the service provider during login
      """

  @ui @AC_SIMPL-20243_AC5 @D24
  Scenario: SIMPL-20243 AC5 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application using an authentication method different from eIDAS (invoke the GET /user described in SIMPL-20635)
      """
    When the UI user does
      """
      I open my onboarding request
      """
    Then the UI shows
      """
      Then I see the eIDAS document input form in the list of documents that I can upload And I see a note on the eIDAS document that says that "Only users authenticated via eIDAS can upload this document."
      """

  @ui @AC_SIMPL-20243_AC6 @D24
  Scenario: SIMPL-20243 AC6 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application via eIDAS using my eID credentials
      """
    When the UI user does
      """
      I click on the "Retrieve My eIDAS Data" And an unexpected error occurs when invoking the API
      """
    Then the UI shows
      """
      Then an error message is displayed
      """

  @ui @AC_SIMPL-20243_AC7 @D24
  Scenario: SIMPL-20243 AC7 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant And a document of type eIDAS has been defined for the onboarding procedure template related to my onboarding request And I have logged in to the application via eIDAS using my eID credentials And I have uploaded my eID attributes
      """
    When the UI user does
      """
      I click on the "View My eIDAS Data" button And an unexpected error occurs when invoking the API
      """
    Then the UI shows
      """
      Then an error message is displayed
      """
