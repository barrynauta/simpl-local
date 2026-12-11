Feature: Version history of a schema (GET /schemas/{schemaName}/versions)

  @AC_SIMPL-13345_AC1 @AC_SIMPL-32786_AC1 @D30 @D11 @D3
  Scenario: The versions of a resource description schema are listed with their metadata
    Given a resource description schema "A" of resource type "Data"
    And "A" has a new version
    And I am "ga-viewer"
    When I request the versions of "A"
    Then the response status is 200
    And the response Content-Type is "application/json"
    And the response has the paging fields
    And the paging fields are page 1 and page size 20
    And the listed versions are "1,2"
    And every listed version has the fields "name,graphName,version,changelog,created,schemaType"
    And every listed version has the name of "A" and the schema type "RESOURCE"
    And no listed version has the field "status"

  @AC_SIMPL-32786_AC1 @D4
  Scenario: Without schemaType the versions of the resource description schema are listed
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query ""
    Then the response status is 200
    And every listed version has the name of "A" and the schema type "RESOURCE"

  @AC_SIMPL-32786_AC2 @AC_SIMPL-33537_AC4 @D4 @serial
  Scenario: The versions of a federated search schema are listed with schemaType SEARCH
    Given a federated search schema "S" that is PUBLISHED
    And "S" has a new version
    And I am "ga-viewer"
    When I request the versions of "S" with the query "schemaType=SEARCH"
    Then the response status is 200
    And the listed versions are "1,2"
    And every listed version has the name of "S" and the schema type "SEARCH"

  @AC_SIMPL-33537_AC4 @D4 @serial @negative
  Scenario: A federated search schema is not found when its versions are asked as RESOURCE
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I request the versions of "S" with the query "schemaType=RESOURCE"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @D4 @D48 @negative
  Scenario: A resource type filter that differs from the schema's gives 404
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query "resourceType=Application"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @D4
  Scenario: A resource type filter that matches the schema's lists the versions
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query "resourceType=Data"
    Then the response status is 200
    And the listed versions are "1"

  @D48 @serial @negative
  Scenario: Any resource type filter on a federated search schema gives 404
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I request the versions of "S" with the query "schemaType=SEARCH&resourceType=Data"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @D6 @D48 @negative
  Scenario: An unknown resource type that matches the pattern gives 404
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query "resourceType=Unknownresourcetype"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @AC_SIMPL-13345_AC2 @AC_SIMPL-32786_AC3 @negative
  Scenario Outline: A schema name with illegal characters is rejected
    Given I am "ga-viewer"
    When I send "GET" to "/schemas/<name>/versions"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | name                    |
      | Infrastructure$chema!   |
      | infrastructureSchema    |
      | Ab                      |
      | Infrastructure_Schema   |

  @AC_SIMPL-13345_AC3 @AC_SIMPL-32786_AC4 @D47 @negative
  Scenario: The versions of an unknown schema give 404
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "U"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @D31 @negative
  Scenario: A page of versions beyond the last page gives 404
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query "page=2&pageSize=20"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @D31 @negative
  Scenario Outline: Page and page size below 1 are rejected on the versions list
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the versions of "A" with the query "<query>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | query      |
      | page=0     |
      | pageSize=0 |

  @D31
  Scenario: The next link of the versions list is set while more pages follow and null on the last page
    Given a resource description schema "A" of resource type "Data"
    And "A" has a new version
    And I am "ga-viewer"
    When I request the versions of "A" with the query "page=1&pageSize=1"
    Then the response status is 200
    And the next link is not null
    When I request the versions of "A" with the query "page=2&pageSize=1"
    Then the response status is 200
    And the next link is null

  @D31 @slow
  Scenario: Versions are ordered by the version URI as text, so version 10 comes before version 2
    Given a resource description schema "A" of resource type "Data"
    And "A" has 10 new versions
    And I am "ga-viewer"
    When I request the versions of "A" with the query "pageSize=20"
    Then the response status is 200
    And the listed versions are "1,2,3,4,5,6,7,8,9,10,11"
    And version "10" is listed before version "2"
