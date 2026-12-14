Feature: Reference data, version and the user's own data
  Participant types (D33), the status list and its labels (D28, D36: setLabel is built), the
  version of the running application (D36: applicationinfo v1), the session data of the applicant
  (tier1 v2 getUserSessionData) and the onboarding data of an eIDAS user (SIMPL-20636, D36, D62).

  @D33 @D26
  Scenario: The participant types are the four fixed values, each with an id and a label
    When "applicant1" sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response list "" holds exactly the values "CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER" in the field "value"
    And every item of the response list "" has the field "id"
    And every item of the response list "" has the field "label"

  @D33
  Scenario: The management side sees the same participant types
    When "notary1" sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response list "" holds exactly the values "CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER" in the field "value"

  @D28 @D26
  Scenario Outline: The status list carries the fixed label of <value> (compared without case, see COVERAGE.md)
    When "<user>" sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the response list "" holds exactly the values "IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED" in the field "value"
    And the status list has the status "<value>" with the label "<label>" ignoring case

    Examples:
      | user       | value       | label       |
      | notary1    | IN_PROGRESS | In progress |
      | notary1    | EVALUATING  | Evaluating  |
      | notary1    | IN_REVIEW   | In review   |
      | applicant1 | APPROVED    | Approved    |
      | applicant1 | REJECTED    | Rejected    |

  @D28 @D36
  Scenario: The template manager sets a status label and the status list shows it
    Given the label of the status "EVALUATING" is restored after the scenario
    When "manager1" sets the label of the status "EVALUATING" to "Under evaluation {RID}"
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingStatus"
    Then the status list has the status "EVALUATING" with the label "Under evaluation {RID}" ignoring case

  @D28 @D36 @D26 @negative
  Scenario Outline: <user> may not set a status label
    Given the label of the status "EVALUATING" is restored after the scenario
    When "<user>" sets the label of the status "EVALUATING" to "Forbidden {RID}"
    Then the gateway refuses the call with status 403
    When "notary1" sends GET "/v1/onboardingStatus"
    Then the status list has the status "EVALUATING" with the label "Evaluating" ignoring case

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @D28 @D36 @D5 @negative
  Scenario: Setting the label of an unknown status answers 404
    When "manager1" sends PATCH "/v1/onboardingStatus/{UUID}?label=Nothing"
    Then the response is a problem "resourceNotFound" with status 404

  @D36
  Scenario: The version of the running application names its build and git commit
    When "notary1" sends GET "/v1/info/version"
    Then the response status is 200
    And the response field "build" is present
    And the response field "git" is present

  @D36 @D26
  Scenario: The applicant reads its own session data
    When "applicant1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "email" is "{EMAIL:applicant1}" ignoring case

  @D26 @negative
  Scenario: A management user without APPLICANT may not read the applicant session data
    When "notary1" sends GET "/tier1/v2/user"
    Then the gateway refuses the call with status 403

  @AC_SIMPL-20636_AC1 @D36 @D62
  Scenario: An applicant logged in with eIDAS reads the onboarding data with first and last name
    # Assumption (COVERAGE.md): the build's eIDAS stub (EIDAS_DEMO) answers for a natural person.
    When "eidas1" sends GET "/v1/user/onboardingData"
    Then the response status is 200
    And the response field "firstName" is not empty
    And the response field "lastName" is not empty

  @AC_SIMPL-20636_AC2 @AC_SIMPL-20636_AC3 @AC_SIMPL-20636_AC4 @AC_SIMPL-20636_AC5 @AC_SIMPL-20636_AC6 @D36 @wip
  Scenario: The onboarding data of an eIDAS user follows the person type and the consent given at login
    # wip: the person type (natural or legal) and the consent flags come from the build's eIDAS stub.
    # The suite cannot choose them, and the stub's path is not fixed by the specs (see COVERAGE.md).
    When "eidas1" sends GET "/v1/user/onboardingData"
    Then the response status is 200
    And the response field "email" is not empty
    And the response field "organizationName" is not empty

  @D36 @D26 @negative
  Scenario: A management user may not read applicant onboarding data
    When "notary1" sends GET "/v1/user/onboardingData"
    Then the gateway refuses the call with status 403
