Feature: New version of a schema (POST /schemas/{schemaName}/versions)
  Flat multipart fields schemaFile and changelog (required), schemaType and resourceType (optional, D14).
  The version is the highest existing version plus 1 (D3). Status belongs to the schema (D11).

  @AC_SIMPL-32807_AC1 @AC_SIMPL-13357_AC1 @AC_SIMPL-20534_AC1 @AC_SIMPL-14703_AC2 @AC_SIMPL-26105_AC2 @AC_SIMPL-17066_AC2 @D3 @D11 @D14 @D15 @serial
  Scenario: A new version of a published resource description schema, schemaType left out
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "A" without a schemaType
    Then the response status is 201
    And the response Content-Type is "application/json"
    And the response field "name" is "[A]"
    And the response field "version" is "2"
    And the response field "status" is "PUBLISHED"
    And the response field "schemaType" is "RESOURCE"
    And the response field "resourceType" is "Data"
    And the response field "title" is the title of "A"
    And the response field "description" is the description of "A"
    And the response field "changelog" is the changelog sent for version "2" of "A"
    And the response field "validationWarnings" is a list
    And the Location header is the URI of version "2" of "A"
    And "A" has 2 versions
    And "A" has the status "PUBLISHED"
    And "A" is listed with the latest version "2"
    When I request version "2" of "A"
    Then the response status is 200
    And the response body is the schema definition of version "2" of "A"

  @AC_SIMPL-32807_AC2 @D14 @serial
  Scenario: A new version of a published resource description schema with schemaType RESOURCE
    Given a resource description schema "A" of resource type "Application" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "A" with schemaType "RESOURCE"
    Then the response status is 201
    And the response field "version" is "2"
    And the response field "status" is "PUBLISHED"
    And the Location header is the URI of version "2" of "A"

  @AC_SIMPL-32807_AC3 @AC_SIMPL-33537_AC1 @D14 @D11 @serial
  Scenario: A new version of the published federated search schema
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S" with schemaType "SEARCH"
    Then the response status is 201
    And the response field "version" is "2"
    And the response field "status" is "PUBLISHED"
    And the response field "schemaType" is "SEARCH"
    And the Location header is the URI of version "2" of "S"
    And "S" has 2 versions
    And "S" has the status "PUBLISHED"

  @AC_SIMPL-20534_AC1 @D3
  Scenario: Versions count up by one from the highest version
    Given a resource description schema "A" of resource type "Infrastructure"
    And "A" has 2 new versions
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And the response field "version" is "4"
    And "A" has 4 versions

  @D3
  Scenario: A version sent by the client is ignored on a new version
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field      | value         |
      | changelog  | Second        |
      | version    | 99            |
      | schemaFile | file:data.ttl |
    Then the response status is 201
    And the response field "version" is "2"

  @D14 @D30
  Scenario: Title and description never change through a new version
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field       | value             |
      | changelog   | Second            |
      | title       | Another title     |
      | description | Another text      |
      | schemaFile  | file:data.ttl     |
    Then the response status is 201
    And the response field "title" is the title of "A"
    And the response field "description" is the description of "A"
    And "A" is listed with its title, description, resource type and schema type

  @D14
  Scenario: The resource type sent with a new version of a resource description schema is ignored
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field        | value         |
      | changelog    | Second        |
      | resourceType | Application   |
      | schemaFile   | file:data.ttl |
    Then the response status is 201
    And the response field "resourceType" is "Data"

  @AC_SIMPL-13357_AC2 @AC_SIMPL-32807_AC4 @D14 @D47 @negative
  Scenario: A new version of an unknown resource description schema gives 404
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a new version of the schema named "[U]" with these fields
      | field      | value         |
      | changelog  | Second        |
      | schemaFile | file:data.ttl |
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"
    And no schema "U" was stored

  @AC_SIMPL-32807_AC5 @D14 @D47 @negative
  Scenario: A new version of an unknown federated search schema gives 404
    Given a fresh name "U" for a federated search schema
    And I am "ga-admin"
    When I create a new version of the schema named "[U]" with these fields
      | field      | value           |
      | changelog  | Second          |
      | schemaType | SEARCH          |
      | schemaFile | file:search.ttl |
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And no schema "U" was stored

  @AC_SIMPL-32807_AC6 @D4 @D14 @negative
  Scenario: A SEARCH version for a name that exists only as resource description schema gives 404
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field      | value           |
      | changelog  | Second          |
      | schemaType | SEARCH          |
      | schemaFile | file:search.ttl |
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And "A" has 1 versions

  @AC_SIMPL-32807_AC6 @D4 @D14 @serial @negative
  Scenario: A RESOURCE version for a name that exists only as federated search schema gives 404
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S" with these fields
      | field      | value         |
      | changelog  | Second        |
      | schemaFile | file:data.ttl |
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And "S" has 1 versions

  @AC_SIMPL-32807_AC7 @AC_SIMPL-13357_AC4 @AC_SIMPL-14703_AC4 @D22 @negative
  Scenario: A new version with an invalid schema definition is rejected and nothing is stored
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" from the file "syntax_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And "A" has 1 versions
    And "A" is listed with the latest version "1"

  @AC_SIMPL-32807_AC8 @D14 @negative
  Scenario: A new version without a changelog is rejected
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field      | value         |
      | schemaFile | file:data.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "A" has 1 versions

  @D14 @negative
  Scenario: A new version without a schema definition is rejected
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field     | value  |
      | changelog | Second |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "A" has 1 versions

  @D14 @D19 @negative
  Scenario: A new version must declare the resource type of the stored schema
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" from the file "application.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And "A" has 1 versions

  @D4 @D14 @D48 @serial @negative
  Scenario: A new version of a federated search schema with a resource type is rejected
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S" with these fields
      | field        | value           |
      | changelog    | Second          |
      | schemaType   | SEARCH          |
      | resourceType | Data            |
      | schemaFile   | file:search.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "S" has 1 versions

  @D14 @API-38 @negative
  Scenario: A new-version body that is not multipart/form-data gets 415
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I send "POST" to "/schemas/[A]/versions" with the content type "application/json" and this body
      """
      {"changelog": "Second"}
      """
    Then the response is a problem with status 415 and type "urn:problem-type:simpl:unsupportedMediaType"
    And "A" has 1 versions

  @D15 @negative
  Scenario: A new version for a schema name that breaks the pattern is rejected
    Given I am "ga-admin"
    When I create a new version of the schema named "bad-name" with these fields
      | field      | value         |
      | changelog  | Second        |
      | schemaFile | file:data.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
