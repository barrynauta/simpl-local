@ui
Feature: SIMPL-8887 UI Add the "name" attribute to document templates
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-8887_AC1 @D21
  Scenario: SIMPL-8887 AC1 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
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
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) when navigating to the Documents tab of an onboarding procedure template I want to create one or more document templates and see a mandatory input field where I can insert a name for each template
      """

  @ui @AC_SIMPL-8887_AC2 @D21
  Scenario: SIMPL-8887 AC2 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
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
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) when navigating to the Documents tab of an onboarding procedure template I want to update a document template and modify the mandatory input field where I can modify the name for each template
      """

  @ui @AC_SIMPL-8887_AC3 @D21
  Scenario: SIMPL-8887 AC3 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM)
      """
    When the UI user does
      """
      navigating to the Documents tab of an onboarding procedure template I want to see the list of document templates and for each document template
      """
    Then the UI shows
      """
      I should see the name attribute
      """
