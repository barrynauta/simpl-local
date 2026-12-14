Feature: Health and behaviour when the store is down
  The component exposes the Spring actuator health (D30 as amended 9 Dec: the database belongs in the
  overall health). The store-down backend shares the build with the main backend but has no reachable
  store. Run it with ./run.sh store-down.

  @D30
  Scenario: The main backend reports overall health UP
    When I read the health of the main backend
    Then the health status is "UP"

  @D30 @store_down @negative
  Scenario: The store-down backend reports overall health DOWN
    When I read the health of the store-down backend
    Then the health status is "DOWN"

  @D30 @D4 @store_down @negative
  Scenario Outline: With the store down, <method> <path> answers a server error problem that reveals no internals
    When "<user>" sends <method> "<path>" to the store-down backend
    Then the response status is a server error
    And the response content type is "application/problem+json"
    And the response reveals no internals

    Examples:
      | user       | method | path                             |
      | notary1    | GET    | /v1/onboardingRequests           |
      | applicant1 | GET    | /v1/onboardingRequests           |
      | manager1   | GET    | /v1/onboardingProcedureTemplates |
      | manager1   | GET    | /v1/mimeTypes                    |
      | notary1    | GET    | /v1/onboardingStatus             |

  @D30 @D4 @D14 @store_down @negative
  Scenario: With the store down, creating a request answers a server error problem that reveals no internals
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" to the store-down backend with the body
      """
      {"organization": "Org {RID} down", "contactEmail": "down-{RID}@example.org", "participantType": {"id": "{UUID}"}}
      """
    Then the response status is a server error
    And the response content type is "application/problem+json"
    And the response reveals no internals
