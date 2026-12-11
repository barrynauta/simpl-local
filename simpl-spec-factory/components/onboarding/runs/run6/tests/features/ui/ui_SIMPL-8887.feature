@ui @SIMPL-8887
Feature: SIMPL-8887 [UI] Add the "name" attribute to document templates

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-8887_AC1
  Scenario: SIMPL-8887 AC1 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) when navigating to the Documents tab of an onboarding procedure template I want to create one or more document templates and see a mandatory input field where I can insert a name for each template
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-8887_AC2
  Scenario: SIMPL-8887 AC2 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) when navigating to the Documents tab of an onboarding procedure template I want to update a document template and modify the mandatory input field where I can modify the name for each template
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-8887_AC3
  Scenario: SIMPL-8887 AC3 Given that I am logged in as Dataspace governance authority user with the Tier 2 authoriza
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in as Dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) when navigating to the Documents tab of an onboarding procedure template I want to see the list of document templates and for each document template I should see the name attribute
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
