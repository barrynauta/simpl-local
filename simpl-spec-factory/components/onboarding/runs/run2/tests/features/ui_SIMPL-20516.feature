@ui
Feature: Governance Authority Manages eIDAS document on onboarding procedure templates
  UI criteria of SIMPL-20516. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-20516_AC1 @D24 @D68
  Scenario: SIMPL-20516 AC1 GIVEN that I am authenticated with the T2IAA M role And eIDAS login is enabled in the deploymen
    # GIVEN that I am authenticated with the T2IAA M role And eIDAS login is enabled in
    # the deployment configurations of the onboarding frontend component (1) When I click
    # on the "Edit Documents" and then the "Add Documents" button Then I see a dropdown
    # list that contains the item "eIDAS document"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    Then the page shows the control "eIDAS document"

  @ui @AC_SIMPL-20516_AC2 @D24 @D68
  Scenario: SIMPL-20516 AC2 GIVEN that I am authenticated with the T2IAA M role And I click on the item to create an "eIDAS
    # GIVEN that I am authenticated with the T2IAA M role And I click on the item to
    # create an "eIDAS Document" Then I see a document template creation form that
    # contains a "Document Name" input text prepopulated with the "eIDAS Document" text a
    # "Document Description" input text prepopulated with the following description "eIDAS
    # Document. Upload your eID identity" a "Mandatory" toggle default to false a
    # "Document Type" read-only field with the value of "eIDAS"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    And the user clicks "eIDAS document"
    Then the last "Document Name" field holds "eIDAS Document"
    And the last "Document Description" field holds "eIDAS Document. Upload your eID identity"
    And the last "Mandatory" field is not checked
    And the last "Document Type" field shows "eIDAS" and is read-only

  @ui @AC_SIMPL-20516_AC3 @D24 @D68
  Scenario: SIMPL-20516 AC3 GIVEN that I am authenticated with the T2IAA M role And the document template of type eIDAS has
    # GIVEN that I am authenticated with the T2IAA M role And the document template of
    # type eIDAS has already been added to the onboarding template via the "Save Changes"
    # button When I click on the "Add Documents" button Then I see that the "eIDAS
    # Document" item is disabled And below the "eIDAS Document" label, I see the message
    # "Only one eIDAS document is allowed for each onboarding procedure template"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    Then the menu item "eIDAS document" is disabled
    And the page shows "Only one eIDAS document is allowed for each onboarding procedure template"

  @ui @AC_SIMPL-20516_AC4 @D24 @D68
  Scenario: SIMPL-20516 AC4 GIVEN that eIDAS login is disabled in the deployment configurations of the onboarding frontend
    # Decision override (D68): runs on the eIDAS-off UI (port 4634).
    # GIVEN that eIDAS login is disabled in the deployment configurations of the
    # onboarding frontend component (1) When viewing the onboarding procedure template
    # page Then the "eIDAS document" item is not visible in the "Add Documents" dropdown
    # list
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the eIDAS-off onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    Then the page shows the control "User Upload"
    And the page does not show the control "eIDAS document"

  @ui @AC_SIMPL-20516_AC5 @D24 @D68 @manual
  Scenario: SIMPL-20516 AC5 GIVEN that I am an IT system administrator, responsible for installing the onboarding frontend
    # Decision override (D68): runs on the eIDAS-off UI (port 4634).
    # GIVEN that I am an IT system administrator, responsible for installing the
    # onboarding frontend component (1) When I read the deployment documentation of the
    # component Then I see the property to use to enable or disable the eIDAS login
    # feature And I see that by default the feature is disabled (1) By default, this
    # feature is disabled on the component, and should be enabled at deployment time by
    # the IT Administrators installing the component into the agent (see last AC).
    Given the criterion is checked by hand
