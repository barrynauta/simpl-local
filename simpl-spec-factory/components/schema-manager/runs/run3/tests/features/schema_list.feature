Feature: List schemas (GET /schemas)
  The Governance Authority reads the paginated schema list: one item per schema, with
  filters on status, resource type and schema type (D30, D31, D48).

  @AC_SIMPL-13343_AC1 @AC_SIMPL-32258_AC1 @D30 @D31 @D27 @serial @BLG-col-paging
  Scenario: The list is paginated with page 1 and 20 items by default and has the schema fields
    Given a published resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I GET "/schemas"
    Then the response status is 200
    And the response content type is "application/json"
    And the response is a page with page 1 and page size 20
    And every listed schema has schemaType "RESOURCE"
    And the list item of "A" has the fields "name, title, description, resourceType, schemaType, version, changelog, status"
    And the list item of "A" has resourceType "Data"
    And the list item of "A" has a version that is a string

  @AC_SIMPL-13343_AC1 @D27 @D30
  Scenario: A schema admin reads the list too
    Given I am "ga-admin"
    When I GET "/schemas"
    Then the response status is 200
    And the response is a page with page 1 and page size 20

  @AC_SIMPL-13343_AC2 @AC_SIMPL-32258_AC3 @D48 @D6 @serial @BLG-col-filter
  Scenario: Filtering on status and resource type returns only matching schemas
    Given a published resource description schema "A" of resource type "Application"
    And I am "ga-viewer"
    When I GET "/schemas?status=PUBLISHED&resourceType=Application"
    Then the response status is 200
    And every listed schema has status "PUBLISHED"
    And every listed schema has resourceType "Application"
    And every listed schema has schemaType "RESOURCE"
    And "A" is in the schema list for "status=PUBLISHED&resourceType=Application"
    And "A" is not in the schema list for "status=REVOKED&resourceType=Application"

  @AC_SIMPL-13343_AC2 @D18 @serial
  Scenario: Filtering on status REVOKED lists a revoked schema
    Given a revoked resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I GET "/schemas?status=REVOKED"
    Then the response status is 200
    And every listed schema has status "REVOKED"
    And "A" is in the schema list for "status=REVOKED"

  @AC_SIMPL-32258_AC2 @AC_SIMPL-33537_AC3 @D30 @serial
  Scenario: Filtering on schema type SEARCH returns only federated search schemas, without resource type
    Given a published federated search schema "S"
    And I am "ga-viewer"
    When I GET "/schemas?schemaType=SEARCH"
    Then the response status is 200
    And the response is a page with page 1 and page size 20
    And every listed schema has schemaType "SEARCH"
    And no listed schema has a resourceType
    And "S" is in the schema list for "schemaType=SEARCH"
    And the list item of "S" has no resourceType

  @AC_SIMPL-32258_AC1 @D30 @serial
  Scenario: Without a schema type filter only resource description schemas are listed
    Given a published federated search schema "S"
    Then "S" is not in the schema list for ""
    And "S" is not in the schema list for "schemaType=RESOURCE"

  @AC_SIMPL-33537_AC3 @D4 @D48 @negative @BLG-err-problem @API-46
  Scenario: A resource type filter together with schema type SEARCH is rejected
    Given I am "ga-viewer"
    When I GET "/schemas?schemaType=SEARCH&resourceType=Data"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-13343_AC5 @AC_SIMPL-32258_AC6 @negative @BLG-err-problem @API-46 @API-44
  Scenario: An invalid status value is rejected with a problem
    Given I am "ga-viewer"
    When I GET "/schemas?status=INVALID_STATUS"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-13343_AC2 @D6 @D48 @negative @BLG-err-problem
  Scenario Outline: A resource type filter that breaks the pattern is rejected
    Given I am "ga-viewer"
    When I GET "/schemas?resourceType=<value>"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | value       |
      | data-schema |
      | data        |
      | Ab          |

  @D6 @D48
  Scenario: An unknown resource type that passes the pattern gives an empty list
    Given I am "ga-viewer"
    When I GET "/schemas?resourceType=Unknowntype9"
    Then the response status is 200
    And the response lists no schemas

  @D31 @negative @NFR-04 @BLG-col-paging
  Scenario Outline: A page or page size below 1 is rejected
    Given I am "ga-viewer"
    When I GET "/schemas?<query>"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | query      |
      | page=0     |
      | pageSize=0 |
      | page=-1    |

  @D31 @BLG-col-paging
  Scenario: A page beyond the last page is an empty list
    Given I am "ga-viewer"
    When I GET "/schemas?page=100000&pageSize=20"
    Then the response status is 200
    And the response lists no schemas

  @D31 @BLG-col-paging @serial
  Scenario: The last page has no next link
    Given a published resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I GET "/schemas?schemaType=RESOURCE&status=PUBLISHED&resourceType=Data&pageSize=20"
    Then the response status is 200
    And the response field "next" is null

  @D31 @BLG-col-sort @serial
  Scenario: The list is ordered by name ascending
    Given "Alpha" and "Zeta" get names that differ only in the alias
    And a published resource description schema "Zeta" of resource type "Data"
    And a resource description schema "Alpha" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas?pageSize=100"
    Then the response status is 200
    And "Alpha" is listed before "Zeta"

  @D30 @serial
  Scenario: The list shows one item per schema with the latest version and its changelog
    Given a published resource description schema "A" of resource type "Infrastructure"
    And "A" has 3 versions
    When I add a version to "A" with changelog "Fourth version of A"
    Then the response status is 201
    And the list item of "A" has version "4"
    And the list item of "A" has changelog "Fourth version of A"

  @AC_SIMPL-13343_AC3 @AC_SIMPL-32258_AC4 @D26 @negative @OWASP-08 @ARCH-32
  Scenario: Without a token the list is refused
    Given I send no token
    When I GET "/schemas"
    Then the response status is 401

  @AC_SIMPL-13343_AC3 @D26 @negative @OWASP-08
  Scenario: With a tampered token the list is refused
    Given I send a tampered token
    When I GET "/schemas"
    Then the response status is 401

  @AC_SIMPL-13343_AC4 @AC_SIMPL-32258_AC5 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario: Without a schema role the list is forbidden
    Given I am "ga-norole"
    When I GET "/schemas"
    Then the response status is 403

  @D27 @negative @OWASP-02
  Scenario: A participant without a schema role may not read the list at Tier 1
    Given I am "participant"
    When I GET "/schemas"
    Then the response status is 403

  @D44 @API-37 @negative
  Scenario: An Accept header the list cannot satisfy gets 406
    Given I am "ga-viewer"
    When I GET "/schemas" with header "Accept" set to "application/xml"
    Then the response status is 406

  @D44 @API-39
  Scenario: The list answer varies on Accept
    Given I am "ga-viewer"
    When I GET "/schemas"
    Then the response status is 200
    And the response has the header "Vary" containing "Accept"
