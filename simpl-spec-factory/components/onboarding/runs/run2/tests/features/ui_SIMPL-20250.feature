@ui
Feature: Governance Authority creates and updates eIDAS rules on onboarding procedure templates
  UI criteria of SIMPL-20250. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-20250_AC1 @D24 @D68
  Scenario: SIMPL-20250 AC1 GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled in the deplo
    # GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled
    # in the deployment configurations of the onboarding frontend component (1) When I
    # navigate to the Rules tab And I click on the "Edit Rules" and then the "Add Rules"
    # button Then I see a dropdown list that contains the item "eIDAS rule"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the page shows the control "eIDAS rule"

  @ui @AC_SIMPL-20250_AC2 @D24 @D68
  Scenario: SIMPL-20250 AC2 GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled in the deplo
    # GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled
    # in the deployment configurations of the onboarding frontend component (1) And the
    # eIDAS document template hasn't been created in the documents section of the page
    # (see SIMPL-20516) When I click on the "Add Rules" button Then the item "eIDAS rule"
    # list item is not clickable And below the "eIDAS document" label, I see the message
    # "Please create an eIDAS document template to enable eIDAS rules"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the menu item "eIDAS rule" is disabled
    And the page shows "Please create an eIDAS document template to enable eIDAS rules"

  @ui @AC_SIMPL-20250_AC3 @D24 @D68
  Scenario: SIMPL-20250 AC3 GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled in the deplo
    # GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled
    # in the deployment configurations of the onboarding frontend component (1) And the
    # eIDAS document template has been created in the documents section of the page (see
    # SIMPL-20516) When I click on the "Add Rules" button Then the item "eIDAS rule" item
    # is clickable
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the menu item "eIDAS rule" is enabled

  @ui @AC_SIMPL-20250_AC4 @D24 @D68
  Scenario: SIMPL-20250 AC4 GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled in the deplo
    # GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is enabled
    # in the deployment configurations of the onboarding frontend component (1) When I
    # click the button to create a new eIDAS rule Then a form to create the rule is shown
    # And the form contains the following fields (only underlined fields are new for the
    # eIDAS rule) a required "Rule Name" input text field to enter the rule name (max 255
    # chars) a required "Rule Description" input text field to enter the rule description
    # (max 500 characters) a required "Document" select field prepopulated to the eIDAS
    # document template name a required "Valid From" (required) and "Valid To" (non
    # required) fields to indicate the date validity
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "eIDAS rule"
    Then the page shows the fields "Rule Name, Rule Description, Document, Valid From, Valid To"
    And the field "Rule Name" is required
    And the field "Rule Description" is required
    And the field "Valid From" is required
    And the field "Valid To" is optional
    And the select "Document" shows "eIDAS Document" selected

  @ui @AC_SIMPL-20250_AC5 @D24 @D68
  Scenario: SIMPL-20250 AC5 GIVEN that I am authenticated with the T2IAA M role When I fill all required fields and any opt
    # GIVEN that I am authenticated with the T2IAA M role When I fill all required fields
    # and any optional fields with valid data Then the "Save Changes" button becomes
    # active
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "eIDAS rule"
    And the user fills "Rule Name" with "eidas-{RID}"
    And the user fills "Rule Description" with "eIDAS rule {RID}"
    And the user fills "Valid From" with "2026-01-01T00:00"
    And the user picks the first option in every empty select
    Then the page shows the control "Save Changes" enabled

  @ui @AC_SIMPL-20250_AC6 @D24 @D68
  Scenario: SIMPL-20250 AC6 GIVEN that I am authenticated with the T2IAA M role And I click on the button to edit the rules
    # GIVEN that I am authenticated with the T2IAA M role And I click on the button to
    # edit the rules And an eIDAS rule has already been defined When I update all required
    # fields and any optional fields with valid data Then the "Save Changes" button is
    # enabled for the update
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And the template for "APPLICATION_PROVIDER" has an active eIDAS rule "eid" requiring an attribute that the eIDAS document has
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills "Rule Description" with "Changed {RID}"
    Then the page shows the control "Save Changes" enabled

  @ui @AC_SIMPL-20250_AC7 @D24 @D68
  Scenario: SIMPL-20250 AC7 GIVEN that I am authenticated with the T2IAA M role And the "Save Changes" button is enabled Wh
    # GIVEN that I am authenticated with the T2IAA M role And the "Save Changes" button is
    # enabled When I click the button Then the rule is saved
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "eIDAS rule"
    And the user fills "Rule Name" with "eidas-{RID}"
    And the user fills "Rule Description" with "eIDAS rule {RID}"
    And the user fills "Valid From" with "2026-01-01T00:00"
    And the user picks the first option in every empty select
    And the user clicks "Save Changes"
    Then the template for "APPLICATION_PROVIDER" has a rule whose name starts with "eidas-{RID}"

  @ui @AC_SIMPL-20250_AC8 @D24 @D68
  Scenario: SIMPL-20250 AC8 GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is disabled in the depl
    # Decision override (D68): runs on the eIDAS-off UI (EIDAS_OFF_UI_URL, port 4634).
    # GIVEN that I am authenticated with the T2IAA M role And the eIDAS login is disabled
    # in the deployment configurations of the onboarding frontend component (1) When I
    # navigate to the Rules tab And I click on the "Edit Rules" and then the "Add Rules"
    # button Then I see a dropdown list that does not contain the item "eIDAS rule"
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
      | name           | mandatory | mime             | type   |
      | Document A     | true      | application/pdf  | UPLOAD |
      | eIDAS Document | false     | application/json | EIDAS  |
    And "manager1" is logged in to the eIDAS-off onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    Then the page shows the control "Presence check"
    And the page does not show the control "eIDAS rule"

  @ui @AC_SIMPL-20250_AC9 @D24 @D68 @manual
  Scenario: SIMPL-20250 AC9 GIVEN that I am an IT system administrator, responsible for installing the onboarding frontend
    # Decision override (D68): runs on the eIDAS-off UI (port 4634).
    # GIVEN that I am an IT system administrator, responsible for installing the
    # onboarding frontend component (1) When I read the deployment documentation of the
    # component Then I see the property to use to enable or disable the eIDAS login
    # feature And I see that by default the feature is disabled (1) By default, this
    # feature is disabled on the component, and should be enabled at deployment time by
    # the IT Administrators installing the component into the agent (see last AC).
    Given the criterion is checked by hand
