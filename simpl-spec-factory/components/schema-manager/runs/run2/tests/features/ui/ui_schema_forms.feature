@ui
Feature: UI: create a schema and create a new version
  Browser steps in features/steps/ui_steps.py (step 60). Texts follow D32 and D34.

  @AC_SIMPL-13355_AC1 @AC_SIMPL-32800_AC1 @D5 @D32 @D6 @serial
  Scenario: Creating a resource description schema through the form
    Given I am logged in to the schema management UI as "ga-admin"
    When I open the create schema form
    Then the schema type is "RESOURCE" and the resource type control is enabled
    And the resource type control offers Data, Application and Infrastructure
    When I fill in a new name, a title, a description, the resource type "Data" and a valid .ttl file
    And I submit the form
    Then the UI has sent POST /schemas with the fields name, title, description, schemaType, resourceType and schemaFile
    And the form closes and the list page shows a success message

  @AC_SIMPL-32800_AC2 @D34 @D8 @serial
  Scenario: Creating the federated search schema through the form
    Given I am logged in to the schema management UI as "ga-admin"
    And no federated search schema is PUBLISHED
    When I open the create schema form
    And I select the schema type "SEARCH"
    Then the resource type control is empty and disabled
    When I fill in a new name, a title, a description and a valid .ttl file
    And I submit the form
    Then the UI has sent POST /schemas with schemaType SEARCH and without resourceType
    And the form closes and the list page shows a success message

  @AC_SIMPL-13355_AC2 @AC_SIMPL-32800_AC3 @D32 @negative
  Scenario: An existing resource description schema name keeps the form open with a message
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the create schema form
    And I fill in the name of "A", a title, a description, the resource type "Data" and a valid .ttl file
    And I submit the form
    Then the form stays open
    And the message "A schema with that name already exists." is shown at the top of the form

  @AC_SIMPL-32800_AC4 @D32 @serial @negative
  Scenario: An existing federated search schema name keeps the form open with a message
    Given I am logged in to the schema management UI as "ga-admin"
    And a federated search schema "S" that is REVOKED
    When I open the create schema form
    And I select the schema type "SEARCH"
    And I fill in the name of "S", a title, a description and a valid .ttl file
    And I submit the form
    Then the form stays open
    And the message "A schema with that name already exists." is shown at the top of the form

  @AC_SIMPL-32800_AC5 @D32 @D8 @serial @negative
  Scenario: A second federated search schema keeps the form open with a message
    Given I am logged in to the schema management UI as "ga-admin"
    And a federated search schema "S" that is PUBLISHED
    When I open the create schema form
    And I select the schema type "SEARCH"
    And I fill in a new name, a title, a description and a valid .ttl file
    And I submit the form
    Then the form stays open
    And the message "There exists already a published federated search schema definition" is shown at the top of the form

  @AC_SIMPL-13355_AC2 @D32 @negative
  Scenario: An invalid file keeps the form open with the problem title and description
    Given I am logged in to the schema management UI as "ga-admin"
    When I open the create schema form
    And I fill in a new name, a title, a description, the resource type "Data" and the file "syntax_error.ttl"
    And I submit the form
    Then the form stays open
    And a message at the top of the form shows the problem title and one line per description

  @D32 @negative
  Scenario: Missing required fields are shown inline
    Given I am logged in to the schema management UI as "ga-admin"
    When I open the create schema form
    And I leave the name empty
    Then an inline message is shown next to the name field

  @AC_SIMPL-32808_AC1 @AC_SIMPL-20770_AC1 @AC_SIMPL-20770_AC2 @AC_SIMPL-13358_AC1 @D3 @D14 @D32
  Scenario: Creating a new version of a resource description schema through the form
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    And I start the create new version action
    Then the new version form has no version field and no schema type selection
    When I fill in a changelog and a valid .ttl file
    And I submit the form
    Then the UI has sent POST /schemas/{schemaName}/versions with schemaType RESOURCE, without a version
    And I am back on the details page of "A" and version "2" is listed

  @AC_SIMPL-32808_AC2 @AC_SIMPL-32808_AC3 @D14 @serial
  Scenario: Creating a new version of the federated search schema through the form
    Given I am logged in to the schema management UI as "ga-admin"
    And a federated search schema "S" that is PUBLISHED
    When I open the details page of "S" from the schemas list
    And I start the create new version action
    And I fill in a changelog and a valid .ttl file
    And I submit the form
    Then the UI has sent POST /schemas/{schemaName}/versions with schemaType SEARCH
    And I am back on the details page of "S" and version "2" is listed

  @AC_SIMPL-32808_AC4 @AC_SIMPL-13358_AC2 @D32 @negative
  Scenario: The new version form validates its fields inline
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    And I start the create new version action
    And I leave the changelog empty and do not choose a file
    Then inline messages are shown next to the changelog and the file fields
    And the submit button is disabled

  @AC_SIMPL-32808_AC5 @AC_SIMPL-13358_AC3 @AC_SIMPL-20770_AC3 @D32 @negative
  Scenario: An API error on a new version keeps the form open with a message at the top
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    And I start the create new version action
    And I fill in a changelog and the file "syntax_error.ttl"
    And I submit the form
    Then the form stays open
    And a message at the top of the form shows the problem title and one line per description

  @D26 @negative
  Scenario: Write actions are disabled for a viewer
    Given I am logged in to the schema management UI as "ga-viewer"
    When I open the schemas list page
    Then the new schema, new version and revoke actions are disabled
