@ui
Feature: SIMPL-20516 UI Governance Authority Manages eIDAS document on onboarding procedure templates
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-20516_AC1 @D24
  Scenario: SIMPL-20516 AC1 GIVEN that I am authenticated with the T2IAAM role And eIDAS login is enabled in the deplo
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And eIDAS login is enabled in the deployment configurations of the onboarding frontend component (1)
      """
    When the UI user does
      """
      I click on the "Edit Documents" and
      """
    Then the UI shows
      """
      then the "Add Documents" button Then I see a dropdown list that contains the item "eIDAS document"
      """

  @ui @AC_SIMPL-20516_AC2 @D24
  Scenario: SIMPL-20516 AC2 GIVEN that I am authenticated with the T2IAAM role And I click on the item to create an "e
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And I click on the item to create an "eIDAS Document"
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      Then I see a document template creation form that contains a "Document Name" input text prepopulated with the "eIDAS Document" text a "Document Description" input text prepopulated with the following description "eIDAS Document. Upload your eID identity" a "Mandatory" toggle default to false a "Document Type" read-only field with the value of "eIDAS"
      """

  @ui @AC_SIMPL-20516_AC3 @D24
  Scenario: SIMPL-20516 AC3 GIVEN that I am authenticated with the T2IAAM role And the document template of type eIDAS
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role And the document template of type eIDAS has already been added to the onboarding template via the "Save Changes" button
      """
    When the UI user does
      """
      I click on the "Add Documents" button
      """
    Then the UI shows
      """
      Then I see that the "eIDAS Document" item is disabled And below the "eIDAS Document" label, I see the message "Only one eIDAS document is allowed for each onboarding procedure template"
      """

  @ui @AC_SIMPL-20516_AC4 @D24 @manual
  Scenario: SIMPL-20516 AC4 GIVEN that eIDAS login is disabled in the deployment configurations of the onboarding fron
    # @manual: Needs the eIDAS feature switched off; the stack runs one configuration (E6: ONBOARDING_EIDAS_ENABLED=true). Question: a second UI deployment or a test switch for it.
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that eIDAS login is disabled in the deployment configurations of the onboarding frontend component (1)
      """
    When the UI user does
      """
      viewing the onboarding procedure template page
      """
    Then the UI shows
      """
      Then the "eIDAS document" item is not visible in the "Add Documents" dropdown list
      """

  @ui @AC_SIMPL-20516_AC5 @D24 @manual
  Scenario: SIMPL-20516 AC5 GIVEN that I am an IT system administrator, responsible for installing the onboarding fron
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
