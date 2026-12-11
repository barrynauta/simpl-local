Feature: Create a schema (POST /schemas)
  Flat multipart fields schemaFile, name, title, description, resourceType, schemaType (D15).
  The first version is "1" (D3). The Location header is the URI of the created version (D15).

  @AC_SIMPL-13353_AC1 @AC_SIMPL-32802_AC1 @AC_SIMPL-20528_AC1 @AC_SIMPL-14703_AC1 @AC_SIMPL-26105_AC1 @AC_SIMPL-17066_AC1 @AC_SIMPL-17066_AC4 @D3 @D15 @D21 @D9 @API-12
  Scenario: A valid resource description schema is created with version 1
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the response Content-Type is "application/json"
    And the response field "schemaName" is "[A]"
    And the response field "schemaVersion" is "1"
    And the response field "validationWarnings" is a list
    And the Location header is the URI of version "1" of "A"
    And "A" has 1 versions
    And "A" is listed with its title, description, resource type and schema type
    When I request version "1" of "A"
    Then the response status is 200
    And the response body is the schema definition of version "1" of "A"

  @AC_SIMPL-32802_AC1 @D15
  Scenario: schemaType RESOURCE may be sent explicitly
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Infrastructure" with schemaType "RESOURCE"
    Then the response status is 201
    And the response field "schemaVersion" is "1"
    And "A" is listed with its title, description, resource type and schema type

  @D3
  Scenario: A version sent by the client is ignored
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value         |
      | name         | [A]           |
      | title        | Title         |
      | description  | Description   |
      | resourceType | Data          |
      | version      | 7             |
      | schemaFile   | file:data.ttl |
    Then the response status is 201
    And the response field "schemaVersion" is "1"
    And the Location header is the URI of version "1" of "A"

  @AC_SIMPL-32802_AC2 @AC_SIMPL-31098_AC1 @AC_SIMPL-33537_AC1 @D8 @D20 @serial
  Scenario: A federated search schema is created and published when none is published
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    And the response field "schemaName" is "[S]"
    And the response field "schemaVersion" is "1"
    And the Location header is the URI of version "1" of "S"
    And "S" has the status "PUBLISHED"
    And "S" is listed with its title, description, resource type and schema type

  @AC_SIMPL-32802_AC3 @D4 @D48 @serial @negative
  Scenario: A federated search schema with a resource type is rejected and nothing is stored
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S" with the resource type "Data"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "S" was stored

  @AC_SIMPL-13353_AC2 @AC_SIMPL-32802_AC4 @D4 @negative
  Scenario: A resource description schema with an existing name is rejected and nothing is stored
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create the schema "A" again
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And "A" has 1 versions

  @D4 @negative @serial
  Scenario: The name of a revoked resource description schema cannot be reused
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And I am "ga-admin"
    When I create the schema "A" again
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And "A" has 1 versions

  @D4 @negative
  Scenario: The same name cannot be used for another resource type
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create the resource description schema "A" again with the resource type "Application"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And "A" has 1 versions

  @AC_SIMPL-32802_AC5 @D4 @D8 @serial @negative
  Scenario: A federated search schema with an existing name is rejected
    Given a federated search schema "S" that is REVOKED
    And I am "ga-admin"
    When I create the schema "S" again
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And "S" has 1 versions

  @D4 @serial
  Scenario: The same name may exist once as resource description schema and once as federated search schema
    Given a resource description schema "A" of resource type "Data"
    And no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S" with the name of "A"
    Then the response status is 201
    And "S" has 1 versions
    And "A" has 1 versions

  @AC_SIMPL-32802_AC6 @AC_SIMPL-31098_AC3 @AC_SIMPL-33537_AC2 @D8 @serial @negative
  Scenario: A second federated search schema is rejected while one is published
    Given a federated search schema "S" that is PUBLISHED
    And a fresh name "T" for a federated search schema
    And I am "ga-admin"
    When I create the federated search schema "T"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem detail is "There exists already another published search schema."
    And no schema "T" was stored
    And "S" has the status "PUBLISHED"

  @AC_SIMPL-13353_AC3 @AC_SIMPL-32802_AC7 @AC_SIMPL-14703_AC3 @AC_SIMPL-14795_AC1 @D22 @negative
  Scenario: A schema definition with syntax errors is rejected and nothing is stored
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "syntax_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And no schema "A" was stored

  @D4 @negative
  Scenario: A resource description schema without a resource type is rejected
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field       | value         |
      | name        | [A]           |
      | title       | Title         |
      | description | Description   |
      | schemaFile  | file:data.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "A" was stored

  @D6 @D48 @negative
  Scenario: An unknown resource type is rejected on create
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value              |
      | name         | [A]                |
      | title        | Title              |
      | description  | Description        |
      | resourceType | Unknownresourcetype |
      | schemaFile   | file:data.ttl      |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "A" was stored

  @D15 @negative
  Scenario Outline: A missing required field is rejected
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value         |
      | <f1>         | <v1>          |
      | <f2>         | <v2>          |
      | <f3>         | <v3>          |
      | resourceType | Data          |
      | <f4>         | <v4>          |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "A" was stored

    Examples: name missing (the fresh name is not sent, so nothing can be stored under it)
      | f1    | v1    | f2          | v2          | f3 | v3 | f4         | v4            |
      | title | Title | description | Description | -  | -  | schemaFile | file:data.ttl |

    Examples: other fields missing
      | f1   | v1  | f2          | v2          | f3         | v3            | f4      | v4      |
      | name | [A] | description | Description | schemaFile | file:data.ttl | -       | -       |
      | name | [A] | title       | Title       | schemaFile | file:data.ttl | -       | -       |
      | name | [A] | title       | Title       | description | Description  | -       | -       |

  @D15 @negative
  Scenario Outline: A name that breaks the pattern is rejected
    Given I am "ga-admin"
    When I create a schema with these fields
      | field        | value         |
      | name         | <name>        |
      | title        | Title         |
      | description  | Description   |
      | resourceType | Data          |
      | schemaFile   | file:data.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | name                                                              |
      | lowercaseName                                                     |
      | Ab                                                                |
      | Data Asset                                                        |
      | Data-Asset                                                        |
      | Abcdefghijabcdefghijabcdefghijabcdefghijabcdefghijabcdefghijabcde |

  @D15 @D6 @negative
  Scenario Outline: A resource type that breaks the pattern is rejected
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value         |
      | name         | [A]           |
      | title        | Title         |
      | description  | Description   |
      | resourceType | <rt>          |
      | schemaFile   | file:data.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "A" was stored

    Examples:
      | rt   |
      | data |
      | DA   |
      | Da-t |

  @D15 @API-38 @negative
  Scenario: A body that is not multipart/form-data gets 415
    Given I am "ga-admin"
    When I send "POST" to "/schemas" with the content type "application/json" and this body
      """
      {"name": "JsonBodySchema", "title": "T", "description": "D", "resourceType": "Data"}
      """
    Then the response is a problem with status 415 and type "urn:problem-type:simpl:unsupportedMediaType"

  @D6 @D7 @serial
  Scenario: A resource type is matched case-insensitively and stored as sent
    Given no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "DATA"
    Then the response status is 201
    And "A" has the status "PUBLISHED"
    And "A" is listed with its title, description, resource type and schema type
    When I create the resource description schema "B" of resource type "Data"
    Then the response status is 201
    And "B" has the status "REVOKED"

  @D8 @D15 @negative @serial
  Scenario Outline: A federated search schema without <missing> is rejected
    Given no federated search schema is PUBLISHED
    And a fresh name "S" for a federated search schema
    And I am "ga-admin"
    When I create a schema with these fields
      | field      | value            |
      | name       | [S]              |
      | <f1>       | <v1>             |
      | schemaType | SEARCH           |
      | schemaFile | file:search.ttl  |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "S" was stored

    Examples:
      | missing     | f1          | v1          |
      | title       | description | Description |
      | description | title       | Title       |
