Feature: The Tier 1 accounts recorded by Onboarding are disabled (OFFB-10)

  @AC_OFFB-10_AC1 @AC_OFFB-10_AC2 @AC_OFFB-10_AC11 @D105 @A27
  Scenario: Only the recorded accounts are disabled, whole and with enabled false
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 2 Tier 1 accounts for "P"
    And Users and Roles holds 1 enabled accounts of the organization of "P" that Onboarding did not record
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt counts are 1 revoked, 0 failed revocations, 2 disabled accounts and 0 failed accounts
    And the attempt lists the disabled accounts 1,2 of "P"
    And Onboarding was asked for the accounts of "P" with a service token with the scope "tier1Users:read"
    And account 1 of "P" was read and updated once with enabled false by "operator1"
    And account 2 of "P" was read and updated once with enabled false by "operator1"
    And account 1 of "P" is disabled in Users and Roles
    And account 2 of "P" is disabled in Users and Roles
    And other account 1 of "P" is still enabled in Users and Roles
    And the accounts of "P" were disabled before the status OFFBOARDED was set
    And the status changes and credential changes of "P" are in order
      | step            |
      | PUT OFFBOARDING |
      | PATCH SUSPENDED |
      | PATCH REVOKED   |
      | PUT OFFBOARDED  |

  @AC_OFFB-10_AC5 @negative @D105
  Scenario: Onboarding that cannot be read interrupts the attempt and no account is touched
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding answers 503 to the read of the Tier 1 accounts of "P"
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt counts are 1 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And Users and Roles received no call for the accounts of "P"

  @AC_OFFB-10_AC6 @D105
  Scenario: No recorded account: no call to Users and Roles and the attempt completes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded no Tier 1 account for "P"
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt counts are 1 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And the attempt lists no disabled account
    And Users and Roles received no call for the accounts of "P"

  @AC_OFFB-10_AC7 @negative @OWASP-04
  Scenario: Accounts are never matched by organisation name
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    And Users and Roles holds 2 enabled accounts of the organization of "P" that Onboarding did not record
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And other account 1 of "P" is still enabled in Users and Roles
    And other account 2 of "P" is still enabled in Users and Roles
    And Users and Roles received no search by organization

  @AC_OFFB-10_AC8
  Scenario: A recorded account that is already disabled is read, not written, and not listed
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 2 Tier 1 accounts for "P"
    And Tier 1 account 1 of "P" is already disabled
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And account 1 of "P" was updated 0 times
    And the attempt lists the disabled accounts 2 of "P"
    And the attempt counts are 1 revoked, 0 failed revocations, 1 disabled accounts and 0 failed accounts
    And account 1 of "P" is disabled in Users and Roles

  @AC_OFFB-10_AC9
  Scenario: The accounts are kept and not deleted
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And no account of "P" was deleted

  @AC_OFFB-10_AC10 @negative
  Scenario: A recorded account that Users and Roles no longer knows counts as done
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 2 Tier 1 accounts for "P"
    And Tier 1 account 2 of "P" is unknown to Users and Roles
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt lists the disabled accounts 1 of "P"
    And the attempt counts are 1 revoked, 0 failed revocations, 1 disabled accounts and 0 failed accounts
