@ui
Feature: UI: revoke, downloads and validation messages
  Browser steps in features/steps/ui_steps.py (step 60). Texts follow D32, D33 and D35.

  @AC_SIMPL-13361_AC1 @AC_SIMPL-20530_AC1 @D33 @serial
  Scenario: Revoking a published schema after confirmation
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data" that is PUBLISHED
    When I open the schemas list page
    And I click Revoke on "A"
    Then the popup asks 'Do you want to revoke "[A]"?'
    When I confirm the popup
    Then the UI has sent PATCH /schemas/{schemaName} with {"status": "REVOKED"}
    And the list refreshes and shows "A" as REVOKED
    And the success message "Success" with the text "Schema status changed" is shown

  @D33
  Scenario: Cancel in the revoke popup changes nothing
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data" that is PUBLISHED
    When I open the schemas list page
    And I click Revoke on "A"
    And I cancel the popup
    Then the popup is closed and "A" is still PUBLISHED

  @D33 @D9
  Scenario: The Revoke button shows only for published schemas and there is no Publish button
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data" that is REVOKED
    When I open the schemas list page
    Then "A" has no Revoke button
    And no schema has a Publish button

  @AC_SIMPL-13361_AC2 @AC_SIMPL-13361_AC3 @AC_SIMPL-13361_AC4 @AC_SIMPL-13361_AC5 @AC_SIMPL-13361_AC6 @AC_SIMPL-20530_AC4 @D26 @D32 @negative
  Scenario Outline: An API error on revoke shows an error notification and leaves the status unchanged (<code>)
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data" that is PUBLISHED
    And the API answers PATCH /schemas/{schemaName} with <code>
    When I open the schemas list page
    And I click Revoke on "A"
    And I confirm the popup
    Then an error notification shows the problem detail
    And "A" is still shown as PUBLISHED

    Examples:
      | code |
      | 400  |
      | 403  |
      | 404  |
      | 406  |
      | 500  |

  @AC_SIMPL-20067_AC1 @D16 @D35
  Scenario: Downloading the latest content of a schema
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    When I open the schemas list page
    And I click the download action of "A"
    Then the UI has called GET /schemas/{schemaName} with the schemaType of "A"
    And a file "[A].ttl" is downloaded with the latest content
    And the message 'Schema "[A]" has been downloaded successfully' is shown

  @D35
  Scenario: Downloading a version of a schema
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    And I click the download action of version "1"
    Then the UI has called GET /schemas/{schemaName}/1 with the schemaType of "A"
    And a file "[A]-1.ttl" is downloaded
    And the message 'Schema "[A]" version "1" downloaded successfully' is shown

  @AC_SIMPL-20067_AC2 @D35 @negative
  Scenario: A download error shows the problem detail
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    And the API answers GET /schemas/{schemaName} with 500
    When I open the schemas list page
    And I click the download action of "A"
    Then a "Download Error" message with the problem detail is shown

  @AC_SIMPL-24172_AC1 @AC_SIMPL-24172_AC2 @D22 @D32 @negative
  Scenario Outline: A syntactically invalid schema shows the syntax error (<form>)
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I submit the <form> form with the file "syntax_error.ttl"
    Then the form stays open
    And a message at the top of the form shows the problem title of the API answer

    Examples:
      | form              |
      | create schema     |
      | new version of A  |

  @AC_SIMPL-24172_AC3 @AC_SIMPL-24172_AC4 @AC_SIMPL-24173_AC2 @AC_SIMPL-24174_AC3 @AC_SIMPL-24174_AC4 @D32
  Scenario Outline: A valid schema shows no validation error (<form>)
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I submit the <form> form with a valid file
    Then no validation error message is shown

    Examples:
      | form              |
      | create schema     |
      | new version of A  |

  @AC_SIMPL-24173_AC1 @D19 @D22 @D32 @negative
  Scenario: A schema without a default property shows the default properties error
    Given I am logged in to the schema management UI as "ga-admin"
    When I submit the create schema form with the file "data_missing_edc_connector.ttl"
    Then the form stays open
    And a message at the top of the form shows the problem title of the API answer

  @AC_SIMPL-24174_AC1 @AC_SIMPL-24174_AC2 @D23 @D32 @negative @internal-vocabulary
  Scenario Outline: A schema that fails semantic validation shows the semantic error (<form>)
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I submit the <form> form with the file "data_semantic_error.ttl"
    Then the form stays open
    And a message at the top of the form shows the problem title of the API answer
    And the message has one line per issue description of the API answer

    Examples:
      | form              |
      | create schema     |
      | new version of A  |
