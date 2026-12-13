Feature: Revoke a schema (PATCH /schemas/{schemaName})
  PATCH accepts only {"status": "REVOKED"} (D9). Revoking a revoked schema answers 409 (D10).
  Revoking the last published schema of a scope is allowed (D53).

  @AC_SIMPL-13360_AC1 @AC_SIMPL-20529_AC2 @AC_SIMPL-17066_AC3 @D9 @D13 @D53 @serial
  Scenario: Revoke a published resource description schema
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 2 versions
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And the response content type is "application/json"
    And the response field "name" is "{A}"
    And the response field "status" is "REVOKED"
    And the response field "latestVersion" is "2"
    And "A" has status "REVOKED"
    And the resource type "Data" has no published resource description schema

  @AC_SIMPL-33537_AC5 @D8 @D53 @serial
  Scenario: Revoke the federated search schema, then a new one can be published
    Given a published federated search schema "S"
    When I revoke "S"
    Then the response status is 200
    And the response field "status" is "REVOKED"
    And "S" has status "REVOKED"
    When I create the federated search schema "Next"
    Then the response status is 201
    And exactly one federated search schema is published and it is "Next"

  @D53 @serial
  Scenario: After the last published schema of a resource type is revoked, a new schema is published
    Given a published resource description schema "Old" of resource type "Application"
    When I revoke "Old"
    Then the response status is 200
    And the resource type "Application" has no published resource description schema
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And "New" has status "PUBLISHED"

  @AC_SIMPL-20529_AC7 @D10 @negative @API-46
  Scenario: Revoking a schema that is already revoked is a conflict
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I revoke "A"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And the problem detail is "Schema is already in status REVOKED"
    And "A" has status "REVOKED"

  @AC_SIMPL-13360_AC2 @AC_SIMPL-20529_AC5 @D47 @negative @API-46
  Scenario: Revoking a schema that does not exist
    When I send PATCH "/schemas/{NonExistentSchemaName}" with body '{"status": "REVOKED"}'
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @D4 @D47 @negative
  Scenario: A resource description schema is not found when revoked as federated search schema
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send PATCH "/schemas/{A}?schemaType=SEARCH" with body '{"status": "REVOKED"}'
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"

  @D4 @serial
  Scenario: The resource type query parameter is ignored on revoke
    Given a published resource description schema "A" of resource type "Data"
    When I send PATCH "/schemas/{A}?resourceType=Application" with body '{"status": "REVOKED"}'
    Then the response status is 200
    And "A" has status "REVOKED"

  @AC_SIMPL-13360_AC4 @AC_SIMPL-20529_AC3 @D9 @negative @BLG-err-problem
  Scenario Outline: A status other than REVOKED is rejected and nothing changes
    Given a published resource description schema "A" of resource type "Infrastructure"
    When I send PATCH "/schemas/{A}" with body '<body>'
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" has status "PUBLISHED"

    Examples:
      | body                     |
      | {"status": "ARCHIVED"}   |
      | {"status": "PUBLISHED"}  |
      | {"status": "revoked"}    |
      | {}                       |

  @AC_SIMPL-20529_AC3 @D9 @D55 @negative
  Scenario: PUBLISHED on a revoked schema is a bad request, not a conflict
    Given a revoked resource description schema "A" of resource type "Data"
    When I send PATCH "/schemas/{A}" with body '{"status": "PUBLISHED"}'
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" has status "REVOKED"

  @D55 @negative
  Scenario: The status value is checked before the schema lookup
    When I send PATCH "/schemas/{NeverCreated}" with body '{"status": "ARCHIVED"}'
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D55 @negative @BLG-err-problem
  Scenario: A schema name that breaks the pattern is rejected on revoke
    When I send PATCH "/schemas/Not$Valid" with body '{"status": "REVOKED"}'
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-20529_AC6 @negative @API-37
  Scenario: An Accept header other than JSON or problem JSON gets 406 and nothing changes
    Given a published resource description schema "A" of resource type "Data"
    When I send PATCH "/schemas/{A}" with body '{"status": "REVOKED"}' and header "Accept" set to "text/html"
    Then the response status is 406
    And "A" has status "PUBLISHED"

  @D44 @API-38 @negative
  Scenario: A body that is not JSON gets 415 and nothing changes
    Given a published resource description schema "A" of resource type "Data"
    When I send PATCH "/schemas/{A}" with content type "text/plain" and body "status=REVOKED"
    Then the response is a problem with status 415
    And "A" has status "PUBLISHED"

  @AC_SIMPL-13360_AC3 @AC_SIMPL-20529_AC4 @AC_SIMPL-17066_AC9 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario Outline: Revoking without the schema admin role is forbidden and nothing changes
    Given a published resource description schema "A" of resource type "Data"
    And I am "<user>"
    When I revoke "A"
    Then the response status is 403
    And "A" has status "PUBLISHED"

    Examples:
      | user        |
      | ga-viewer   |
      | ga-norole   |
      | participant |

  @D26 @negative @OWASP-08
  Scenario: Revoking without a token is refused
    Given a published resource description schema "A" of resource type "Data"
    And I send no token
    When I revoke "A"
    Then the response status is 401
    And "A" has status "PUBLISHED"
