@store-down
Feature: The store is down
  A second instance at STORE_DOWN_API_URL runs without its database. Calls that need
  the store answer 503 dependencyUnavailable or 500 internalError with a clean problem
  document (D4, D5 step 10; D23 does not name the database);
  readiness fails (D30). Run with ./run.sh store-down.

  @D23 @D4 @negative @NFR-07 @BLG-err-sanit @OWT-A10
  Scenario Outline: <method> <path> answers 503 or 500 without internals
    When "<user>" sends <method> "<path>"
    Then the response is one of the problems "dependencyUnavailable 503, internalError 500"
    And the response carries the security headers

    Examples:
      | user       | method | path                             |
      | notary1    | GET    | /v1/onboardingRequests           |
      | applicant1 | GET    | /v1/onboardingRequests           |
      | manager1   | GET    | /v1/onboardingProcedureTemplates |
      | manager1   | GET    | /v1/mimeTypes                    |
      | notary1    | GET    | /v1/onboardingRequests/{UUID}    |

  @D23 @D4 @negative @NFR-07
  Scenario: Creating a request with the store down answers 503 or 500
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "bt-{RID}-down", "contactEmail": "down-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is one of the problems "dependencyUnavailable 503, internalError 500"

  @D5 @D26 @negative
  Scenario: Authentication is still checked first with the store down
    When an anonymous caller sends GET "/v1/onboardingRequests"
    Then the response is a problem "authenticationRequired" with status 401

  @D30 @BLG-hlth-res @MACH-08
  Scenario: Readiness fails while the store is down
    Then the store-down management endpoint "/health/readiness" does not answer 200
