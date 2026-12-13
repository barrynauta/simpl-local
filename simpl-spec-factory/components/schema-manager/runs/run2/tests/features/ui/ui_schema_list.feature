@ui
Feature: UI: list of schemas and version history
  Browser steps in features/steps/ui_steps.py (step 60). Texts follow D32 to D35.

  @AC_SIMPL-15837_AC1 @AC_SIMPL-32790_AC1 @D30 @D31
  Scenario: The schema list shows the schema metadata with paging and sorting
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    When I open the schemas list page
    Then the UI has called GET /schemas for the first page
    And the table shows the columns Schema Name, Title, Description, SchemaType, Resource Type, Latest Version and Status
    And the table has a Creation Date column, filled from "created" when the list item holds it (D30 does not require it)
    And the table has no Creator column
    And I can sort the rows of the current page by Schema Name and by Title
    And I can move between pages

  @AC_SIMPL-15837_AC2 @AC_SIMPL-32790_AC2 @D34
  Scenario: Filters call the API again with the selected query parameters
    Given I am logged in to the schema management UI as "ga-viewer"
    When I open the schemas list page
    And I filter on status "PUBLISHED" and resource type "Application"
    Then the UI calls GET /schemas with status PUBLISHED and resourceType Application
    And only matching schemas are shown

  @AC_SIMPL-32790_AC2 @D34
  Scenario: Selecting schema type SEARCH clears and disables the resource type filter
    Given I am logged in to the schema management UI as "ga-viewer"
    When I open the schemas list page
    And I select the resource type "Data" in the filters
    And I select the schema type "SEARCH" in the filters
    Then the resource type filter is empty and disabled
    And the UI calls GET /schemas with schemaType SEARCH and without resourceType

  @AC_SIMPL-15837_AC3 @AC_SIMPL-32790_AC3
  Scenario: Clicking a schema name opens its details page with its versions
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    When I open the schemas list page
    And I click the name of "A"
    Then the details page of "A" is shown with all its versions

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D32 @negative
  Scenario: A failed list load shows an error instead of the table
    Given I am logged in to the schema management UI as "ga-viewer"
    And the API answers GET /schemas with 500
    When I open the schemas list page
    Then the schema table and its controls are not shown
    And the message "Could not load schemas. Please try again later." is shown

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D26 @negative
  Scenario: A user without a schema role cannot see the list
    Given I am logged in to the schema management UI as "ga-norole"
    When I open the schemas list page
    Then the schema table and its controls are not shown
    And an error message is shown

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D26 @D32 @negative
  Scenario: An expired session goes to the login page
    Given I am logged in to the schema management UI as "ga-viewer"
    And my session has expired
    When I open the schemas list page
    Then I am sent to the login page

  @AC_SIMPL-15837_AC5 @AC_SIMPL-32790_AC5
  Scenario: Filters with no match show the headers and a no-results message
    Given I am logged in to the schema management UI as "ga-viewer"
    When I open the schemas list page
    And I filter on a resource type with no schemas
    Then the table headers are shown with an empty body
    And a message says that no schemas were found
    And the pagination controls are disabled or hidden

  @AC_SIMPL-13346_AC1 @AC_SIMPL-32787_AC1 @D11 @D30 @D31
  Scenario: The details page lists the versions of a schema
    Given I am logged in to the schema management UI as "ga-viewer"
    And a resource description schema "A" of resource type "Data"
    And "A" has a new version
    When I open the details page of "A" from the schemas list
    Then the UI has called GET /schemas/{schemaName}/versions with the schemaType of "A"
    And the versions table shows Version, SchemaType, Resource Type, Creation Date and Latest Change for each version
    And the versions table has no Creator column
    And I can sort the versions of the current page by Version and by Creation Date
