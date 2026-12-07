Feature: OFFB-10 Offboarding service disables the participant's Tier 1 accounts on the governance authority agent
  Onboarding (D105) and Users and Roles (E102) are stubs; the accounts disabled are exactly the recorded user ids.

  Background:
    Given I am "operator1"

  @AC_OFFB-10_AC1 @D105 @D103 @E101 @E102
  Scenario: The two recorded accounts are read and disabled; an unrecorded account of the same organisation is left
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has organization "ACME Corp {RID}"
    And Onboarding has recorded the Tier 1 accounts "U1, U2" for P
    And Users and Roles holds account U3 with organisation "ACME Corp {RID}" that Onboarding did not record for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And Onboarding was called for P
    And the Tier 1 account read calls for P carry a service token with scope "tier1Users:read"
    And account U1 was read and updated with enabled false and every other member as read
    And account U2 was read and updated with enabled false and every other member as read
    And the account update calls for P carry a service token with scope "user:disable"
    And account U3 was not touched
    And the attempt result is COMPLETED
    And the answer member "disabledAccounts" is 2
    And the answer member "disabledUserIds" is ["U1", "U2"]
    And the answer member "failedAccounts" is 0

  @AC_OFFB-10_AC2 @D103
  Scenario: Every recorded account is disabled before OFFBOARDED is set
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1, U2" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And Users and Roles received an update for accounts U1 and U2
    And the status change OFFBOARDED for P came after every revocation and every account update

  @AC_OFFB-10_AC3 @D103
  Scenario: One account update fails: both are tried, INTERRUPTED with exact counts, no OFFBOARDED, no e-mail
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1, U2" for P
    And Users and Roles answers "503" to the update of account U2 of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And Users and Roles received an update for accounts U1 and U2
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer member "disabledAccounts" is 1
    And the answer member "disabledUserIds" is ["U1"]
    And the answer member "failedAccounts" is 1
    And the Identity Provider received no status change OFFBOARDED for P
    And no EmailNotification for P is published

  @AC_OFFB-10_AC4 @D103
  Scenario: The repeat disables the account that failed and completes
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1, U2" for P
    And Users and Roles answers "503" to the update of account U2 of P
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And in Users and Roles account U1 of P is now disabled
    And Users and Roles accepts the update of account U2 of P again
    And the credentials of P revoked by the last attempt are now REVOKED
    When I note the time
    And I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the answer member "disabledUserIds" is ["U2"]
    And participant.status is OFFBOARDED
    And account U2 was read and updated with enabled false and every other member as read

  @AC_OFFB-10_AC5 @D105 @D103
  Scenario: Onboarding answers 503 to the read of the recorded ids: INTERRUPTED, no update
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding answers "503" to the read of the Tier 1 accounts of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And Users and Roles received no update
    And the answer member "disabledAccounts" is 0

  @AC_OFFB-10_AC6 @D105 @D103
  Scenario: No recorded account: Users and Roles is not called, COMPLETED
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded no Tier 1 account for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And Users and Roles was not called
    And the attempt result is COMPLETED
    And the answer member "disabledAccounts" is 0
    And the answer member "disabledUserIds" is empty

  @AC_OFFB-10_AC7 @D103
  Scenario: Accounts are never matched by organisation name
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has organization "ACME Corp"
    And Users and Roles holds account U3 with organisation "ACME Corp" that Onboarding did not record for P
    And Users and Roles holds account U4 with organisation "acme corp" that Onboarding did not record for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And account U3 was not touched
    And account U4 was not touched
    And Users and Roles received no search for users

  @AC_OFFB-10_AC8 @D103
  Scenario: An account already disabled gets no update and is not listed
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And in Users and Roles account U1 of P is already disabled
    When I invoke offboardParticipant for P
    Then I receive status 201
    And account U1 was read
    And account U1 received no update
    And the answer member "disabledUserIds" is empty
    And the attempt result is COMPLETED

  @AC_OFFB-10_AC9 @D103
  Scenario: Disabled accounts are not deleted
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And account U1 was read and updated with enabled false and every other member as read
    And no account was deleted

  @AC_OFFB-10_AC10 @D103
  Scenario: A recorded id that Users and Roles no longer knows counts as done
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U5" for P
    And Users and Roles no longer knows account U5 of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the answer member "disabledUserIds" is empty
    And the answer member "failedAccounts" is 0

  @AC_OFFB-10_AC11 @D103 @OWA-API3
  Scenario: The update keeps roles, names, user name and e-mail as read
    Given participant P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    And in Users and Roles account U1 of P has roles "R1, R2", first name, last name, user name and e-mail set
    When I invoke offboardParticipant for P
    Then I receive status 201
    And account U1 was read and updated with enabled false and every other member as read
