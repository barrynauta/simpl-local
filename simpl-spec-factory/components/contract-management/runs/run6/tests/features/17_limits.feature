Feature: Limits are enforced with a defined error
  Decisions D31, Q3, NFR-04: ids up to 128 characters, names up to 256, humanReadable up to 1 MiB,
  JSON bodies up to 2 MiB, page size 1 to 100, reason up to 1000, uploads up to 10 MiB.

  @D31 @Q3 @NFR-04
  Scenario: A human-readable version of exactly 1 MiB is accepted
    Given an unused "PROVIDER" usage contract "A"
    And the human-readable version of "A" is a table of 1048576 bytes
    When the connector creates the usage contract offer for "A"
    Then the response status is 201
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

  @D31 @Q3 @NFR-04 @negative
  Scenario: A human-readable version above 1 MiB is refused with 400
    Given an unused "PROVIDER" usage contract "A"
    And the human-readable version of "A" is a table of 1048577 bytes
    When the connector creates the usage contract offer for "A"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @D31 @Q3 @NFR-04 @negative
  Scenario: A received offer with a human-readable version above 1 MiB is refused with 400
    Given an unused "CONSUMER" usage contract "A"
    And the human-readable version of "A" is a table of 1048577 bytes
    When the connector delivers the usage contract offer for "A"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @D31 @Q3 @NFR-04 @D2
  Scenario: Ids of exactly 128 characters are accepted
    Given an unused "PROVIDER" usage contract "A"
    And the usage contract "A" has an asset id of 128 characters
    When the connector creates the usage contract offer for "A"
    Then the response status is 201
    And the usage contract "A" reads "resourceDescriptionId" as "{A.asset}"

  @D31 @Q3 @NFR-04
  Scenario: A negotiation id of exactly 128 characters is accepted
    Given the Provider-side usage contract "A" created with a negotiation id of 128 characters
    When the connector runs the existence check for "A"
    Then the response status is 200
    And the usage contract "A" reads "establishmentStatus" as "INITIATED"

  @D31 @Q3 @NFR-04
  Scenario: Names of exactly 256 characters are accepted
    Given an unused "PROVIDER" usage contract "A"
    And the next request adds the body field "resourceName" with the value "{long:256}"
    When I call the operation "create" for "A" as "connector"
    Then the response status is 201
    And the usage contract "A" reads "resourceName" as "{long:256}"

  @D31 @Q3 @NFR-04 @negative
  Scenario: A negotiation id above 128 characters is refused with 400
    Given the Provider-side usage contract "A" created with a negotiation id of 129 characters
    When I send the JSON body {"consumerId": "c-{run}", "assetId": "a-{run}"} with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"

  @D31 @Q3 @NFR-04 @negative
  Scenario Outline: A request above a limit is answered with the defined error and the service stays up
    Given an unused "PROVIDER" usage contract "A"
    And the next request body is padded with <bytes> bytes
    When I call the operation "search" for "A" as "connector"
    Then the response status is <code>
    When I read the health of "cm" without credentials
    Then the response status is 200

    Examples:
      | bytes   | code |
      | 2300000 | 413  |
      | 5000000 | 413  |

  @D2 @D12 @negative
  Scenario Outline: A negotiation id outside the pattern is refused with 400
    Given the Provider-side usage contract "A" created with a negotiation id of 10 characters
    When I send the JSON body {"consumerId": "c-{run}", "assetId": "a-{run}"} with "POST /agreements/<id>/search" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | id         |
      | has.dot    |
      | has_under  |
      | has%20space |
