Feature: Interrupted attempts and repeats (OFFB-9, OFFB-3/AC11)
  After the Offboarding mark every error ends the attempt INTERRUPTED; a repeat finishes it without running the checks again (AD-04).

  @AC_OFFB-9_AC1 @AC_OFFB-11_AC3 @AC_OFFB-9_AC7
  Scenario: One revocation fails, every credential is tried, accounts and OFFBOARDED are skipped
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID,VALID"
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    And the Identity Provider answers 503 to the revocation of credential 2 of P
    When I off-board P
    Then the response status is 201
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "revokedCredentials" is 2
    And the attempt member "failedRevocations" is 1
    And the attempt member "disabledAccounts" is 0
    And the attempt member "failedAccounts" is 0
    And the attempt member "notification" is "NOT_APPLICABLE"
    And the Identity Provider received a revocation of credential 3 of P
    And Users and Roles received no call for P
    And Onboarding was not called for P
    And the participant P has status OFFBOARDING in the Identity Provider
    And credential 2 of P has status SUSPENDED in the Identity Provider
    And Tier 1 user 1 of P is enabled in Users and Roles

  @AC_OFFB-9_AC2 @AC_OFFB-26_AC6 @AD-04
  Scenario: A repeat on an OFFBOARDING participant after passed checks does not run the checks again
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID,VALID"
    And the Identity Provider answers 503 to the revocation of credential 2 of P
    And the Identity Provider answers 503 to the revocation of credential 3 of P
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt member "revokedCredentials" is 1
    When the revocation faults of the Identity Provider for P are removed
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED
    And the attempt participant is P with status OFFBOARDED
    And the attempt has an empty checks list
    And the attempt member "revokedCredentials" is 2
    And the attempt member "failedRevocations" is 0
    And no contract manager of P was called
    And the Catalogue was not called for P

  @AC_OFFB-9_AC3 @AC_OFFB-9_AC4
  Scenario: A repeat finds every credential already REVOKED and only sets OFFBOARDED
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID"
    And the Identity Provider answers 503 when P is set to OFFBOARDED
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt member "revokedCredentials" is 2
    When the Identity Provider has recovered for P
    And I off-board P again
    Then the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 0
    And the attempt has an empty checks list
    And the Identity Provider received revocations of 0 distinct credentials of P
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-9_AC4 @C9
  Scenario: The Identity Provider refuses OFFBOARDED with 503 and the attempt is INTERRUPTED, not 500
    Given a consumer P that passes its check
    And the Identity Provider answers 503 when P is set to OFFBOARDED
    When I off-board P
    Then the response status is 201
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "notification" is "NOT_APPLICABLE"

  @AC_OFFB-9_AC5 @AD-06
  Scenario: The Identity Provider refuses OFFBOARDED with 409 although every revocation succeeded
    Given a consumer P that passes its check
    And the Identity Provider answers 409 when P is set to OFFBOARDED
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    When the Identity Provider has recovered for P
    And I off-board P again
    Then the attempt has result COMPLETED

  @AC_OFFB-9_AC6 @A25
  Scenario: A credential that someone else revoked meanwhile is skipped and not counted
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID"
    And credential 2 of P is revoked by someone else after the lists were read
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 1
    And the attempt member "failedRevocations" is 0
    And the Identity Provider received no revocation of credential 2 of P
    And the Identity Provider received a revocation of credential 1 of P

  @AC_OFFB-9_AC7 @AD-12
  Scenario: A repeat by another operator is a new attempt and the first record is unchanged
    Given a consumer P that passes its check
    And the Identity Provider answers 503 when P is set to OFFBOARDED
    When I off-board P
    Then the attempt has result INTERRUPTED
    When the Identity Provider has recovered for P
    And "operator2" off-boards P
    Then the response status is 201
    And the attempt has result COMPLETED
    And the attempt was requested by "operator2"
    When I read the attempt A1 of P
    Then the attempt has result INTERRUPTED
    And the attempt was requested by "operator1"

  @AC_OFFB-9_AC8 @D130
  Scenario: Both credentials are suspended and revoking fails: they stay SUSPENDED
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID"
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "revokedCredentials" is 0
    And the attempt member "failedRevocations" is 2
    And credential 1 of P has status SUSPENDED in the Identity Provider
    And credential 2 of P has status SUSPENDED in the Identity Provider

  @AC_OFFB-9_AC9 @A25
  Scenario: A credential still VALID after an OFFBOARDING participant is suspended first and then revoked and counted
    Given a participant P that passes every check
    And P has status OFFBOARDING
    And P holds the credentials "VALID"
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 1
    And the Identity Provider calls about P contain, in this order
      | call                  |
      | patch:SUSPENDED       |
      | patch:REVOKED         |
      | put_status:OFFBOARDED |

  @AC_OFFB-9_AC12 @m22 @AD-04
  Scenario: An OFFBOARDING participant with no recorded passed attempt gets the checks run
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 1 agreements and 0 negotiations
    And P has status OFFBOARDING
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the Identity Provider received no change for P
    And the participant P has status OFFBOARDING in the Identity Provider

  @AC_OFFB-9_AC13 @m31
  Scenario Outline: A refused revocation after the mark ends INTERRUPTED
    Given a consumer P that passes its check
    And the Identity Provider answers <code> to every revocation of P
    When I off-board P
    Then the response status is 201
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "failedRevocations" is 1

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-9_AC13 @C9 @negative
  Scenario: A refusal of the Identity Provider before the mark is a 503 and nothing changes
    Given a consumer P that passes its check
    And the Identity Provider answers 403 when P is read
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider received no change for P

  @AC_OFFB-9_AC1 @D136
  Scenario: A failed read of a credential before its revocation counts as a failed revocation
    Given a consumer P that passes its check
    And the Identity Provider answers 503 when credential 1 of P is read before its revocation
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt member "failedRevocations" is 1
    And the Identity Provider received no revocation of credential 1 of P

  @AC_OFFB-9_AC11 @AC_OFFB-11_AC18 @slow @crash
  Scenario: A crash after OFFBOARDED is set is closed by the recovery job as COMPLETED with one notice
    Given a consumer P that passes its check
    And the Identity Provider answers 200 to the status OFFBOARDED of P only after 8000 milliseconds
    When I start an off-boarding of P in the background as call A
    And I wait until the Identity Provider has received the status OFFBOARDED of P
    And the backend is killed
    And the backend has come back
    And I listen for e-mail notices from the start of the topic
    Then exactly one e-mail notice for P is published within 200 seconds
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-9_AC11 @slow @crash
  Scenario: A crash while the participant is still OFFBOARDING is closed as INTERRUPTED and no notice is published
    Given a consumer P that passes its check
    And P holds the credentials "VALID"
    And the Identity Provider holds the revocation of credential 1 of P without answering
    When I start an off-boarding of P in the background as call A
    And I wait until the Identity Provider has received a revocation of credential 1 of P
    And the backend is killed
    And the backend has come back
    And I listen for e-mail notices from the start of the topic
    Then no e-mail notice for P is published within 160 seconds
    And the participant P has status OFFBOARDING in the Identity Provider
