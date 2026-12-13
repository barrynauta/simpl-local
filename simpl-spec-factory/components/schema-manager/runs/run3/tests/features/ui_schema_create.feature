@ui
Feature: UI: create a schema and create a new version
  Gherkin only; step 60 adds the browser steps. Texts follow D32. The UI has no version
  field (D3) and the new-version form takes the schema type of the schema viewed (D14).

  @AC_SIMPL-13355_AC1 @AC_SIMPL-32800_AC1 @D5 @D6 @D32 @D34
  Scenario: Create a resource description schema through the form
    Given the user "ga-admin" is logged in to the schema management UI
    When the user opens the "Create New Schema" form
    Then schema type "RESOURCE" is selected and the resource type control is enabled
    When the user enters a new name, a title and a description
    And the user chooses resource type "data"
    And the user uploads a valid ".ttl" file
    And the user submits the form
    Then the UI calls POST /schemas with the fields name, title, description, schemaType "RESOURCE", resourceType "Data" and schemaFile
    And the form closes and the list page shows a success message

  @AC_SIMPL-32800_AC2 @D34 @D8 @D32
  Scenario: Create the federated search schema through the form
    Given the user "ga-admin" is logged in to the schema management UI
    And no federated search schema is published for the UI
    When the user opens the "Create New Schema" form
    And the user chooses schema type "SEARCH"
    Then the resource type control is cleared and disabled
    When the user enters a new name, a title and a description
    And the user uploads a valid ".ttl" file
    And the user submits the form
    Then the UI calls POST /schemas with schemaType "SEARCH" and without resourceType
    And the form closes and the list page shows a success message

  @AC_SIMPL-13355_AC2 @AC_SIMPL-32800_AC3 @D32 @negative
  Scenario: An existing name keeps the user on the form with a message
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    When the user submits the create form with the name of "A", resource type "data" and a valid file
    Then the user stays on the form
    And the form shows at the top "A schema with that name already exists."

  @AC_SIMPL-32800_AC4 @D32 @negative
  Scenario: An existing federated search schema name keeps the user on the form
    Given the user "ga-admin" is logged in to the schema management UI
    And a revoked federated search schema "S" exists for the UI
    When the user submits the create form with schema type "SEARCH", the name of "S" and a valid file
    Then the user stays on the form
    And the form shows at the top "A schema with that name already exists."

  @AC_SIMPL-32800_AC5 @D32 @D8 @negative
  Scenario: A published federated search schema keeps the user on the form
    Given the user "ga-admin" is logged in to the schema management UI
    And a published federated search schema exists for the UI
    When the user submits the create form with schema type "SEARCH", a new name and a valid file
    Then the user stays on the form
    And the form shows at the top "There exists already a published federated search schema definition"

  @AC_SIMPL-13355_AC2 @D32 @negative
  Scenario: An invalid file keeps the user on the form with the title and one line per description
    Given the user "ga-admin" is logged in to the schema management UI
    When the user submits the create form with a new name, resource type "data" and a file with a syntax error
    Then the user stays on the form
    And the form shows at the top the problem title and one line per description

  @D32 @negative
  Scenario: Missing required fields are caught in the form
    Given the user "ga-admin" is logged in to the schema management UI
    When the user opens the "Create New Schema" form
    And the user leaves the name empty and submits
    Then the form shows an inline message next to the name field
    And the UI has not called POST /schemas

  @AC_SIMPL-32808_AC1 @AC_SIMPL-13358_AC1 @AC_SIMPL-20770_AC2 @D3 @D14 @D32
  Scenario: Create a new version of a resource description schema
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user starts "Create New Version"
    And the user enters a changelog and uploads a valid ".ttl" file
    And the user submits the form
    Then the UI calls POST /schemas/{schemaName}/versions as multipart/form-data with schemaType "RESOURCE" and without a version
    And the user is back on the details page of "A"
    And the versions table shows version "2"

  @AC_SIMPL-32808_AC2 @D14
  Scenario: The new version form has no schema type selection box
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user starts "Create New Version"
    Then the form has no schema type selection box

  @AC_SIMPL-32808_AC3 @D14
  Scenario: Create a new version of the federated search schema
    Given the user "ga-admin" is logged in to the schema management UI
    And a published federated search schema "S" exists for the UI
    And the user is on the details page of "S"
    When the user starts "Create New Version"
    And the user enters a changelog and uploads a valid ".ttl" file
    And the user submits the form
    Then the UI calls POST /schemas/{schemaName}/versions with schemaType "SEARCH"
    And the user is back on the details page of "S"

  @AC_SIMPL-20770_AC1 @D3
  Scenario: The new version form has no version field
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user starts "Create New Version"
    Then the form has no version field

  @AC_SIMPL-32808_AC4 @AC_SIMPL-13358_AC2 @D32 @negative
  Scenario Outline: Front-end validation of the new version form
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user starts "Create New Version"
    And the user <omission>
    Then the form shows an inline message next to the <field> field
    And the submit button is disabled

    Examples:
      | omission                 | field     |
      | leaves the changelog empty | changelog |
      | uploads no file          | file      |

  @AC_SIMPL-32808_AC5 @AC_SIMPL-13358_AC3 @AC_SIMPL-20770_AC3 @D32 @negative
  Scenario: An API error keeps the user on the new version form
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user submits a new version with a file with a syntax error
    Then the user stays on the form
    And the form shows at the top the problem title and one line per description

  @D26 @negative
  Scenario: A viewer cannot start the write actions
    Given the user "ga-viewer" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    When the user opens the schema list page
    Then the actions "New schema" and "Revoke" are disabled
    When the user opens the details page of "A"
    Then the action "Create New Version" is disabled
