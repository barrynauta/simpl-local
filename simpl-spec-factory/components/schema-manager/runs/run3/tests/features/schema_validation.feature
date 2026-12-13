Feature: Schema validation on create and new version
  Checks run in order and stop at the first failure: file, Turtle syntax, semantic
  validation, SHACL check (D22). A failure is 400 with type urn:problem-type:simpl:badRequest
  and nothing is created. Default properties are checked, never added (D19).

  # ---------------------------------------------------------------- syntax (D22 stage 2)

  @AC_SIMPL-13353_AC3 @AC_SIMPL-32802_AC7 @AC_SIMPL-14795_AC1 @AC_SIMPL-14703_AC3 @AC_SIMPL-26105_AC3 @D22 @negative @BLG-err-problem @API-46
  Scenario: A schema with a syntax error is rejected and not created
    When I create the resource description schema "A" of resource type "Data" from file "syntax-error.ttl"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And "A" was not created

  @AC_SIMPL-14703_AC4 @AC_SIMPL-26105_AC4 @AC_SIMPL-14795_AC1 @D22 @negative
  Scenario: A new version with a syntax error is rejected and the schema is unchanged
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" from file "syntax-error.ttl"
    Then the response is a problem with status 400
    And the problem detail starts with "Syntax Error: "
    And "A" still has 1 version

  @D20 @D22 @negative @serial
  Scenario: A federated search schema with a syntax error is rejected
    Given no federated search schema is published
    When I create the federated search schema "S" from file "syntax-error.ttl"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And "S" was not created as a federated search schema

  @AC_SIMPL-14795_AC2 @AC_SIMPL-14796_AC2 @AC_SIMPL-14703_AC1 @AC_SIMPL-26105_AC1 @AC_SIMPL-14797_AC3 @AC_SIMPL-22407_AC1 @D19 @D22 @serial
  Scenario: A valid resource description schema is created without validation error
    Given no resource description schema of resource type "Infrastructure" is published
    When I create the resource description schema "A" of resource type "Infrastructure"
    Then the response status is 201
    And the response field "schemaName" is the string "{A}"
    And the response field "schemaVersion" is the string "1"
    And "A" has status "PUBLISHED"

  @AC_SIMPL-14703_AC2 @AC_SIMPL-26105_AC2 @AC_SIMPL-14797_AC4 @AC_SIMPL-22407_AC2 @D19 @D22
  Scenario: A valid new version is created without validation error
    Given a resource description schema "A" of resource type "Application" stored as revoked
    When I add a version to "A"
    Then the response status is 201
    And the response field "version" is the string "2"
    And the response field "name" is "{A}"
    And the response field "title" is "Title of {A}"
    And the response field "description" is "Description of {A}"

  # ---------------------------------------------------------------- default properties (D19, stage 4)

  @AC_SIMPL-14796_AC1 @AC_SIMPL-14703_AC3 @D19 @D22 @negative
  Scenario Outline: A resource description schema without a default property is rejected
    When I create the resource description schema "A" of resource type "Data" from file "<file>"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And "A" was not created

    Examples:
      | file                           |
      | resource-missing-link.ttl      |
      | resource-no-offering-shape.ttl |
      | resource-missing-prefix.ttl    |

  @AC_SIMPL-26105_AC3 @D19 @D22 @negative
  Scenario Outline: A resource description schema without the UUID or Version default property is rejected
    When I create the resource description schema "A" of resource type "Application" from file "<file>"
    Then the response is a problem with status 400
    And the problem detail starts with "Default Properties Error: "
    And "A" was not created

    Examples:
      | file                            |
      | resource-missing-identifier.ttl |
      | resource-missing-version.ttl    |

  @AC_SIMPL-14703_AC4 @AC_SIMPL-26105_AC4 @D19 @negative
  Scenario: A new version without a default property is rejected and the schema is unchanged
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" from file "resource-missing-identifier.ttl"
    Then the response is a problem with status 400
    And the problem detail starts with "Default Properties Error: "
    And "A" still has 1 version
    And the latest content of "A" is version "1"

  @D19 @D6 @negative
  Scenario: The offering shape must be the one of the requested resource type
    When I create the resource description schema "A" of resource type "Application" with a "Data" offering shape
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And "A" was not created

  @D20 @negative @serial
  Scenario: A federated search schema without any shape is rejected
    Given no federated search schema is published
    When I create the federated search schema "S" from file "search-no-shape.ttl"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "S" was not created as a federated search schema

  @D20 @serial
  Scenario: A federated search schema needs no default properties
    Given no federated search schema is published
    When I create the federated search schema "S"
    Then the response status is 201

  # ---------------------------------------------------------------- semantic validation (D23, stage 3)

  @AC_SIMPL-14797_AC1 @AC_SIMPL-22407_AC3 @D22 @D23 @D42 @negative @needs_internal_vocabulary
  Scenario: A schema with an unknown internal vocabulary term fails semantic validation
    When I create the resource description schema "A" of resource type "Data" from file "resource-semantic-error.ttl"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Semantic Validation Error: "
    And the problem has an issue with code "localReferenceUnavailable"
    And every problem issue has a code, a description and a location
    And "A" was not created

  @AC_SIMPL-14797_AC2 @AC_SIMPL-22407_AC4 @D22 @D23 @negative @needs_internal_vocabulary
  Scenario: A new version with an unknown internal vocabulary term fails and the schema is unchanged
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" from file "resource-semantic-error.ttl"
    Then the response is a problem with status 400
    And the problem detail starts with "Semantic Validation Error: "
    And the problem has an issue with code "localReferenceUnavailable"
    And every problem issue has a code, a description and a location
    And "A" still has 1 version
    And the latest content of "A" is version "1"

  @AC_SIMPL-22407_AC1 @D23 @serial
  Scenario: An external vocabulary term gives a warning, not an error
    Given no resource description schema of resource type "Data" is published
    When I create the resource description schema "A" of resource type "Data" from file "resource-external-warning.ttl"
    Then the response status is 201
    And "A" still has 1 version
    And if the external namespace is configured, the response warnings contain the code "externalReferenceSkipped"

  @AC_SIMPL-22407_AC2 @D23
  Scenario: An external vocabulary term in a new version gives a warning, not an error
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" from file "resource-external-warning.ttl"
    Then the response status is 201
    And "A" still has 2 versions
    And if the external namespace is configured, the response warnings contain the code "externalReferenceSkipped"

  @D22 @D55 @negative @needs_internal_vocabulary
  Scenario: Semantic validation runs before the default property check
    When I create the resource description schema "A" of resource type "Data" from file "resource-semantic-and-default-error.ttl"
    Then the response is a problem with status 400
    And the problem detail starts with "Semantic Validation Error: "
    And "A" was not created
