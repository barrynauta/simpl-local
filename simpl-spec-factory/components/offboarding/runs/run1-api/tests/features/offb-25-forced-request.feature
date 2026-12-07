Feature: OFFB-25 Governance Authority requests a forced off-boarding when a check could not be performed
  "Stopped only by a check that could not be performed": a consumer whose only agent's latest credential is
  SUSPENDED (not asked, OFFB-5/AC10), so ACTIVE_CONTRACTS is NOT_POSSIBLE and ACTIVE_RESOURCE_DESCRIPTIONS
  NOT_APPLICABLE. "No request is recorded" is proved with the list of forced requests of the participant.

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @D112 @E101 @D103
  Scenario: A valid request is recorded as PENDING with an expiry of 3 working days; nothing is checked or changed
    Given participant P was stopped only by a check that could not be performed
    When "operator1" invokes createForcedOffboardingRequest for P
    Then I receive status 201
    And the Location header points at the forced request of P
    And the forced request answer has state PENDING
    And the forced request answer has requestedBy the subject of "operator1"
    And the forced request answer has basedOnOffboardingId of attempt "A"
    And the forced request answer has the reason I gave
    And expiresAt is 3 working days, Monday to Friday, after requestedAt in the time zone of the governance authority
    And no check was run and nothing was changed for P

  @AC_OFFB-25_AC2 @Q103 @NFR-04
  Scenario Outline: Reasons of exactly 20 and 2000 characters are accepted
    Given participant P was stopped only by a check that could not be performed
    When "operator1" invokes createForcedOffboardingRequest for P with a reason of <n> characters
    Then I receive status 201
    And the forced request answer has state PENDING

    Examples:
      | n    |
      | 20   |
      | 2000 |

  @AC_OFFB-25_AC2 @negative @Q103 @NFR-04 @BLG-err-problem
  Scenario Outline: A missing or invalid reason gives 400 and no request is recorded
    Given participant P was stopped only by a check that could not be performed
    When "operator1" invokes createForcedOffboardingRequest for P <variant>
    Then I receive a problem 400 "invalidInput"
    And the list of forced requests of P holds no request

    Examples:
      | variant                          |
      | without reason                   |
      | with a reason of 19 characters   |
      | with a reason of spaces only     |
      | with a reason of 2001 characters |

  @AC_OFFB-25_AC3 @negative @BLG-err-problem
  Scenario: The latest attempt ended with a FAILED check: 409 invalidState, no request
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    And an attempt for P has ended with result STOPPED as "A"
    When "operator1" invokes createForcedOffboardingRequest for P
    Then I receive a problem 409 "invalidState"
    And the list of forced requests of P holds no request

  @AC_OFFB-25_AC3 @negative @BLG-err-problem
  Scenario: No attempt yet: 409 invalidState, no request
    Given participant P is an ACTIVE consumer whose checks pass
    When "operator1" invokes createForcedOffboardingRequest for P
    Then I receive a problem 409 "invalidState"
    And the list of forced requests of P holds no request

  @AC_OFFB-25_AC4 @negative @BLG-err-problem
  Scenario Outline: A participant in OFFBOARDING or OFFBOARDED: 409 invalidState
    Given participant P was stopped only by a check that could not be performed
    And participant P has status <status>
    When "operator1" invokes createForcedOffboardingRequest for P
    Then I receive a problem 409 "invalidState"
    And the list of forced requests of P holds no request

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative @BLG-err-problem
  Scenario: The governance authority: 409 invalidState
    Given participant G was stopped only by a check that could not be performed
    And participant G has isAuthority true
    When "operator1" invokes createForcedOffboardingRequest for G
    Then I receive a problem 409 "invalidState"
    And the list of forced requests of G holds no request

  @AC_OFFB-25_AC5 @Q103 @negative @BLG-err-problem
  Scenario: A request already PENDING: 409 resourceInUse, no second request
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    When "operator2" invokes createForcedOffboardingRequest for P
    Then I receive a problem 409 "resourceInUse"
    And the list of forced requests of P holds 1 requests

  @AC_OFFB-25_AC5 @E103 @negative @BLG-err-problem
  Scenario: An off-boarding attempt is running: 409 resourceInUse
    Given participant P was stopped only by a check that could not be performed
    And participant P has only agent "agent-a.example" whose latest credential is VALID
    And the Contract Manager on "agent-a.example" answers "slow, 0/0"
    When I start offboardParticipant for P in the background as "running"
    And "operator2" invokes createForcedOffboardingRequest for P
    Then I receive a problem 409 "resourceInUse"
    When "running" has answered
    Then the list of forced requests of P holds no request

  @AC_OFFB-25_AC6 @D112
  Scenario: A PENDING request is listed for states=PENDING
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    When "operator1" invokes listForcedOffboardingRequests for P with states "PENDING"
    Then I receive status 200
    And the answer items hold the forced request of P with state PENDING

  @AC_OFFB-25_AC6 @D112 @E107 @slow
  Scenario: Past its expiry a request is listed as EXPIRED, not for PENDING, and confirming it gives 409 invalidState
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P on the second instance
    When the forced request of P has passed its expiry
    Then the expired request of P is listed as EXPIRED and not for states PENDING
    When I note the time
    And "operator2" confirms the forced request of P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P

  @AC_OFFB-25_AC6 @negative @BLG-err-problem
  Scenario: A states value that is not allowed gives 400
    Given participant P was stopped only by a check that could not be performed
    When "operator1" invokes listForcedOffboardingRequests for P with states "LAPSED"
    Then I receive a problem 400 "invalidInput"

  @AC_OFFB-25_AC7 @E101
  Scenario Outline: The requester or another operator cancels a PENDING request
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    When "<user>" cancels the forced request of P
    Then I receive status 200
    And the forced request answer has state CANCELLED
    And the forced request answer has cancelledBy the subject of "<user>"
    When "<user>" cancels the forced request of P
    Then I receive a problem 409 "invalidState"

    Examples:
      | user      |
      | operator1 |
      | operator3 |

  @AC_OFFB-25_AC7 @negative
  Scenario: Cancelling a CONFIRMED request gives 409 invalidState
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the forced request of P has been confirmed by "operator2"
    When "operator3" cancels the forced request of P
    Then I receive a problem 409 "invalidState"

  @AC_OFFB-25_AC7 @E107 @slow @negative
  Scenario: Cancelling an EXPIRED request gives 409 invalidState
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P on the second instance
    When the forced request of P has passed its expiry
    And "operator1" cancels the forced request of P
    Then I receive a problem 409 "invalidState"

  @AC_OFFB-25_AC8 @E101 @negative @OWASP-02 @BLG-err-problem
  Scenario: A caller without IATTR_M gets 403 on create, list and cancel; nothing is recorded or changed
    Given participant P was stopped only by a check that could not be performed
    When "notary1" invokes createForcedOffboardingRequest for P
    Then I receive a problem 403 "accessDenied"
    And the list of forced requests of P holds no request
    When "notary1" invokes listForcedOffboardingRequests for P
    Then I receive a problem 403 "accessDenied"
    Given "operator1" has requested a forced off-boarding of P
    When "other1" cancels the forced request of P
    Then I receive a problem 403 "accessDenied"
    And the forced request of P has state PENDING

  @AC_OFFB-25_AC8 @E101 @negative @OWASP-08 @BLG-err-problem
  Scenario: A caller without a token gets 401 on create, list and cancel
    Given participant P was stopped only by a check that could not be performed
    When createForcedOffboardingRequest for P is invoked without a token
    Then I receive a problem 401 "authenticationRequired"
    And the list of forced requests of P holds no request
    When listForcedOffboardingRequests for P is invoked without a token
    Then I receive a problem 401 "authenticationRequired"
    Given "operator1" has requested a forced off-boarding of P
    When the cancellation of the forced request of P is invoked without a token
    Then I receive a problem 401 "authenticationRequired"
    And the forced request of P has state PENDING

  @AC_OFFB-25_AC8 @E101 @negative @OWASP-08 @BLG-err-problem
  Scenario: A token with a bad signature gets 401 on create; the refusal is logged with a correlation id
    Given participant P was stopped only by a check that could not be performed
    When createForcedOffboardingRequest for P is invoked with a "tampered" token
    Then I receive a problem 401 "authenticationRequired"
    And a structured log line written during the call holds a correlation id
    And the list of forced requests of P holds no request

  @AC_OFFB-25_AC8 @D113 @negative @Q108
  Scenario: A refused forced-request call raises the refused-call counter
    Given I read the refused-call counter for operation "createForcedOffboardingRequest" and status "403"
    And participant P was stopped only by a check that could not be performed
    When "notary1" invokes createForcedOffboardingRequest for P
    Then I receive a problem 403 "accessDenied"
    And the refused-call counter for operation "createForcedOffboardingRequest" and status "403" has grown

  @AC_OFFB-25_AC9 @negative @API-38 @BLG-err-problem
  Scenario: A body not sent as application/json gives 415
    Given participant P was stopped only by a check that could not be performed
    When "operator1" invokes createForcedOffboardingRequest for P with content type "text/plain"
    Then I receive a problem 415 "unsupportedMediaType"
    And the list of forced requests of P holds no request
