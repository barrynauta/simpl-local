@store_down @E3
Feature: Behaviour when the database is unreachable
  A second backend runs without a reachable PostgreSQL (STORE_DOWN_API_URL). Every
  operation that needs the store answers 503 dependencyUnavailable, never 500, and
  readiness fails (D55, D30, Q4, NFR-07). These scenarios run only in the run.sh
  mode 'store-down'.

  @D55 @D4 @NFR-07 @negative
  Scenario Outline: An operation that needs the store answers 503 dependencyUnavailable (D55)
    When "<user>" sends GET "<path>"
    Then the response is a problem "dependencyUnavailable" with status 503

    Examples:
      | user       | path                                 |
      | notary1    | /v1/onboardingRequests               |
      | applicant1 | /v1/onboardingRequests/{UUID}        |
      | manager1   | /v1/onboardingProcedureTemplates     |
      | manager1   | /v1/mimeTypes                        |

  @D55 @D4 @NFR-07 @negative
  Scenario: Creating a request with the store down answers 503 (D55)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503

  @D55 @D5 @negative
  Scenario: Authentication is still checked first with the store down (D5 order)
    When an anonymous client sends GET "/v1/onboardingRequests"
    Then the response is a problem "authenticationRequired" with status 401
