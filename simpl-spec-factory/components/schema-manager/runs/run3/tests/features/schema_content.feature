Feature: Read the content of a schema
  GET /schemas/{schemaName} returns the Turtle of the latest version (D16);
  GET /schemas/{schemaName}/{version} returns one version (D17). Content is compared as
  RDF graphs (D21). Revoked schemas stay readable (D18).

  @AC_SIMPL-13347_AC1 @AC_SIMPL-32788_AC1 @D16 @D21 @D15 @D27 @serial
  Scenario: The latest content of a resource description schema without a schema type
    Given a published resource description schema "A" of resource type "Application"
    And "A" has 3 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}"
    Then the response status is 200
    And the response content type is "text/turtle"
    And the Location header is the URI of version "3" of "A"
    And the response body is Turtle isomorphic to version "3" of "A"

  @AC_SIMPL-32788_AC2 @D16 @D21 @serial
  Scenario: The latest content of a resource description schema with schema type RESOURCE
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 2 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}?schemaType=RESOURCE"
    Then the response body is Turtle isomorphic to version "2" of "A"
    And the Location header is the URI of version "2" of "A"

  @AC_SIMPL-32788_AC3 @AC_SIMPL-33537_AC4 @D16 @D21 @serial
  Scenario: The latest content of a federated search schema
    Given a published federated search schema "S"
    And "S" has 2 versions
    And I am "ga-viewer"
    When I GET "/schemas/{S}?schemaType=SEARCH"
    Then the response body is Turtle isomorphic to version "2" of "S"
    And the Location header is the URI of version "2" of "S"

  @D16 @D4
  Scenario: The resource type is not a parameter of the latest content read
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}?resourceType=Application"
    Then the response body is Turtle isomorphic to version "1" of "A"

  @AC_SIMPL-13347_AC2 @AC_SIMPL-32788_AC4 @D16 @D47 @negative
  Scenario: The latest content of a schema that does not exist is not found
    Given I am "ga-viewer"
    When I GET "/schemas/{NonExistentSchema}"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"

  @D16 @D4 @D47 @negative
  Scenario: A resource description schema is not found as federated search schema
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}?schemaType=SEARCH"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:iana:notFound"

  @D16 @D26 @negative
  Scenario: The latest content is not public
    Given I send no token
    When I GET "/schemas/{A}"
    Then the response status is 401

  @AC_SIMPL-13364_AC3 @AC_SIMPL-32798_AC3 @D17 @D21 @D15 @serial
  Scenario: The content of one version without schema type and resource type
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 3 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}/2"
    Then the response status is 200
    And the response content type is "text/turtle"
    And the response body is Turtle isomorphic to version "2" of "A"
    And the Location header is the URI of version "2" of "A"

  @AC_SIMPL-32798_AC4 @AC_SIMPL-33537_AC4 @D17 @D21 @serial
  Scenario: The content of one version of a federated search schema
    Given a published federated search schema "S"
    And "S" has 2 versions
    And I am "ga-viewer"
    When I GET "/schemas/{S}/1?schemaType=SEARCH"
    Then the response body is Turtle isomorphic to version "1" of "S"
    And the Location header is the URI of version "1" of "S"

  @AC_SIMPL-32798_AC4 @D17 @D4
  Scenario: The content of one version with schema type RESOURCE and a resource type that is ignored
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/1?schemaType=RESOURCE&resourceType=Infrastructure"
    Then the response body is Turtle isomorphic to version "1" of "A"

  @AC_SIMPL-13364_AC1 @AC_SIMPL-32798_AC1 @D17 @D48 @D47 @negative
  Scenario Outline: A version that does not exist is not found, whatever its form
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/<version>"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"
    And the problem detail is "Schema version '<version>' not found for schema '{A}'"

    Examples:
      | version |
      | 7       |
      | 9.9.9   |
      | 1.0.0   |
      | abc     |

  @AC_SIMPL-13364_AC2 @AC_SIMPL-32798_AC2 @D17 @D47 @negative
  Scenario: A version of a schema that does not exist is not found
    Given I am "ga-viewer"
    When I GET "/schemas/{NeverCreated}/1"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:iana:notFound"
    And the problem title is "Not Found"
    And the problem detail is "Schema with name '{NeverCreated}' was not found"

  @D17 @D4 @negative @serial
  Scenario: A version of a federated search schema is not found as resource description schema
    Given a published federated search schema "S"
    And I am "ga-viewer"
    When I GET "/schemas/{S}/1"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:iana:notFound"

  @D48 @negative @BLG-err-problem
  Scenario: A schema name that breaks the pattern is rejected before the lookup
    Given I am "ga-viewer"
    When I GET "/schemas/Bad$Name!/1"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D44 @API-37 @negative
  Scenario: An Accept header the version read cannot satisfy gets 406
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/1" with header "Accept" set to "application/pdf"
    Then the response status is 406

  # ---------------------------------------------------------------- retention (D18)

  @AC_SIMPL-14354_AC1 @D18 @serial
  Scenario: A revoked resource description schema stays readable through the four reads
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 2 versions
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And "A" is in the schema list for "status=REVOKED&resourceType=Data"
    When I GET "/schemas/{A}/versions"
    Then the listed versions are "1,2" with schema type "RESOURCE"
    When I GET "/schemas/{A}"
    Then the response body is Turtle isomorphic to version "2" of "A"
    When I GET "/schemas/{A}/1"
    Then the response body is Turtle isomorphic to version "1" of "A"

  @AC_SIMPL-33537_AC5 @D18 @serial
  Scenario: A revoked federated search schema stays readable
    Given a revoked federated search schema "S"
    And I am "ga-viewer"
    When I GET "/schemas/{S}?schemaType=SEARCH"
    Then the response body is Turtle isomorphic to version "1" of "S"
    And "S" is in the schema list for "schemaType=SEARCH&status=REVOKED"
