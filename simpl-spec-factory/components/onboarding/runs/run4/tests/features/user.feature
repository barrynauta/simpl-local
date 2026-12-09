Feature: The applicant's own user data
  GET /tier1/v2/user returns the session data from the token (SIMPL-23296). getUserOnboardingData is built (D36).

  @AC_SIMPL-23296_AC1 @D14 @OWASP-08
  Scenario: An applicant logged in with a password reads their user data
    When applicant1 sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "firstName" is present
    And the response field "lastName" is present
    And the response field "email" is present
    And the response field "roles" contains "APPLICANT"
    And the response field "authProvider" is "SIMPL_AUTH"

  @AC_SIMPL-23296_AC1 @D24
  Scenario: An applicant logged in with eIDAS sees EIDAS as authentication provider
    When eidas1 sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "eidas1"
    And the response field "authProvider" is "EIDAS"

  @D36
  Scenario: An applicant reads the data to prefill a new request
    When applicant1 sends GET "/v1/user/onboardingData"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "email" is present
