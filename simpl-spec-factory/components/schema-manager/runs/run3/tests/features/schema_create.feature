Feature: Create a schema (POST /schemas)
  The Governance Authority creates a resource description schema or a federated search
  schema from flat multipart fields (D15). The first version is "1" (D3). The status is
  assigned per scope (D7, D8) and read with GET /schemas.

  @AC_SIMPL-13353_AC1 @AC_SIMPL-32802_AC1 @AC_SIMPL-20528_AC1 @AC_SIMPL-17066_AC1 @D3 @D15 @D5 @serial @API-36
  Scenario: Create a resource description schema without a schema type
    Given no resource description schema of resource type "Data" is published
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" without a schema type
    Then the response status is 201
    And the response content type is "application/json"
    And the response field "schemaName" is the string "{A}"
    And the response field "schemaVersion" is the string "1"
    And the Location header is the URI of version "1" of "A"
    And "A" has status "PUBLISHED"
    And the list item of "A" has schemaType "RESOURCE"
    And the latest content of "A" is version "1"

  @AC_SIMPL-32802_AC1 @AC_SIMPL-20686_AC1 @AC_SIMPL-32801_AC1 @D7 @D13 @serial
  Scenario: The first resource description schema of a resource type is published
    Given no resource description schema of resource type "Application" is published
    When I create the resource description schema "A" of resource type "Application"
    Then the response status is 201
    And "A" has status "PUBLISHED"
    And exactly one resource description schema of resource type "Application" is published and it is "A"

  @AC_SIMPL-20686_AC2 @AC_SIMPL-32801_AC2 @D7 @D13 @serial
  Scenario: A new schema of a resource type that has a published schema is stored as revoked
    Given a published resource description schema "Old" of resource type "Data"
    When I create the resource description schema "New" of resource type "Data"
    Then the response status is 201
    And "New" has status "REVOKED"
    And "Old" has status "PUBLISHED"

  @AC_SIMPL-20686_AC3 @AC_SIMPL-32801_AC3 @D7 @D13 @D53 @serial
  Scenario: A new schema is published when only revoked schemas of its resource type exist
    Given a revoked resource description schema "R1" of resource type "Infrastructure"
    And a revoked resource description schema "R2" of resource type "Infrastructure"
    When I create the resource description schema "New" of resource type "Infrastructure"
    Then the response status is 201
    And "New" has status "PUBLISHED"
    And "R1" has status "REVOKED"
    And "R2" has status "REVOKED"

  @D7 @serial
  Scenario: The status of a resource description schema depends only on its own resource type
    Given a published resource description schema "D" of resource type "Data"
    And no resource description schema of resource type "Application" is published
    When I create the resource description schema "A" of resource type "Application"
    Then the response status is 201
    And "A" has status "PUBLISHED"
    And "D" has status "PUBLISHED"

  @AC_SIMPL-13353_AC2 @AC_SIMPL-32802_AC4 @D4 @negative @BLG-err-problem @API-46
  Scenario: A resource description schema with an existing name is rejected and nothing changes
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I create the resource description schema "A" of resource type "Data"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And "A" still has 1 version
    And the latest content of "A" is version "1"

  @D4 @negative
  Scenario: The name of a schema cannot be reused for another resource type
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I create the resource description schema "A" of resource type "Application"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And "A" still has 1 version

  @D4 @D53 @negative @serial
  Scenario: The name of a revoked schema cannot be reused
    Given a revoked resource description schema "A" of resource type "Data"
    When I create the resource description schema "A" of resource type "Data"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And the resource type "Data" has no published resource description schema

  @AC_SIMPL-32802_AC2 @AC_SIMPL-31098_AC1 @AC_SIMPL-32801_AC4 @AC_SIMPL-33537_AC1 @AC_SIMPL-17066_AC4 @D8 @D13 @serial
  Scenario: Create the federated search schema when none is published
    Given no federated search schema is published
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    And the response field "schemaName" is the string "{S}"
    And the response field "schemaVersion" is the string "1"
    And the Location header is the URI of version "1" of "S"
    And "S" has status "PUBLISHED"
    And the list item of "S" has no resourceType
    And exactly one federated search schema is published and it is "S"

  @AC_SIMPL-32801_AC5 @AC_SIMPL-33537_AC5 @D8 @D53 @serial
  Scenario: A federated search schema is published when only revoked federated search schemas exist
    Given a revoked federated search schema "R1"
    And a revoked federated search schema "R2"
    When I create the federated search schema "S"
    Then the response status is 201
    And "S" has status "PUBLISHED"
    And "R1" has status "REVOKED"

  @AC_SIMPL-32802_AC6 @AC_SIMPL-31098_AC3 @AC_SIMPL-32801_AC6 @AC_SIMPL-33537_AC2 @D8 @negative @serial
  Scenario: A second federated search schema is rejected while one is published
    Given a published federated search schema "S"
    When I create the federated search schema "Other"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And the problem detail is "There exists already another published search schema."
    And "Other" was not created as a federated search schema
    And exactly one federated search schema is published and it is "S"

  @AC_SIMPL-32802_AC5 @D4 @D8 @negative @serial
  Scenario: A federated search schema with the name of an existing federated search schema is rejected
    Given a revoked federated search schema "S"
    When I create the federated search schema "S"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And "S" still has 1 version
    And "S" has status "REVOKED"

  @D4 @serial
  Scenario: The same name may exist once as resource description schema and once as federated search schema
    Given a revoked federated search schema "Both"
    And no resource description schema of resource type "Data" is published
    When I create the resource description schema "Both" of resource type "Data"
    Then the response status is 201
    And "Both" is in the schema list for "schemaType=RESOURCE&resourceType=Data"
    And "Both" is in the schema list for "schemaType=SEARCH"

  @AC_SIMPL-32802_AC3 @AC_SIMPL-33537_AC3 @D4 @D48 @negative @BLG-err-problem @serial
  Scenario: A federated search schema with a resource type is rejected and not created
    Given no federated search schema is published
    When I create the federated search schema "S" with resource type "Data"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "S" was not created as a federated search schema

  @D4 @negative @BLG-err-problem
  Scenario: A resource description schema without a resource type is rejected
    When I send POST /schemas with the fields
      | field       | value                  |
      | name        | {A}                    |
      | title       | Title                  |
      | description | Description            |
      | schemaType  | RESOURCE               |
      | schemaFile  | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" was not created

  @D6 @negative @BLG-err-problem
  Scenario: An unknown resource type is rejected on create
    When I send POST /schemas with the fields
      | field        | value                   |
      | name         | {A}                     |
      | title        | Title                   |
      | description  | Description             |
      | resourceType | Legalperson             |
      | schemaFile   | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" was not created

  @D6 @serial
  Scenario: A known resource type is matched case-insensitively and stored as sent
    Given no resource description schema of resource type "Infrastructure" is published
    When I send POST /schemas with the fields
      | field        | value                             |
      | name         | {A}                               |
      | title        | Title                             |
      | description  | Description                       |
      | resourceType | INFRASTRUCTURE                    |
      | schemaFile   | resource-valid.ttl Infrastructure |
    And "A" is revoked again after the scenario
    Then the response status is 201
    And "A" is in the schema list for "schemaType=RESOURCE&resourceType=INFRASTRUCTURE"
    And the list item of "A" has resourceType "INFRASTRUCTURE"

  @D15 @negative @BLG-err-problem @OWT-A05
  Scenario Outline: A missing required field is rejected and nothing is stored
    When I send POST /schemas with the fields
      | field        | value                   |
      | <f1>         | <v1>                    |
      | <f2>         | <v2>                    |
      | <f3>         | <v3>                    |
      | resourceType | Data                    |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" was not created
    And no listed schema has the title "Title of {A}"

    Examples: one required field missing each time
      | f1          | v1           | f2          | v2                      | f3          | v3                      |
      | title       | Title of {A} | description | Description             | schemaFile  | resource-valid.ttl Data |
      | name        | {A}          | description | Description             | schemaFile  | resource-valid.ttl Data |
      | name        | {A}          | title       | Title of {A}            | schemaFile  | resource-valid.ttl Data |
      | name        | {A}          | title       | Title of {A}            | description | Description             |

  @D15 @D5 @negative @BLG-err-problem @OWT-A05
  Scenario Outline: A name that breaks the pattern is rejected and nothing is stored
    When I send POST /schemas with the fields
      | field        | value                   |
      | name         | <name>                  |
      | title        | Title                   |
      | description  | Description             |
      | resourceType | Data                    |
      | schemaFile   | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And no schema named "<name>" is listed

    Examples:
      | name                                                              |
      | Ab                                                                |
      | lowerCaseName                                                     |
      | Has Space                                                         |
      | Infrastructure$chema                                              |
      | A1234567890123456789012345678901234567890123456789012345678901234 |

  @D3 @serial
  Scenario: A version sent by the client is ignored on create
    Given no resource description schema of resource type "Data" is published
    When I send POST /schemas with the fields
      | field        | value                   |
      | name         | {A}                     |
      | title        | Title                   |
      | description  | Description             |
      | resourceType | Data                    |
      | version      | 7                       |
      | schemaFile   | resource-valid.ttl Data |
    Then the response status is 201
    And the response field "schemaVersion" is the string "1"

  @D15 @negative @API-38 @BLG-err-problem
  Scenario: A body that is not multipart/form-data gets 415
    When I send POST /schemas as JSON instead of multipart
    Then the response is a problem with status 415
    And the problem type is "urn:problem-type:simpl:unsupportedMediaType"

  @D55 @negative @API-37
  Scenario: An Accept header the create cannot satisfy gets 406 and nothing is stored
    When I create the resource description schema "A" of resource type "Data" accepting "application/xml"
    Then the response status is 406
    And "A" was not created

  @D22 @D55 @negative @BLG-err-problem
  Scenario: A file that is not a .ttl file is rejected
    When I send POST /schemas with the fields
      | field        | value                                 |
      | name         | {A}                                   |
      | title        | Title                                 |
      | description  | Description                           |
      | resourceType | Data                                  |
      | schemaFile   | resource-valid.ttl Data as schema.txt |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Invalid file extension." or "Media type check error: "
    And "A" was not created

  @D55 @D4 @negative
  Scenario: A request that is both invalid and in conflict gets 409 without validation issues
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I create the resource description schema "A" of resource type "Data" from file "syntax-error.ttl"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And the problem has no validation issues

  @D55 @D22 @negative
  Scenario: The file extension is checked before the name conflict
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas with the fields
      | field        | value                                 |
      | name         | {A}                                   |
      | title        | Title                                 |
      | description  | Description                           |
      | resourceType | Data                                  |
      | schemaFile   | resource-valid.ttl Data as schema.txt |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D55 @D15 @negative
  Scenario: Missing required fields are reported before the name conflict
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas with the fields
      | field        | value                   |
      | name         | {A}                     |
      | resourceType | Data                    |
      | schemaFile   | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D55 @D8 @negative @serial
  Scenario: A federated search schema conflict is reported before the file validation
    Given a published federated search schema "S"
    When I create the federated search schema "Other" from file "syntax-error.ttl"
    Then the response is a problem with status 409
    And the problem detail is "There exists already another published search schema."
    And the problem has no validation issues

  @D54 @serial
  Scenario: Parallel creates of different names in one empty scope publish exactly one
    Given no resource description schema of resource type "Application" is published
    When I create 10 resource description schemas of resource type "Application" in parallel
    Then every answer is 201
    And exactly one of the parallel schemas is published and the others are revoked

  @D54 @negative @serial
  Scenario: Parallel creates of the same name give one 201 and conflicts for the rest
    When I create the resource description schema "Same" of resource type "Data" 8 times in parallel
    Then exactly one answer is 201 and the others are 409
    And "Same" still has 1 version

  @D54 @D8 @negative @serial
  Scenario: Parallel creates of federated search schemas publish exactly one
    Given no federated search schema is published
    When I create 8 federated search schemas in parallel
    Then exactly one answer is 201 and the others are 409
    And the federated search schema that got 201 is the only published one
