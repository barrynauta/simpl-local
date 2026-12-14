@store_down
Feature: Behaviour with an unreachable store (D30)

  Run with run.sh store-down: the second backend (STORE_DOWN_API_URL) runs against an unreachable store,
  reached directly without the gateway. Its health is DOWN; API calls fail with a 5xx problem that leaks
  nothing about the database.

  @D30 @negative
  Scenario: The health of a backend without its store is DOWN
    Then the overall health of the store-down backend is "DOWN"

  @D30 @D4 @negative @OWA-API8
  Scenario Outline: An API call without the store answers a 5xx without internal detail: <method> <path>
    When "<user>" sends <method> "<path>" to the store-down backend
    Then the response status is a server error
    And the response has no stack trace or internal detail

    Examples:
      | user       | method | path                              |
      | notary1    | GET    | /v1/onboardingRequests            |
      | manager1   | GET    | /v1/onboardingProcedureTemplates  |
      | applicant1 | GET    | /v1/onboardingRequests/{UUID}     |

  @D30
  Scenario: The main backend stays UP while the second one has no store
    Then the overall health of the component is "UP"
