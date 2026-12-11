Feature: List of schemas (GET /schemas)
  The Governance Authority gets one item per schema with the metadata of its latest version.
  Without schemaType only resource description schemas are listed (D30, SIMPL-33537).

  @AC_SIMPL-13343_AC1 @AC_SIMPL-32258_AC1 @D30 @D31 @API-12 @API-36
  Scenario: The list is paginated with 20 items per page by default and shows the schema metadata
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the list of schemas
    Then the response status is 200
    And the response has a Content-Type header
    And the response Content-Type is "application/json"
    And the response has the paging fields
    And the paging fields are page 1 and page size 20
    And every listed schema has the schema type "RESOURCE"
    And every listed schema has the fields "name,title,description,resourceType,schemaType,version,changelog,status"
    And "A" is listed with its title, description, resource type and schema type
    And "A" is listed with the latest version "1"

  @AC_SIMPL-13343_AC1 @AC_SIMPL-32258_AC1 @D27
  Scenario: The schema admin role may list schemas too
    Given I am "ga-admin"
    When I request the list of schemas
    Then the response status is 200
    And the response has the paging fields

  @AC_SIMPL-32258_AC1 @D30 @D4 @serial
  Scenario: Without schemaType the list holds only resource description schemas
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I request the list of schemas
    Then the response status is 200
    And every listed schema has the schema type "RESOURCE"
    And the list of schemas with the query "" does not contain "S"
    And the list of schemas with the query "schemaType=SEARCH" contains "S"

  @AC_SIMPL-32258_AC2 @AC_SIMPL-33537_AC3 @D30 @serial
  Scenario: Filter by schemaType SEARCH lists federated search schemas only, without a resource type
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I request the list of schemas with the query "schemaType=SEARCH"
    Then the response status is 200
    And the response has the paging fields
    And the paging fields are page 1 and page size 20
    And every listed schema has the schema type "SEARCH"
    And no listed schema has a resource type
    And "S" is listed with its title, description, resource type and schema type

  @AC_SIMPL-13343_AC2 @AC_SIMPL-32258_AC3 @D6 @D30 @serial
  Scenario: Filters on status and resource type are combined with AND
    Given a resource description schema "P" of resource type "Application" that is PUBLISHED
    And a resource description schema "R" of resource type "Application"
    And I am "ga-viewer"
    When I request the list of schemas with the query "status=PUBLISHED&resourceType=Application"
    Then the response status is 200
    And every listed schema has the status "PUBLISHED"
    And every listed schema has the resource type "Application"
    And every listed schema has the schema type "RESOURCE"
    And the list of schemas with the query "status=PUBLISHED&resourceType=Application" contains "P"
    And the list of schemas with the query "status=PUBLISHED&resourceType=Application" does not contain "R"
    And the list of schemas with the query "status=REVOKED&resourceType=Application" contains "R"

  @AC_SIMPL-13343_AC2 @AC_SIMPL-32258_AC3 @D30 @serial
  Scenario: Filter by status REVOKED
    Given a resource description schema "R" of resource type "Infrastructure" that is REVOKED
    And I am "ga-viewer"
    When I request the list of schemas with the query "status=REVOKED"
    Then the response status is 200
    And every listed schema has the status "REVOKED"
    And the list of schemas with the query "status=REVOKED" contains "R"

  @AC_SIMPL-13343_AC5 @AC_SIMPL-32258_AC6 @negative @API-46
  Scenario: An invalid status filter is rejected
    Given I am "ga-viewer"
    When I request the list of schemas with the query "status=INVALID_STATUS"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-33537_AC3 @D4 @D48 @negative
  Scenario: A resource type filter together with schemaType SEARCH is rejected
    Given I am "ga-viewer"
    When I request the list of schemas with the query "schemaType=SEARCH&resourceType=Data"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @D6 @D48
  Scenario: An unknown resource type that matches the pattern gives an empty list
    Given I am "ga-viewer"
    When I request the list of schemas with the query "resourceType=Unknownresourcetype"
    Then the response status is 200
    And the list is empty

  @D6 @D48 @negative
  Scenario Outline: A resource type filter that breaks the pattern is rejected
    Given I am "ga-viewer"
    When I request the list of schemas with the query "resourceType=<value>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | value     |
      | data      |
      | Da        |
      | Data-Type |

  @negative @D44
  Scenario: An unknown schemaType filter is rejected
    Given I am "ga-viewer"
    When I request the list of schemas with the query "schemaType=OTHER"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @D31
  Scenario: The list is ordered by name
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the list of schemas with the query "pageSize=100"
    Then the response status is 200
    And the listed schemas are ordered by name

  @D31
  Scenario: The next link is set while more pages follow and null on the last page
    Given a resource description schema "A" of resource type "Data"
    And a resource description schema "B" of resource type "Data"
    And I am "ga-viewer"
    When I request the list of schemas with the query "pageSize=1&page=1"
    Then the response status is 200
    And the paging fields are page 1 and page size 1
    And the next link is not null
    When I request the last page of the list of schemas with the query "pageSize=1"
    Then the response status is 200
    And the next link is null

  @D31
  Scenario: A page beyond the last page gives an empty list
    Given I am "ga-viewer"
    When I request the list of schemas with the query "page=100000&pageSize=100"
    Then the response status is 200
    And the list is empty

  @D31 @negative
  Scenario Outline: Page and page size below 1 are rejected
    Given I am "ga-viewer"
    When I request the list of schemas with the query "<query>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | query      |
      | page=0     |
      | pageSize=0 |
      | page=-1    |
