Feature: Schema definition of the latest version and of a given version
  GET /schemas/{schemaName} returns the latest version (D16); GET /schemas/{schemaName}/{version}
  returns one version (D17). Both return Turtle isomorphic to the upload (D21) and a Location header.

  @AC_SIMPL-13347_AC1 @AC_SIMPL-32788_AC1 @D16 @D21 @D15
  Scenario: The latest content of a resource description schema, schemaType left out
    Given a resource description schema "A" of resource type "Data"
    And "A" has 2 new versions
    And I am "ga-viewer"
    When I request the latest content of "A"
    Then the response status is 200
    And the response Content-Type is "text/turtle"
    And the Location header is the URI of version "3" of "A"
    And the response body is the schema definition of version "3" of "A"

  @AC_SIMPL-32788_AC2 @D16
  Scenario: The latest content of a resource description schema with schemaType RESOURCE
    Given a resource description schema "A" of resource type "Application"
    And "A" has a new version
    And I am "ga-viewer"
    When I request the latest content of "A" with the query "schemaType=RESOURCE"
    Then the response status is 200
    And the response Content-Type is "text/turtle"
    And the Location header is the URI of version "2" of "A"
    And the response body is the schema definition of version "2" of "A"

  @AC_SIMPL-32788_AC3 @AC_SIMPL-33537_AC4 @D16 @serial
  Scenario: The latest content of a federated search schema with schemaType SEARCH
    Given a federated search schema "S" that is PUBLISHED
    And "S" has a new version
    And I am "ga-viewer"
    When I request the latest content of "S" with the query "schemaType=SEARCH"
    Then the response status is 200
    And the response Content-Type is "text/turtle"
    And the Location header is the URI of version "2" of "S"
    And the response body is the schema definition of version "2" of "S"

  @D16 @D4
  Scenario: The latest content ignores a resource type parameter
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the latest content of "A" with the query "resourceType=Application"
    Then the response status is 200
    And the response body is the schema definition of version "1" of "A"

  @AC_SIMPL-13347_AC2 @AC_SIMPL-32788_AC4 @D16 @D47 @negative
  Scenario: The latest content of an unknown schema gives 404
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-viewer"
    When I request the latest content of "U"
    Then the response is a problem with status 404 and type "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"

  @AC_SIMPL-33537_AC4 @D4 @D16 @negative
  Scenario: The latest content of a resource description schema asked as SEARCH gives 404
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request the latest content of "A" with the query "schemaType=SEARCH"
    Then the response is a problem with status 404 and type "urn:problem-type:iana:notFound"

  @AC_SIMPL-13364_AC3 @AC_SIMPL-32798_AC3 @D17 @D21 @D15
  Scenario: The content of a given version, schemaType left out
    Given a resource description schema "A" of resource type "Data"
    And "A" has a new version
    And I am "ga-viewer"
    When I request version "1" of "A"
    Then the response status is 200
    And the response Content-Type is "text/turtle"
    And the Location header is the URI of version "1" of "A"
    And the response body is the schema definition of version "1" of "A"

  @AC_SIMPL-32798_AC4 @AC_SIMPL-33537_AC4 @D17 @serial
  Scenario Outline: The content of a given version with schemaType <type>
    Given <setup>
    And "X" has a new version
    And I am "ga-viewer"
    When I request version "2" of "X" with the query "schemaType=<type>"
    Then the response status is 200
    And the response Content-Type is "text/turtle"
    And the Location header is the URI of version "2" of "X"
    And the response body is the schema definition of version "2" of "X"

    Examples:
      | type     | setup                                                               |
      | RESOURCE | a resource description schema "X" of resource type "Infrastructure" |
      | SEARCH   | a federated search schema "X" that is PUBLISHED                     |

  @D17 @D4
  Scenario: The content of a given version ignores a resource type parameter
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request version "1" of "A" with the query "resourceType=Infrastructure"
    Then the response status is 200
    And the response body is the schema definition of version "1" of "A"

  @AC_SIMPL-13364_AC1 @AC_SIMPL-32798_AC1 @D17 @D47 @D48 @negative
  Scenario Outline: A version that does not exist gives 404 with the version-not-found detail
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I request version "<version>" of "A"
    Then the response is a problem with status 404 and type "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"
    And the problem detail is "Schema version '<version>' not found for schema '[A]'"

    Examples:
      | version |
      | 9.9.9   |
      | 7       |
      | abc     |
      | 1.0.0   |

  @AC_SIMPL-13364_AC2 @AC_SIMPL-32798_AC2 @D17 @D47 @negative
  Scenario: A version of a schema that does not exist gives 404 with the schema-not-found detail
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-viewer"
    When I request version "1" of "U"
    Then the response is a problem with status 404 and type "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"
    And the problem detail is "Schema with name '[U]' was not found"

  @D4 @D17 @serial @negative
  Scenario: A version of a federated search schema asked as RESOURCE gives 404
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I request version "1" of "S" with the query "schemaType=RESOURCE"
    Then the response is a problem with status 404 and type "urn:problem-type:iana:notFound"

  @D48 @negative
  Scenario: The schema name pattern is checked before the lookup
    Given I am "ga-viewer"
    When I send "GET" to "/schemas/bad_name/abc"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @D48 @negative
  Scenario: The latest content of a schema name that breaks the pattern is rejected
    # D16 names only 200 and 404 for this operation; D48's pattern-first order is stated for the
    # version read. Either refusal is accepted; nothing is returned as content.
    Given I am "ga-viewer"
    When I send "GET" to "/schemas/bad_name"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest", or status 404 and type "urn:problem-type:iana:notFound"
