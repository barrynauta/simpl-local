@store_down
Feature: Behaviour with the store unreachable
  Run with ./run.sh store-down against the second backend whose store cannot be reached
  (STORE_DOWN_API_URL). D37 keeps the exact 500 InternalServerErrorResponse to component
  tests, so here an internal failure only has to be a 5xx problem that reveals no internals
  (D44: error answers are problem+json; rules API-44, OWT-A10). Checks that come before the
  store step still answer as usual (D55, D48).

  @D44 @negative @API-44 @BLG-err-problem @OWT-A02 @OWT-A10
  Scenario: Listing schemas answers a server error problem that reveals no internals
    Given I am "ga-viewer"
    When I GET "/schemas"
    Then the response is a server error problem
    And the problem reveals no internals

  @D44 @negative @API-44 @OWT-A10
  Scenario: Creating a schema answers a server error problem
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response is a server error problem
    And the problem reveals no internals

  @D44 @negative @API-44
  Scenario: Revoking a schema answers a server error problem
    Given I am "ga-admin"
    When I send PATCH "/schemas/{A}" with body '{"status": "REVOKED"}'
    Then the response is a server error problem
    And the problem reveals no internals

  @D44 @negative @API-44
  Scenario: Reading the versions of a schema answers a server error problem
    Given I am "ga-viewer"
    When I GET "/schemas/{A}/versions"
    Then the response is a server error problem
    And the problem reveals no internals

  @D55 @D15 @negative
  Scenario: A create with a missing required field is still a bad request
    Given I am "ga-admin"
    When I send POST /schemas with the fields
      | field        | value                   |
      | title        | Title                   |
      | description  | Description             |
      | resourceType | Data                    |
      | schemaFile   | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D48 @negative
  Scenario: An invalid status filter is still a bad request
    Given I am "ga-viewer"
    When I GET "/schemas?status=INVALID_STATUS"
    Then the response is a problem with status 400

  @D26 @D55 @negative @ARCH-32
  Scenario: Authentication still comes first
    Given I send no token
    When I GET "/schemas"
    Then the response status is 401
