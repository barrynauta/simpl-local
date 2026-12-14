@ui @SIMPL-4747
Feature: SIMPL-4747 [UI] Dataspace Governance Authority creates an onboarding procedure template for a given partipant type

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4747_AC1
  Scenario: SIMPL-4747 AC1 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, the page should provide a creation interface, allowing me to create a new onboarding procedure for the selected participant type.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC2
  Scenario: SIMPL-4747 AC2 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, the creation interface should allow me to define one or more documents that are required for onboarding the selected participant type.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC3
  Scenario: SIMPL-4747 AC3 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document, I should be able to enter a description that explains what the document must contain (e.g., "Business License", "Proof of Identity", etc.).
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC4
  Scenario: SIMPL-4747 AC4 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document, I should be able to select a MIME type as defined in RFC2046 (e.g., "application/pdf", "image/jpeg", etc.).
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC5
  Scenario: SIMPL-4747 AC5 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, after defining the mandatory documents, the system should save the onboarding procedure successfully, associating it with the selected participant type.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC6
  Scenario: SIMPL-4747 AC6 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, after creating the onboarding procedure, the system should display it on the onboarding procedures summary page, under the corresponding participant type tab.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4747_AC7
  Scenario: SIMPL-4747 AC7 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document, the summary page should display the document description and MIME type.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
