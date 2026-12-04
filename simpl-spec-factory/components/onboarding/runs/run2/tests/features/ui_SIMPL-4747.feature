@ui
Feature: Dataspace Governance Authority creates an onboarding procedure template for a given partipant type
  UI criteria of SIMPL-4747. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4747_AC1 @D21
  Scenario: SIMPL-4747 AC1 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, the page should provide a creation interface,
    # allowing me to create a new onboarding procedure for the selected participant type.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    Then the page shows the control "Define Onboarding Procedure"

  @ui @AC_SIMPL-4747_AC2 @D21
  Scenario: SIMPL-4747 AC2 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, the creation interface should allow me to
    # define one or more documents that are required for onboarding the selected
    # participant type.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the page shows the field "Document Name"
    When the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the page shows the field "Document Description"

  @ui @AC_SIMPL-4747_AC3 @D21
  Scenario: SIMPL-4747 AC3 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, for each document, I should be able to enter a
    # description that explains what the document must contain (e.g., "Business License",
    # "Proof of Identity", etc.).
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the page shows the field "Document Description"
    And the field "Document Description" is editable

  @ui @AC_SIMPL-4747_AC4 @D21
  Scenario: SIMPL-4747 AC4 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, for each document, I should be able to select
    # a MIME type as defined in RFC2046 (e.g., "application/pdf", "image/jpeg", etc.).
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the select "MIME type" offers "application/pdf"

  @ui @AC_SIMPL-4747_AC5 @D21
  Scenario: SIMPL-4747 AC5 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, after defining the mandatory documents, the
    # system should save the onboarding procedure successfully, associating it with the
    # selected participant type.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user fills "Expiration timeframe" with "10"
    And the user selects "Day" in "unit"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    And the user fills the last "Document Name" field with "Licence {RID}"
    And the user fills the last "Document Description" field with "Business licence {RID}"
    And the user selects "application/pdf" in the last "MIME type" field
    And the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" exists with the document template "Licence {RID}"

  @ui @AC_SIMPL-4747_AC6 @D21
  Scenario: SIMPL-4747 AC6 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, after creating the onboarding procedure, the
    # system should display it on the onboarding procedures summary page, under the
    # corresponding participant type tab.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user fills "Expiration timeframe" with "10"
    And the user selects "Day" in "unit"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    And the user fills the last "Document Name" field with "Licence {RID}"
    And the user fills the last "Document Description" field with "Business licence {RID}"
    And the user selects "application/pdf" in the last "MIME type" field
    And the user clicks "Save"
    And the user reloads the page
    And the user opens the onboarding procedure of "Application Provider"
    Then the page shows "Licence {RID}"

  @ui @AC_SIMPL-4747_AC7 @D21
  Scenario: SIMPL-4747 AC7 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Decision override (Data, D21): a type without a template is APPLICATION_PROVIDER after its template is deleted; do not assume any other type lacks one.
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page and select a specific participant type
    # with no onboarding procedure defined, for each document, the summary page should
    # display the document description and MIME type.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user fills "Expiration timeframe" with "10"
    And the user selects "Day" in "unit"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    And the user fills the last "Document Name" field with "Licence {RID}"
    And the user fills the last "Document Description" field with "Business licence {RID}"
    And the user selects "application/pdf" in the last "MIME type" field
    And the user clicks "Save"
    And the user reloads the page
    And the user opens the onboarding procedure of "Application Provider"
    Then the page shows "Business licence {RID}"
    And the page shows "application/pdf"
