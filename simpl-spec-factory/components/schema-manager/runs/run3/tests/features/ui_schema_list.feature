@ui
Feature: UI: schema list and versions page
  Gherkin only; step 60 adds the browser steps. The UI calls the API of this component.
  Sorting is on the current page only, in the browser (D31). There is no Creator column (D30).

  @AC_SIMPL-15837_AC1 @AC_SIMPL-32790_AC1 @D30 @D31 @D36
  Scenario: The schema list shows one row per schema with its key columns
    Given the user "ga-viewer" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    When the user opens the schema list page
    Then the UI has called GET /schemas for the first page
    And the table shows the columns "Schema Name, Title, Description, SchemaType, Resource Type, Latest Version, Status"
    And the table shows a "Creation Date" column only when GET /schemas returns "created"
    And the table shows no "Creator" column
    And the row of "A" shows its name, title, description, schema type, resource type, latest version and status
    And the user can sort the current page by "Schema Name" and by "Title"
    And the list has pagination controls

  @AC_SIMPL-15837_AC2 @AC_SIMPL-32790_AC2 @D34 @D6
  Scenario: Filtering the list re-calls the API with the filter values
    Given the user "ga-viewer" is logged in to the schema management UI
    And the user is on the schema list page
    When the user filters on status "PUBLISHED" and resource type "application"
    Then the UI calls GET /schemas with status "PUBLISHED" and resourceType "Application"
    And the list shows only schemas with status "PUBLISHED" and resource type "Application"

  @AC_SIMPL-32790_AC2 @D34
  Scenario: Choosing schema type SEARCH clears and disables the resource type filter
    Given the user "ga-viewer" is logged in to the schema management UI
    And the user is on the schema list page
    And the user has chosen resource type "data" in the filters
    When the user chooses schema type "SEARCH" in the filters
    Then the resource type filter is cleared and disabled
    And the UI calls GET /schemas with schemaType "SEARCH" and without resourceType

  @AC_SIMPL-15837_AC3 @AC_SIMPL-32790_AC3
  Scenario: Clicking a schema name opens its details page with all versions
    Given the user "ga-viewer" is logged in to the schema management UI
    And a resource description schema "A" with 2 versions exists for the UI
    And the user is on the schema list page
    When the user clicks the name of "A"
    Then the details page of "A" is shown
    And the details page lists versions "1" and "2"

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D32 @D26 @negative
  Scenario: A failed list load shows an error and no table
    Given the user "ga-viewer" is logged in to the schema management UI
    And GET /schemas answers 500 for the UI
    When the user opens the schema list page
    Then the page shows "Could not load schemas. Please try again later."
    And the table, its filters and its pagination are not shown

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D26 @negative
  Scenario: A user without a schema role does not see the list
    Given the user "ga-norole" is logged in to the schema management UI
    When the user opens the schema list page
    Then the table, its filters and its pagination are not shown
    And the page shows an error message

  @AC_SIMPL-15837_AC4 @AC_SIMPL-32790_AC4 @D26 @D32 @negative
  Scenario: An expired session sends the user to the login
    Given the user "ga-viewer" is logged in to the schema management UI
    And the session of the user has expired
    When the user opens the schema list page
    Then the user is sent to the login page

  @AC_SIMPL-15837_AC5 @AC_SIMPL-32790_AC5
  Scenario: A filter with no match shows the headers, an empty body and a no-results message
    Given the user "ga-viewer" is logged in to the schema management UI
    And the user is on the schema list page
    When the user filters on a combination that matches no schema
    Then the table headers are shown with an empty body
    And a message says that no schemas were found
    And the pagination controls are disabled or hidden

  @AC_SIMPL-13346_AC1 @AC_SIMPL-32787_AC1 @D30 @D11 @D31
  Scenario: The versions page lists each version
    Given the user "ga-viewer" is logged in to the schema management UI
    And a resource description schema "A" with 2 versions exists for the UI
    When the user opens the details page of "A"
    Then the UI has called GET /schemas/{schemaName}/versions with the schema type of "A"
    And the versions table shows the columns "Version, SchemaType, Resource Type, Creation Date, Latest Change"
    And the versions table shows no "Creator" column
    And the user can sort the versions on the page by "Version" and by "Creation Date"
