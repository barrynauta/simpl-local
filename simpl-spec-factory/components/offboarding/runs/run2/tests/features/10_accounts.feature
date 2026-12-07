Feature: Tier 1 accounts are disabled (OFFB-10)

  @AC_OFFB-10_AC1 @AC_OFFB-10_AC2 @AC_OFFB-10_AC11 @D105 @D116
  Scenario: Exactly the recorded accounts are disabled, with every other member kept
    Given a consumer participant P that can be off-boarded
    And P has the organization "ACME Corp"
    And Onboarding has recorded 2 Tier 1 user ids
    And Users and Roles holds an enabled account that Onboarding did not record, with the organisation of P
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field disabledAccounts equal to 2
    And the attempt has field disabledUserIds equal to ["{U1}", "{U2}"]
    And the attempt has field failedAccounts equal to 0
    And the read of the recorded Tier 1 user ids carries a service token with scope tier1Users:read
    And the account calls carry the own token with scope user:disable and the user id of operator1 in X-Simpl-Operator-Id
    And Tier 1 account 1 was read and written back with enabled false and every other member as read
    And Tier 1 account 2 was read and written back with enabled false and every other member as read
    And Tier 1 account 1 is disabled
    And Tier 1 account 2 is disabled
    And the unrecorded account is still enabled and was never read or written
    And every account was disabled before P was set to OFFBOARDED

  @AC_OFFB-10_AC3 @AC_OFFB-10_AC4 @D105 @D103
  Scenario: One account fails: INTERRUPTED, no e-mail, and the repeat disables the rest
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 2 Tier 1 user ids
    And Tier 1 account 2 cannot be disabled because Users and Roles answers 503
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And a PUT to Users and Roles was sent for Tier 1 account 1
    And a PUT to Users and Roles was sent for Tier 1 account 2
    And the attempt has field disabledAccounts equal to 1
    And the attempt has field disabledUserIds equal to ["{U1}"]
    And the attempt has field failedAccounts equal to 1
    And the status changes of P were, in order: OFFBOARDING
    And the attempt has field notification equal to "NOT_APPLICABLE"
    And no EmailNotification for P is published
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field disabledUserIds equal to ["{U2}"]
    And the recorded attempt has participant status OFFBOARDED
    And Tier 1 account 2 is disabled

  @AC_OFFB-10_AC5 @D105
  Scenario: Onboarding unavailable gives INTERRUPTED and no account call
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 1 Tier 1 user ids
    And Onboarding answers 503
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And no call went to Users and Roles at all
    And the attempt has field disabledAccounts equal to 0

  @AC_OFFB-10_AC6 @D105
  Scenario: No recorded account is not an error
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded no Tier 1 user id
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And no call went to Users and Roles at all
    And the attempt has field disabledAccounts equal to 0
    And the attempt has field disabledUserIds equal to []

  @AC_OFFB-10_AC7 @D105
  Scenario: Accounts are never matched by organisation name
    Given a consumer participant P that can be off-boarded
    And P has the organization "ACME Corp"
    And Users and Roles holds an enabled account that Onboarding did not record, with the organisation of P
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the unrecorded account is still enabled and was never read or written
    And no account search was made

  @AC_OFFB-10_AC8 @D105
  Scenario: A recorded account that is already disabled gets no PUT
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 2 Tier 1 user ids
    And Tier 1 account 1 is already disabled
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And no account call was made for Tier 1 account 1
    And Tier 1 account 1 is disabled
    And the attempt has field disabledUserIds equal to ["{U2}"]
    And the attempt has field disabledAccounts equal to 1

  @AC_OFFB-10_AC9 @D105
  Scenario: Disabled accounts still exist
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 1 Tier 1 user ids
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And Tier 1 account 1 is disabled

  @AC_OFFB-10_AC10 @D105
  Scenario: A recorded account that Users and Roles no longer knows counts as done
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 1 Tier 1 user ids
    And Tier 1 account 1 is unknown to Users and Roles
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field disabledUserIds equal to []
    And the attempt has field disabledAccounts equal to 0
    And the attempt has field failedAccounts equal to 0
