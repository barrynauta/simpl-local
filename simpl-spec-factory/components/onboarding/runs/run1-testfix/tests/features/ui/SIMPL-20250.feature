@ui
Feature: SIMPL-20250 UI Governance Authority creates and updates eIDAS rules on onboarding procedure templates
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-20250_AC1 @D24
  Scenario: SIMPL-20250 AC1 GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the d
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1)
      """
    When the UI user does
      """
      I navigate to the Rules tab And I click on the "Edit Rules" and
      """
    Then the UI shows
      """
      then the "Add Rules" button Then I see a dropdown list that contains the item "eIDAS rule"
      """

  @ui @AC_SIMPL-20250_AC2 @D24
  Scenario: SIMPL-20250 AC2 GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the d
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1) And the eIDAS document template hasn't been created in the documents section of the page (see SIMPL-20516)
      """
    When the UI user does
      """
      I click on the "Add Rules" button
      """
    Then the UI shows
      """
      Then the item "eIDAS rule" list item is not clickable And below the "eIDAS document" label, I see the message "Please create an eIDAS document template to enable eIDAS rules"
      """

  @ui @AC_SIMPL-20250_AC3 @D24
  Scenario: SIMPL-20250 AC3 GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the d
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1) And the eIDAS document template has been created in the documents section of the page (see SIMPL-20516)
      """
    When the UI user does
      """
      I click on the "Add Rules" button
      """
    Then the UI shows
      """
      Then the item "eIDAS rule" item is clickable
      """

  @ui @AC_SIMPL-20250_AC4 @D24
  Scenario: SIMPL-20250 AC4 GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the d
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1)
      """
    When the UI user does
      """
      I click the button to create a new eIDAS rule
      """
    Then the UI shows
      """
      Then a form to create the rule is shown And the form contains the following fields (only underlined fields are new for the eIDAS rule) a required "Rule Name" input text field to enter the rule name (max 255 chars) a required "Rule Description" input text field to enter the rule description (max 500 characters) a required "Document" select field prepopulated to the eIDAS document template name a required "Valid From" (required) and "Valid To" (non required) fields to indicate the date validity range of the rule +a required "Applicable To" radio button with "Natural Person" and "Legal Person" options+ +a required "eIDAS Attribute" dropdown field that allows to chose one eIDAS identity attribute (filtered by Natural or Legal person)+ +a required "Condition" dropdown field that allows to chose between the "IS PRESENT" or "CONTAINS" options+ +a "Value" field that is enabled and required only if the "condition" field is set to "CONTAINS"+ a "enabled" checkbox that allows activation or deactivation of the rule a "Autoapprove" checkbox that links the rule to the automatic approval of the onboarding request a "Required" checkbox to indicate that the rule is required for the request to pass the automatic validation
      """

  @ui @AC_SIMPL-20250_AC5 @D24
  Scenario: SIMPL-20250 AC5 GIVEN that I am authenticated with the T2IAAM role When I fill all required fields and any
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role
      """
    When the UI user does
      """
      I fill all required fields and any optional fields with valid data
      """
    Then the UI shows
      """
      Then the "Save Changes" button becomes active
      """

  @ui @AC_SIMPL-20250_AC6 @D24
  Scenario: SIMPL-20250 AC6 GIVEN that I am authenticated with the T2IAAM role And I click on the button to edit the r
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And I click on the button to edit the rules And an eIDAS rule has already been defined
      """
    When the UI user does
      """
      I update all required fields and any optional fields with valid data
      """
    Then the UI shows
      """
      Then the "Save Changes" button is enabled for the update
      """

  @ui @AC_SIMPL-20250_AC7 @D24
  Scenario: SIMPL-20250 AC7 GIVEN that I am authenticated with the T2IAAM role And the "Save Changes" button is enable
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the "Save Changes" button is enabled
      """
    When the UI user does
      """
      I click the button
      """
    Then the UI shows
      """
      Then the rule is saved
      """

  @ui @AC_SIMPL-20250_AC8 @D24 @manual
  Scenario: SIMPL-20250 AC8 GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is disabled in the
    # @manual: Needs the eIDAS feature switched off; the stack runs one configuration (E6: ONBOARDING_EIDAS_ENABLED=true). Question: a second UI deployment or a test switch for it.
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the eIDAS login is disabled in the deployment configurations of the onboarding frontend component (1)
      """
    When the UI user does
      """
      I navigate to the Rules tab And I click on the "Edit Rules" and
      """
    Then the UI shows
      """
      then the "Add Rules" button Then I see a dropdown list that does not contain the item "eIDAS rule"
      """

  @ui @AC_SIMPL-20250_AC9 @D24 @manual
  Scenario: SIMPL-20250 AC9 GIVEN that I am an IT system administrator, responsible for installing the onboarding fron
    # @manual: Reads the deployment documentation, not the UI. Check by review of the build's README.
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am an IT system administrator, responsible for installing the onboarding frontend component (1)
      """
    When the UI user does
      """
      I read the deployment documentation of the component
      """
    Then the UI shows
      """
      Then I see the property to use to enable or disable the eIDAS login feature And I see that by default the feature is disabled
      """
