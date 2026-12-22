@decisions
Feature: Limits (decisions)

  @D27 @D40 @Q2 @NFR-04 @OWA-API4 @negative
  Scenario Outline: <case> is a bad request that names <field>
    Given the onboarding has state REQUESTED
    When the over-limit request "<case>" is sent
    Then the answer is 400 with problem badRequest
    And invalidParams names <field>
    And no onboarding change happened
    And DOME got no call

    Examples:
      | case                       | field            |
      | 21 filters                 | filters          |
      | filter value of 501        | filters          |
      | 101 description properties | description      |
      | description over 64 KB     | description      |
      | empty aiServiceVersion     | aiServiceVersion |
      | aiServiceVersion of 51     | aiServiceVersion |
      | 21 documentRefs            | documentRefs     |
      | documentRef of 2001        | documentRefs     |
      | contactEmail of 255        | contactEmail     |
      | website of 2001            | website          |
      | description of 4001        | description      |
      | domeReference of 201       | domeReference    |
      | note of 2001               | note             |

  @D27 @D40 @Q2 @NFR-04
  Scenario Outline: <case> is accepted
    Given <setup>
    When the at-limit request "<case>" is sent
    Then the request is accepted

    Examples:
      | case | setup |
      | 20 filters | discovery is enabled |
      | filter value of 500 | discovery is enabled |
      | text of 500 | discovery is enabled |
      | 100 description properties | the onboarding has state CONNECTED |
      | description of 60 KB | the onboarding has state CONNECTED |
      | aiServiceVersion of 50 | the onboarding has state CONNECTED |
      | aiServiceId of 200 | the onboarding has state CONNECTED |
      | 20 documentRefs | the onboarding has state CLARIFICATION_REQUESTED |
      | documentRef of 2000 | the onboarding has state CLARIFICATION_REQUESTED |
      | message of 4000 | the onboarding has state CLARIFICATION_REQUESTED |
      | displayName of 200 | the onboarding has state WITHDRAWN |
      | contactEmail of 254 | the onboarding has state WITHDRAWN |
      | website of 2000 | the onboarding has state WITHDRAWN |
      | description of 4000 | the onboarding has state WITHDRAWN |
      | domeReference of 200 | the onboarding has state REQUESTED |
      | note of 2000 | the onboarding has state REQUESTED |
