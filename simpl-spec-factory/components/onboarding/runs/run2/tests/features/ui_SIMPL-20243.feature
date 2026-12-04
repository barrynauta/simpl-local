@ui
Feature: Applicant uploads and reads eIDAS document on their onboarding procedure
  UI criteria of SIMPL-20243. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-20243_AC1 @D24
  Scenario: SIMPL-20243 AC1 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document
    # template of type eIDAS has been defined for the onboarding procedure template
    # related to my onboarding request (see SIMPL-20519) When I open my onboarding request
    # Then I see the eIDAS document input form in the list of onboarding request documents
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "eIDAS Document"

  @ui @AC_SIMPL-20243_AC2 @D24
  Scenario: SIMPL-20243 AC2 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document
    # template of type eIDAS has been defined for the onboarding procedure template
    # related to my onboarding request And I have logged in to the application via eIDAS
    # using my eID credentials And the onboarding request is in the IN PROGRESS status
    # When I open my onboarding request Then I see the eIDAS document input form in the
    # list of onboarding request documents And I see an enabled button "Retrieve My eIDAS
    # Data"
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "eIDAS Document"
    And the page shows the control "Retrieve My eIDAS Data" enabled

  @ui @AC_SIMPL-20243_AC3 @D24
  Scenario: SIMPL-20243 AC3 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document
    # template of type eIDAS has been defined for the onboarding procedure template
    # related to my onboarding request And I have logged in to the application via eIDAS
    # using my eID credentials And the onboarding request is in the IN PROGRESS status
    # When I click on the "Retrieve My eIDAS Data" Then the eID information is fetched in
    # the background And the "View My eIDAS Data" button appears
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Retrieve My eIDAS Data"
    Then the page shows the control "View My eIDAS Data"

  @ui @AC_SIMPL-20243_AC4 @D24
  Scenario: SIMPL-20243 AC4 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document of type
    # eIDAS has been defined for the onboarding procedure template related to my
    # onboarding request And I have logged in to the application via eIDAS using my eID
    # credentials And I have uploaded my eID attributes When I click on the "View My eIDAS
    # Data" button Then I see a pop-up window that shows the eIDAS identity attributes
    # shared with the service provider during login
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "View My eIDAS Data"
    Then the dialog shows the eIDAS attribute values of the document "eIDAS Document"

  @ui @AC_SIMPL-20243_AC5 @D24
  Scenario: SIMPL-20243 AC5 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document
    # template of type eIDAS has been defined for the onboarding procedure template
    # related to my onboarding request And I have logged in to the application using an
    # authentication method different from eIDAS (invoke the GET /user described in
    # SIMPL-20635) When I open my onboarding request Then I see the eIDAS document input
    # form in the list of documents that I can upload And I see a note on the eIDAS
    # document that says that "Only users authenticated via eIDAS can upload this
    # document."
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "applicant1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "eIDAS Document"
    And the page shows "Only users authenticated via eIDAS can upload this document."

  @ui @AC_SIMPL-20243_AC6 @D24
  Scenario: SIMPL-20243 AC6 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document
    # template of type eIDAS has been defined for the onboarding procedure template
    # related to my onboarding request And I have logged in to the application via eIDAS
    # using my eID credentials When I click on the "Retrieve My eIDAS Data" And an
    # unexpected error occurs when invoking the API Then an error message is displayed
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the API call "POST /v1/onboardingRequests/*/documents/*/eidasAttributes" fails with status 500
    And the user clicks "Retrieve My eIDAS Data"
    Then the page shows text matching "error|failed|went wrong|try again"

  @ui @AC_SIMPL-20243_AC7 @D24
  Scenario: SIMPL-20243 AC7 GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # GIVEN that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant And a document of type
    # eIDAS has been defined for the onboarding procedure template related to my
    # onboarding request And I have logged in to the application via eIDAS using my eID
    # credentials And I have uploaded my eID attributes When I click on the "View My eIDAS
    # Data" button And an unexpected error occurs when invoking the API Then an error
    # message is displayed
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the API call "GET /v1/onboardingRequests/*/documents/*/eidasAttributes" fails with status 500
    And the user clicks "View My eIDAS Data"
    Then the page shows text matching "error|failed|went wrong|try again"
