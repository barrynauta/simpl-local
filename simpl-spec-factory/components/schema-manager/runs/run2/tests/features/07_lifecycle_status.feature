Feature: Status of a schema after create, new version and revoke (lifecycle, D13)
  At most one schema per scope is PUBLISHED: per resource type for resource description schemas,
  globally for federated search schemas (D7, D8, D49). Only Data, Application and Infrastructure
  exist as resource types (D6), so these scenarios arrange the scope themselves and run one at a time.

  @AC_SIMPL-20686_AC1 @AC_SIMPL-32801_AC1 @D7 @D13 @serial
  Scenario: The first schema of a resource type with no published schema is PUBLISHED
    Given no resource description schema of resource type "Infrastructure" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Infrastructure"
    Then the response status is 201
    And "A" has the status "PUBLISHED"

  @AC_SIMPL-20686_AC2 @AC_SIMPL-32801_AC2 @D7 @D13 @D49 @serial
  Scenario: A new schema of a resource type that has a published schema is stored as REVOKED
    Given a resource description schema "Old" of resource type "Application" that is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And "New" has the status "REVOKED"
    And "Old" has the status "PUBLISHED"

  @AC_SIMPL-20686_AC3 @AC_SIMPL-32801_AC3 @D7 @D13 @serial
  Scenario: A new schema is PUBLISHED when all schemas of its resource type are REVOKED
    Given a resource description schema "R1" of resource type "Data" that is REVOKED
    And a resource description schema "R2" of resource type "Data" that is REVOKED
    And I am "ga-admin"
    When I create the resource description schema "New" of resource type "Data"
    Then the response status is 201
    And "New" has the status "PUBLISHED"
    And "R1" has the status "REVOKED"
    And "R2" has the status "REVOKED"

  @D7 @serial
  Scenario: The one-published rule is per resource type
    Given a resource description schema "D" of resource type "Data" that is PUBLISHED
    And no resource description schema of resource type "Application" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "App" of resource type "Application"
    Then the response status is 201
    And "App" has the status "PUBLISHED"
    And "D" has the status "PUBLISHED"

  @AC_SIMPL-32801_AC4 @D8 @serial
  Scenario: The first federated search schema is PUBLISHED
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    And "S" has the status "PUBLISHED"

  @AC_SIMPL-32801_AC5 @D8 @serial
  Scenario: A federated search schema is PUBLISHED when all others are REVOKED
    Given a federated search schema "R1" that is REVOKED
    And a federated search schema "R2" that is REVOKED
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    And "S" has the status "PUBLISHED"
    And "R1" has the status "REVOKED"

  @AC_SIMPL-32801_AC6 @D8 @serial @negative
  Scenario: A federated search schema with another name is rejected while one is published
    Given a federated search schema "S" that is PUBLISHED
    And a fresh name "T" for a federated search schema
    And I am "ga-admin"
    When I create the federated search schema "T"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem detail is "There exists already another published search schema."
    And no schema "T" was stored

  @D8 @D20 @serial
  Scenario: The one-published rule of federated search schemas ignores resource description schemas
    Given a federated search schema "S" that is PUBLISHED
    And no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And "A" has the status "PUBLISHED"
    And "S" has the status "PUBLISHED"

  @D11 @D13 @serial
  Scenario: A new version of a schema stored as REVOKED keeps it REVOKED while another schema of its scope is PUBLISHED
    Given a resource description schema "Old" of resource type "Data" that is PUBLISHED
    And a resource description schema "New" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "New"
    Then the response status is 201
    And the response field "version" is "2"
    And the response field "status" is "REVOKED"
    And "New" has the status "REVOKED"
    And "Old" has the status "PUBLISHED"

  @AC_SIMPL-33537_AC1 @D12 @D13 @serial
  Scenario: A new version of a revoked resource description schema publishes it when no other schema of its scope is PUBLISHED
    Given a resource description schema "A" of resource type "Infrastructure" that is REVOKED
    And no resource description schema of resource type "Infrastructure" is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And the response field "version" is "2"
    And the response field "status" is "PUBLISHED"
    And "A" has the status "PUBLISHED"

  @AC_SIMPL-33537_AC1 @D12 @D13 @serial
  Scenario: A new version of a revoked federated search schema publishes it when no other is PUBLISHED
    Given a federated search schema "S" that is REVOKED
    And no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S"
    Then the response status is 201
    And the response field "status" is "PUBLISHED"
    And "S" has the status "PUBLISHED"

  @D12 @D13 @serial @negative
  Scenario: A new version of a revoked federated search schema is rejected while another one is PUBLISHED
    Given a federated search schema "S" that is REVOKED
    And a federated search schema "Other" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "S"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the problem detail is "There exists already another published search schema."
    And "S" has 1 versions
    And "S" has the status "REVOKED"

  @D53 @serial
  Scenario: A resource description schema is replaced by revoking it and creating the new one
    Given a resource description schema "Old" of resource type "Application" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "Old"
    Then the response status is 200
    And the list of schemas with the query "status=PUBLISHED&resourceType=Application" does not contain "Old"
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And "New" has the status "PUBLISHED"
    And "Old" has the status "REVOKED"

  @D53 @serial
  Scenario: Revoking the last published schema of a resource type leaves the scope without a published schema
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And no listed schema of resource type "Data" is PUBLISHED
