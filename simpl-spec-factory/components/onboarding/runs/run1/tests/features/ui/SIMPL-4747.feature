@ui
Feature: SIMPL-4747 UI Dataspace Governance Authority creates an onboarding procedure template for a given partipant type
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4747_AC1 @D21
  Scenario: SIMPL-4747 AC1 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, the page
      """
    Then the UI shows
      """
      should provide a creation interface, allowing me to create a new onboarding procedure for the selected participant type.
      """

  @ui @AC_SIMPL-4747_AC2 @D21
  Scenario: SIMPL-4747 AC2 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, the creation interface
      """
    Then the UI shows
      """
      should allow me to define one or more documents that are required for onboarding the selected participant type.
      """

  @ui @AC_SIMPL-4747_AC3 @D21
  Scenario: SIMPL-4747 AC3 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document
      """
    Then the UI shows
      """
      I should be able to enter a description that explains what the document must contain (e.g., "Business License", "Proof of Identity", etc.).
      """

  @ui @AC_SIMPL-4747_AC4 @D21
  Scenario: SIMPL-4747 AC4 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document
      """
    Then the UI shows
      """
      I should be able to select a MIME type as defined in RFC2046 (e.g., "application/pdf", "image/jpeg", etc.).
      """

  @ui @AC_SIMPL-4747_AC5 @D21
  Scenario: SIMPL-4747 AC5 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, after defining the mandatory documents
      """
    Then the UI shows
      """
      the system should save the onboarding procedure successfully, associating it with the selected participant type.
      """

  @ui @AC_SIMPL-4747_AC6 @D21
  Scenario: SIMPL-4747 AC6 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, after creating the onboarding procedure
      """
    Then the UI shows
      """
      the system should display it on the onboarding procedures summary page, under the corresponding participant type tab.
      """

  @ui @AC_SIMPL-4747_AC7 @D21
  Scenario: SIMPL-4747 AC7 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page and select a specific participant type with no onboarding procedure defined, for each document, the summary page
      """
    Then the UI shows
      """
      should display the document description and MIME type.
      """
