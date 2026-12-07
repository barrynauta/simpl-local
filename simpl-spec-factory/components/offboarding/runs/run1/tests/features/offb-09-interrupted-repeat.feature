Feature: OFFB-9 An interrupted off-boarding can be repeated until the participant is Offboarded
  The Identity Provider stub follows the status the service sets; between two attempts the test moves the
  credentials the first attempt changed to their new status (D103).

  Background:
    Given I am "operator1"

  @AC_OFFB-9_AC1 @D103
  Scenario: One revocation fails: every credential is tried, accounts and OFFBOARDED are skipped, INTERRUPTED
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 3 VALID credentials
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And 3 credentials of P were set to REVOKED
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer member "revokedCredentials" is 2
    And the answer member "failedRevocations" is 1
    And the answer member "disabledAccounts" is 0
    And the answer member "disabledUserIds" is empty
    And the answer member "failedAccounts" is 0
    And Onboarding was not called for P
    And Users and Roles received no update
    And the Identity Provider received no status change OFFBOARDED for P
    And the answer member "notification" is "NOT_APPLICABLE"
    And credential 2 of P was set to SUSPENDED

  @AC_OFFB-9_AC2 @D103
  Scenario: A repeat on a participant in OFFBOARDING skips the checks and revokes the two credentials still SUSPENDED
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 3 VALID credentials
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    And the Identity Provider answers "503" when credential 3 of P is set to REVOKED
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And the credentials of P revoked by the last attempt are now REVOKED
    When I note the time
    And I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And participant.status is OFFBOARDED
    And checks is empty
    And the answer member "revokedCredentials" is 2
    And the answer member "failedRevocations" is 0
    And only the VALID and SUSPENDED credentials of P were revoked
    And no Contract Manager was called
    And the Catalogue was not called for P

  @AC_OFFB-9_AC3 @D103
  Scenario: A repeat when every credential is already REVOKED or EXPIRED: no revocation, COMPLETED
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "503" when P is set to OFFBOARDED
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And every credential of P is REVOKED or EXPIRED
    And the Identity Provider answers "ok" when P is set to OFFBOARDED
    When I note the time
    And I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And participant.status is OFFBOARDED
    And the answer member "revokedCredentials" is 0
    And no credential of P was changed
    And the Identity Provider received the status change OFFBOARDED for P

  @AC_OFFB-9_AC4 @D103
  Scenario: The Identity Provider answers 503 to OFFBOARDED: 201 INTERRUPTED, not 500, and the attempt is recorded
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "503" when P is set to OFFBOARDED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    When I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And the attempt result is INTERRUPTED

  @AC_OFFB-9_AC5 @D103
  Scenario: The Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, and a repeat can still complete
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "409" when P is set to OFFBOARDED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    Given the Identity Provider answers "ok" when P is set to OFFBOARDED
    And the credentials of P revoked by the last attempt are now REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED

  @AC_OFFB-9_AC6 @D103
  Scenario: A credential revoked by someone else meanwhile does not interrupt and is not counted
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "already" when credential 2 of P is set to REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the answer member "revokedCredentials" is 1
    And the answer member "failedRevocations" is 0

  @AC_OFFB-9_AC7 @D103 @E101
  Scenario: A repeat by a second operator is a new attempt; the first keeps its values
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And the credentials of P revoked by the last attempt are now REVOKED
    When "operator2" invokes offboardParticipant for P
    Then I receive status 201
    And the attempt id differs from attempt "A1"
    And requestedBy is the subject of "operator2"
    When I invoke getOffboarding for attempt "A1" of P
    Then I receive status 200
    And the answer equals attempt "A1" in every member except notification

  @AC_OFFB-9_AC8 @D103
  Scenario: Every revocation fails: both credentials stay SUSPENDED, INTERRUPTED with exact counts
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "503" to every revocation of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer member "revokedCredentials" is 0
    And the answer member "failedRevocations" is 2
    And 2 credentials of P were set to SUSPENDED

  @AC_OFFB-9_AC9 @D103
  Scenario: A repeat first suspends a credential still VALID, then revokes it
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 1 VALID credentials
    And the Identity Provider answers "503" when credential 1 of P is set to SUSPENDED
    And the Identity Provider answers "503" when credential 1 of P is set to REVOKED
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And the credentials of P revoked by the last attempt are now REVOKED
    When I note the time
    And I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the answer member "revokedCredentials" is 1
    And every VALID credential of P was set to SUSPENDED before the first revocation

  @AC_OFFB-9_AC10 @D103 @Q103
  Scenario: 150 VALID credentials are read in pages of 100, suspended and revoked
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 150 VALID credentials
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the answer member "revokedCredentials" is 150
    And the VALID credentials of P were read in 2 pages of at most 100
    And the credentials of P were listed with status VALID and then SUSPENDED, pageSize 100
    And 150 credentials of P were set to SUSPENDED
    And 150 credentials of P were set to REVOKED

  @AC_OFFB-9_AC11 @E108 @E107 @E105 @D103 @Q107 @NFR-07 @slow @fault
  Scenario: A crash after OFFBOARDED was set: the recovery job writes COMPLETED, recovered, and releases the e-mail
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "hang-applied" when P is set to OFFBOARDED
    When I start offboardParticipant for P in the background as "doomed"
    And the Identity Provider has received the status change OFFBOARDED for P
    And the backend container is killed
    And the backend container is started again and ready
    And I find the attempt of P from the reason of its credential changes
    Then reading the last attempt of P within 150 seconds gives result COMPLETED with recovered true and counts 0
    And exactly 1 EmailNotification for P is published within 30 seconds

  @AC_OFFB-9_AC11 @E108 @E107 @E105 @D103 @Q107 @NFR-07 @slow @fault
  Scenario: A crash with the participant left in OFFBOARDING: the recovery job writes INTERRUPTED, recovered, no e-mail
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "hang" to every revocation of P
    When I start offboardParticipant for P in the background as "doomed"
    And the Identity Provider has received the status change OFFBOARDING for P
    And I wait 2 seconds
    And the backend container is killed
    And the backend container is started again and ready
    And I find the attempt of P from the reason of its credential changes
    Then reading the last attempt of P within 150 seconds gives result INTERRUPTED with recovered true and counts 0
    And no EmailNotification for P is published

  @AC_OFFB-9_AC12 @D103
  Scenario: OFFBOARDING without a recorded passed attempt: the checks run and a FAILED check stops
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has status OFFBOARDING
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the attempt result is STOPPED
    And no credential of P was changed
    And the Identity Provider received no status change for P
    And Onboarding was not called for P
    And Users and Roles received no update
    And participant.status is OFFBOARDING

  @AC_OFFB-9_AC13 @D103
  Scenario: The Identity Provider refuses the revocations with 403: INTERRUPTED, counted as failed
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "403" to every revocation of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer member "failedRevocations" is 2

  @AC_OFFB-9_AC13 @D103 @negative
  Scenario: The same refusal on the read of P, before the Offboarding mark: 503 and nothing changes
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "401" to the read of P
    When I invoke offboardParticipant for P
    Then I receive a problem 503 "dependencyUnavailable"
    And nothing was changed for P
