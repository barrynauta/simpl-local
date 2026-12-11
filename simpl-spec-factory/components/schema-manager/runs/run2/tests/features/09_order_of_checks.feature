Feature: Order of checks on schema writes (D55)
  (1) token and role, (2) media type 415 and Accept 406, (3) request parameters 400,
  (4) resource type rules, .ttl upload, conflicts and not found, (5) syntax, semantics, SHACL,
  (6) the atomic store step. A request that is both invalid and in conflict gets 409 without issues.

  @D55 @D4 @negative
  Scenario: A create with an existing name and a broken file gets 409 and no validation issues
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create the schema "A" again from the file "syntax_error.ttl"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem has no issues

  @D55 @D4 @negative
  Scenario: A create with an existing name and a file that is not .ttl gets 400 for the upload
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value                       |
      | name         | [A]                         |
      | title        | Title                       |
      | description  | Description                 |
      | resourceType | Data                        |
      | schemaFile   | file:data.ttl as schema.txt |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "A" has 1 versions

  @D55 @D8 @serial @negative
  Scenario: A second federated search schema with a broken file gets 409 and no validation issues
    Given a federated search schema "S" that is PUBLISHED
    And a fresh name "T" for a federated search schema
    And I am "ga-admin"
    When I create the federated search schema "T" from the file "syntax_error.ttl"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem has no issues
    And no schema "T" was stored

  @D55 @D4 @negative
  Scenario: A federated search schema with a resource type and a broken file gets 400 for the resource type
    Given a fresh name "S" for a federated search schema
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value                 |
      | name         | [S]                   |
      | title        | Title                 |
      | description  | Description           |
      | schemaType   | SEARCH                |
      | resourceType | Data                  |
      | schemaFile   | file:syntax_error.ttl |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail does not start with "Syntax Error: "
    And no schema "S" was stored

  @D55 @D14 @negative
  Scenario: A new version of an unknown schema with a broken file gets 404
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a new version of the schema named "[U]" with these fields
      | field      | value                 |
      | changelog  | Second                |
      | schemaFile | file:syntax_error.ttl |
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @D55 @D12 @serial @negative
  Scenario: A new version of a revoked federated search schema with a broken file gets 409 while another is PUBLISHED
    Given a federated search schema "S" that is REVOKED
    And a federated search schema "Other" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S" from the file "syntax_error.ttl"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem has no issues
    And "S" has 1 versions

  @D55 @API-37 @negative
  Scenario: A create with missing fields and an Accept header the API cannot satisfy gets 406
    Given I am "ga-admin"
    When I create a schema with the header "Accept" set to "application/xml" and these fields
      | field       | value |
      | title       | Title |
    Then the response status is 406

  @D55 @API-37 @negative
  Scenario: A valid create with an Accept header the API cannot satisfy gets 406 and stores nothing
    Given I am "ga-admin"
    When I create a valid resource description schema "A" of resource type "Data" with the header "Accept" set to "application/xml"
    Then the response status is 406
    And no schema "A" was stored

  @D55 @OWASP-02 @negative
  Scenario: The role is checked before anything else
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I create the schema "A" again from the file "syntax_error.ttl"
    Then the response status is 403
