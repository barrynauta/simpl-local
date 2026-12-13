@ui
Feature: UI: revoke, download and validation messages
  Gherkin only; step 60 adds the browser steps. Revoke follows D33, downloads D35,
  messages D32. There is no Publish button (D9).

  @AC_SIMPL-13361_AC1 @AC_SIMPL-20530_AC1 @D33 @D9
  Scenario: Revoke a published schema after confirming
    Given the user "ga-admin" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the schema list page
    When the user clicks "Revoke" on the row of "A"
    Then a popup asks 'Do you want to revoke "{name of A}"?'
    When the user confirms
    Then the UI calls PATCH /schemas/{schemaName} with body {"status": "REVOKED"}
    And the list is refreshed and the row of "A" shows status "REVOKED"
    And a success message "Success" with the text "Schema status changed" is shown

  @D33
  Scenario: Cancel in the revoke popup does nothing
    Given the user "ga-admin" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the schema list page
    When the user clicks "Revoke" on the row of "A"
    And the user cancels the popup
    Then the popup is closed
    And the UI has not called PATCH /schemas/{schemaName}
    And the row of "A" shows status "PUBLISHED"

  @D33 @D9
  Scenario: Revoke shows only for published schemas and there is no Publish button
    Given the user "ga-admin" is logged in to the schema management UI
    And a revoked resource description schema "R" exists for the UI
    And the user is on the schema list page
    Then the row of "R" has no "Revoke" action
    And no row has a "Publish" action

  @D26 @D32 @negative
  Scenario Outline: A failed revoke shows the error detail and changes nothing
    Given the user "ga-admin" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And PATCH /schemas/{schemaName} answers <status> with a problem detail for the UI
    And the user is on the schema list page
    When the user revokes "A" and confirms
    Then an error notification shows the problem detail
    And the row of "A" shows status "PUBLISHED"

    @AC_SIMPL-13361_AC2
    Examples: forbidden
      | status |
      | 403    |

    @AC_SIMPL-13361_AC3
    Examples: bad request
      | status |
      | 400    |

    @AC_SIMPL-13361_AC4
    Examples: not found
      | status |
      | 404    |

    @AC_SIMPL-13361_AC5
    Examples: not acceptable
      | status |
      | 406    |

    # AC6: the UI side of an internal failure; the API side is a component test (D37).
    @AC_SIMPL-13361_AC6
    Examples: internal failure
      | status |
      | 500    |

  @AC_SIMPL-20067_AC1 @D35 @D16
  Scenario: Download the latest content of a schema
    Given the user "ga-viewer" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the schema list page
    When the user clicks "Download" in the actions of "A"
    Then the UI calls GET /schemas/{schemaName} with the schema type of "A"
    And a file "{name of A}.ttl" with the Turtle content is downloaded
    And a message 'Schema "{name of A}" has been downloaded successfully' is shown

  @D35 @D17
  Scenario: Download one version of a schema
    Given the user "ga-viewer" is logged in to the schema management UI
    And a resource description schema "A" with 2 versions exists for the UI
    And the user is on the details page of "A"
    When the user downloads version "1"
    Then the UI calls GET /schemas/{schemaName}/1 with the schema type of "A"
    And a file "{name of A}-1.ttl" is downloaded
    And a message 'Schema "{name of A}" version "1" downloaded successfully' is shown

  @AC_SIMPL-20067_AC2 @D35 @negative
  Scenario: A failed download shows the problem detail
    Given the user "ga-viewer" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And GET /schemas/{schemaName} answers 500 with a problem detail for the UI
    And the user is on the schema list page
    When the user clicks "Download" in the actions of "A"
    Then a "Download Error" message with the problem detail is shown
    And the user stays on the schema list page

  @AC_SIMPL-24172_AC1 @D22 @D32 @negative
  Scenario: A syntax error in a new schema is shown in the form
    Given the user "ga-admin" is logged in to the schema management UI
    When the user submits the create form with a new name, resource type "data" and a file with a syntax error
    Then the form shows at the top a message with "Syntax Error: "

  @AC_SIMPL-24172_AC2 @D22 @D32 @negative
  Scenario: A syntax error in a new version is shown in the form
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user submits a new version with a file with a syntax error
    Then the form shows at the top a message with "Syntax Error: "

  @AC_SIMPL-24172_AC3 @AC_SIMPL-24173_AC2 @AC_SIMPL-24174_AC3 @D32
  Scenario: A valid new schema shows no validation error
    Given the user "ga-admin" is logged in to the schema management UI
    When the user submits the create form with a new name, resource type "data" and a valid file
    Then no validation error is shown
    And the list page shows a success message

  @AC_SIMPL-24172_AC4 @AC_SIMPL-24174_AC4 @D32
  Scenario: A valid new version shows no validation error
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user submits a new version with a valid file
    Then no validation error is shown
    And the user is back on the details page of "A"

  @AC_SIMPL-24173_AC1 @D19 @D32 @negative
  Scenario: A missing default property is shown in the form
    Given the user "ga-admin" is logged in to the schema management UI
    When the user submits the create form with a new name, resource type "data" and a file without a default property
    Then the form shows at the top a message with "Default Properties Error: "

  @AC_SIMPL-24174_AC1 @D23 @D32 @negative @needs_internal_vocabulary
  Scenario: A semantic error in a new schema is shown with one line per issue
    Given the user "ga-admin" is logged in to the schema management UI
    When the user submits the create form with a new name, resource type "data" and a file with an unknown internal term
    Then the form shows at the top a message with "Semantic Validation Error: "
    And the form shows one line per validation issue

  @AC_SIMPL-24174_AC2 @D23 @D32 @negative @needs_internal_vocabulary
  Scenario: A semantic error in a new version is shown with one line per issue
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user submits a new version with a file with an unknown internal term
    Then the form shows at the top a message with "Semantic Validation Error: "
    And the form shows one line per validation issue
