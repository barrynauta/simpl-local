Feature: Revoke a schema (PATCH /schemas/{schemaName})
  PATCH accepts only {"status": "REVOKED"} (D9). Revoking a REVOKED schema answers 409 (D10).
  Revoked schemas stay readable (D18).

  @AC_SIMPL-13360_AC1 @AC_SIMPL-20529_AC2 @AC_SIMPL-17066_AC3 @D13 @D53 @API-12 @serial
  Scenario: A published resource description schema is revoked
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And the response Content-Type is "application/json"
    And the response field "name" is "[A]"
    And the response field "status" is "REVOKED"
    And "A" has the status "REVOKED"

  @D4 @D9 @serial
  Scenario: PATCH ignores the resource type parameter
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "A" with the query "resourceType=Application"
    Then the response status is 200
    And "A" has the status "REVOKED"

  @AC_SIMPL-33537_AC5 @D9 @D53 @serial
  Scenario: The published federated search schema is revoked and another one can then be published
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "S"
    Then the response status is 200
    And the response field "status" is "REVOKED"
    And "S" has the status "REVOKED"
    When I create the federated search schema "T"
    Then the response status is 201
    And "T" has the status "PUBLISHED"

  @AC_SIMPL-14354_AC1 @D18 @serial
  Scenario: A revoked schema stays readable with all its versions
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And "A" has a new version
    And "A" has been revoked
    And I am "ga-admin"
    Then the list of schemas with the query "status=REVOKED" contains "A"
    When I request the versions of "A"
    Then the response status is 200
    And the listed versions are "1,2"
    When I request the latest content of "A"
    Then the response status is 200
    And the response body is the schema definition of version "2" of "A"
    When I request version "1" of "A"
    Then the response status is 200
    And the response body is the schema definition of version "1" of "A"

  @AC_SIMPL-13360_AC2 @AC_SIMPL-20529_AC5 @D47 @negative
  Scenario: Revoking an unknown schema gives 404
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I revoke "U"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"
    And no schema "U" was stored

  @AC_SIMPL-13360_AC4 @AC_SIMPL-20529_AC3 @D9 @negative @serial
  Scenario Outline: A status other than REVOKED is rejected
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I send a PATCH for "A" with this body
      """
      <body>
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "A" has the status "PUBLISHED"

    Examples:
      | body                    |
      | {"status": "ARCHIVED"}  |
      | {"status": "PUBLISHED"} |
      | {"status": "revoked"}   |
      | {}                      |

  @D9 @negative @serial
  Scenario: A revoked schema cannot be published again through PATCH
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I send a PATCH for "A" with this body
      """
      {"status": "PUBLISHED"}
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "A" has the status "REVOKED"

  @D9 @serial @negative
  Scenario: A revoked federated search schema cannot be published again through PATCH
    Given a federated search schema "S" that is REVOKED
    And I am "ga-admin"
    When I send a PATCH for "S" with this body
      """
      {"status": "PUBLISHED"}
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And "S" has the status "REVOKED"

  @AC_SIMPL-20529_AC7 @D10 @negative @serial
  Scenario: Revoking a schema that is already revoked gives 409
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And I am "ga-admin"
    When I revoke "A"
    Then the response is a problem with status 409
    And the problem detail is "Schema is already in status REVOKED"
    And "A" has the status "REVOKED"

  @D55 @negative
  Scenario: The status value is checked before the lookup
    Given a fresh name "U" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I send a PATCH for "U" with this body
      """
      {"status": "PUBLISHED"}
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @D55 @D48 @negative
  Scenario: A schema name that breaks the pattern is rejected before the lookup
    Given I am "ga-admin"
    When I send "PATCH" to "/schemas/bad-name" with the content type "application/json" and this body
      """
      {"status": "REVOKED"}
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-20529_AC6 @API-37 @negative @serial
  Scenario: PATCH with an Accept header the API cannot satisfy gets 406
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I send "PATCH" to "/schemas/[A]" with the header "Accept" set to "application/xml" and this body
      """
      {"status": "REVOKED"}
      """
    Then the response status is 406
    And "A" has the status "PUBLISHED"

  @API-38 @negative @serial @D44
  Scenario: PATCH with a body that is not JSON gets 415
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I send "PATCH" to "/schemas/[A]" with the content type "text/plain" and this body
      """
      status=REVOKED
      """
    Then the response is a problem with status 415 and type "urn:problem-type:simpl:unsupportedMediaType"
    And "A" has the status "PUBLISHED"
