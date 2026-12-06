Feature: Tier 1 accounts of the participant are disabled (OFFB-10)
  The accounts are exactly the user ids Onboarding recorded; each is read, written back whole with enabled false, with the service token (AD-21).

  @AC_OFFB-10_AC1 @AC_OFFB-10_AC2 @AC_OFFB-10_AC7 @A27 @D105
  Scenario: Recorded accounts are disabled before OFFBOARDED and unrecorded accounts are never touched
    Given a consumer P that passes its check
    And Onboarding has recorded 2 Tier 1 users for P, all enabled
    And Users and Roles holds an enabled account X3 of the same organization that Onboarding did not record for P
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "disabledAccounts" is 2
    And the attempt disabled the Tier 1 users "1,2" of P
    And the attempt member "failedAccounts" is 0
    And Tier 1 user 1 of P is disabled in Users and Roles
    And Tier 1 user 2 of P is disabled in Users and Roles
    And the foreign account X3 of P is still enabled
    And Users and Roles received no search for users
    And every update of a Tier 1 user of P comes before the status OFFBOARDED
    And the updates of Tier 1 users of P carry the operator id of "operator1" in the header X-Simpl-Operator-Id and a service token with scope "user:disable"

  @AC_OFFB-10_AC3 @AC_OFFB-10_AC4 @AC_OFFB-11_AC3
  Scenario: One account cannot be disabled, the attempt is INTERRUPTED and a repeat finishes it
    Given a consumer P that passes its check
    And Onboarding has recorded 2 Tier 1 users for P, all enabled
    And Users and Roles answers 503 when Tier 1 user 2 of P is updated
    And I listen for e-mail notices
    When I off-board P
    Then the response status is 201
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "disabledAccounts" is 1
    And the attempt disabled the Tier 1 users "1" of P
    And the attempt member "failedAccounts" is 1
    And Users and Roles received an update for Tier 1 user 1 of P
    And the participant P has status OFFBOARDING in the Identity Provider
    And no e-mail notice for P is published within 5 seconds
    When Users and Roles can update Tier 1 user 2 of P again
    And I off-board P again
    Then the attempt has result COMPLETED
    And the attempt disabled the Tier 1 users "2" of P
    And the attempt participant is P with status OFFBOARDED
    And Tier 1 user 2 of P is disabled in Users and Roles

  @AC_OFFB-10_AC5
  Scenario: Onboarding cannot be read, so the account step fails and the attempt is INTERRUPTED
    Given a consumer P that passes its check
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    And Onboarding answers 503 when the Tier 1 users of P are read
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "disabledAccounts" is 0
    And Users and Roles received no call for P

  @AC_OFFB-10_AC6 @D105
  Scenario: No recorded Tier 1 user is not an error
    Given a consumer P that passes its check
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "disabledAccounts" is 0
    And the attempt member "disabledUserIds" is []
    And Users and Roles received no call at all

  @AC_OFFB-10_AC8
  Scenario: An account that is already disabled is not written and not listed
    Given a consumer P that passes its check
    And Onboarding has recorded 2 Tier 1 users for P, all enabled
    And Tier 1 user 1 of P is already disabled
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt disabled the Tier 1 users "2" of P
    And Users and Roles received no update for Tier 1 user 1 of P

  @AC_OFFB-10_AC9
  Scenario: Accounts are disabled, not deleted
    Given a consumer P that passes its check
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    When I off-board P
    Then the attempt has result COMPLETED
    And Users and Roles received no deletion
    And Tier 1 user 1 of P is disabled in Users and Roles

  @AC_OFFB-10_AC10
  Scenario: A recorded user id that Users and Roles does not know counts as done
    Given a consumer P that passes its check
    And Onboarding has recorded 2 Tier 1 users for P, all enabled
    And Users and Roles does not know Tier 1 user 2 of P
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt disabled the Tier 1 users "1" of P
    And the attempt member "failedAccounts" is 0

  @AC_OFFB-10_AC11 @M1
  Scenario: The account is written back whole: only enabled changes
    Given a consumer P that passes its check
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    When I off-board P
    Then the attempt has result COMPLETED
    And the update of Tier 1 user 1 of P keeps its roles and names and sets enabled to false
