Feature: The suite's known-good schema files are accepted (D19, D20)
  Runs first. Almost every other scenario uploads these files as "valid". The namespaces and
  sub-shape properties of the upstream shape files are not in the inputs (D19), so the files are a
  best guess. If a scenario here fails, replace the files through SCHEMA_FIXTURES_DIR with samples
  that pass the build's shape files, and read every later "expected 201, got 400" as a fixture
  mismatch, not a build defect.

  @D19 @D21
  Scenario Outline: The known-good resource description file for <rt> is accepted
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "<rt>"
    Then the response status is 201
    And the response field "schemaVersion" is "1"

    Examples:
      | rt             |
      | Data           |
      | Application    |
      | Infrastructure |

  @D20 @D8 @serial
  Scenario: The known-good federated search file is accepted
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
