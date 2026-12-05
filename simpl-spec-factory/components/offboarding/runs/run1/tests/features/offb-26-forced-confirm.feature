Feature: OFFB-26 A second operator confirms a forced off-boarding, which then runs with result FORCED
  operator1 is O1 (the requester) and operator2 is O2 (the second operator) of the criteria (E101).

  Background:
    Given I am "operator1"

  @AC_OFFB-26_AC1 @E101 @D103 @D105 @E105
  Scenario: O2 confirms: FORCED, OFFBOARDED, with the request recorded
    # Fixture differs from the Given of AC1: the only agent's latest credential is SUSPENDED (not asked, so the check
    # is NOT_POSSIBLE at once) and P holds one more VALID credential, so 2 credentials are revoked. The next scenario
    # uses the exact Given of AC1 (one VALID credential, an agent that does not answer) and expects 1.
    Given participant P was stopped only by a check that could not be performed
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then I receive a 201 answer with an Offboarding body
    And the attempt result is FORCED
    And participant.status is OFFBOARDED
    And requestedBy is the subject of "operator2"
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the forced attempt answer has forcedRequest with requestedBy "operator1", confirmedBy "operator2" and the reason of the request of P
    And the answer member "revokedCredentials" is 2
    And the answer member "disabledUserIds" is ["U1"]
    And the answer member "notification" is "QUEUED"
    And the Location header is /v1/participants/{participantId}/offboardings/{offboardingId} for P and the id in the body
    And the forced request of P has confirmedBy the subject of "operator2" and offboardingId the id of the answer

  @AC_OFFB-26_AC1 @E101 @E103 @D103 @D105 @E105 @slow
  Scenario: O2 confirms when the only agent of a consumer does not answer (the Given of AC1): FORCED, all members
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-gone-{RID}.example" whose latest credential is VALID
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And an attempt for P has ended with result STOPPED as "A"
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then I receive a 201 answer with an Offboarding body
    And the attempt result is FORCED
    And participant.status is OFFBOARDED
    And requestedBy is the subject of "operator2"
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the forced attempt answer has forcedRequest with requestedBy "operator1", confirmedBy "operator2" and the reason of the request of P
    And the answer member "revokedCredentials" is 1
    And the answer member "disabledUserIds" is ["U1"]
    And the answer member "notification" is "QUEUED"
    And the forced request of P has confirmedBy the subject of "operator2" and offboardingId the id of the answer

  @AC_OFFB-26_AC2 @E101 @negative @BLG-err-problem
  Scenario: The requester cannot confirm: 409 sameOperator and nothing runs
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    When "operator1" confirms the forced request of P
    Then I receive a problem 409 "sameOperator"
    And nothing was checked or changed for P
    And the forced request of P has state PENDING

  @AC_OFFB-26_AC3 @D103
  Scenario: A check that finds something active since the request stops the forced attempt; R is CONFIRMED
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the agent of P is now VALID and its Contract Manager reports 1 agreements and 0 negotiations
    When "operator2" confirms the forced request of P
    Then I receive status 201
    And the attempt result is STOPPED
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And participant.status is ACTIVE
    And nothing was changed for P
    And the forced request of P has state CONFIRMED
    When "operator3" confirms the forced request of P
    Then I receive a problem 409 "invalidState"

  @AC_OFFB-26_AC4 @negative @BLG-err-problem
  Scenario: A CANCELLED request cannot be confirmed
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the forced request of P has been cancelled by "operator1"
    When "operator2" confirms the forced request of P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P

  @AC_OFFB-26_AC4 @negative @BLG-err-problem
  Scenario: A CONFIRMED request cannot be confirmed again
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the forced request of P has been confirmed by "operator2"
    When I note the time
    And "operator3" confirms the forced request of P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P

  @AC_OFFB-26_AC4 @D112 @E107 @slow @negative
  Scenario: An EXPIRED request cannot be confirmed
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P on the second instance
    When the forced request of P has passed its expiry
    And "operator2" confirms the forced request of P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P

  @AC_OFFB-26_AC5 @D103 @E105
  Scenario: The forced off-boarding runs the steps in the order of a COMPLETED attempt and sends one e-mail
    Given participant P was stopped only by a check that could not be performed
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then I receive status 201
    And the attempt result is FORCED
    And the status change OFFBOARDING for P came before the first change of a credential
    And every VALID credential of P was set to SUSPENDED before the first revocation
    And only the VALID and SUSPENDED credentials of P were revoked
    And account U1 was read and updated with enabled false and every other member as read
    And every account update came after the last revocation of a credential of P and before the status change OFFBOARDED
    And the status change OFFBOARDED for P came after every revocation and every account update
    And exactly 1 EmailNotification for P is published within 30 seconds

  @AC_OFFB-26_AC6 @D103
  Scenario: One revocation fails: INTERRUPTED with forcedRequest; an ordinary repeat skips the checks and completes
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    When "operator2" confirms the forced request of P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer member "failedRevocations" is 1
    And the answer member "revokedCredentials" is 1
    And the forced attempt answer has forcedRequest with requestedBy "operator1", confirmedBy "operator2" and the reason of the request of P
    When I remember the last attempt as "F"
    Given the credentials of P revoked by the last attempt are now REVOKED
    When I note the time
    And I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And no Contract Manager was called
    And checks is empty
    When I invoke getOffboarding for attempt "F" of P
    Then the answer has the members "forcedRequest"

  @AC_OFFB-26_AC7 @negative @BLG-err-problem
  Scenario Outline: The participant was set to OFFBOARDING or OFFBOARDED meanwhile: 409 invalidState, nothing runs
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider now shows P with status <status>
    When "operator2" confirms the forced request of P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @E103 @negative @BLG-err-problem
  Scenario: An attempt for P is running: 409 resourceInUse and R stays PENDING
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    And participant P has only agent "agent-a.example" whose latest credential is VALID
    And the Contract Manager on "agent-a.example" answers "slow, 1/0"
    When I start offboardParticipant for P in the background as "running"
    And "operator2" confirms the forced request of P
    Then I receive a problem 409 "resourceInUse"
    And the forced request of P has state PENDING

  @AC_OFFB-26_AC9 @E101 @negative @OWASP-02 @BLG-err-problem
  Scenario: A caller without IATTR_M gets 403, without a token 401; nothing runs
    Given participant P was stopped only by a check that could not be performed
    And "operator1" has requested a forced off-boarding of P
    When "notary1" confirms the forced request of P
    Then I receive a problem 403 "accessDenied"
    When the confirmation of the forced request of P is invoked without a token
    Then I receive a problem 401 "authenticationRequired"
    And nothing was checked or changed for P
    And the forced request of P has state PENDING
