Feature: Regressions REG-001, REG-002 and REG-003: every bug found once stays a test

  Taken over from input/regressions/features. Only step wording is adapted for the shared step library.
  The scenarios are never dropped; a scenario that contradicts a decision gets @wip and is listed in COVERAGE.md.

  Background:
    Given I am "operator1"

  # from run 5 offb11_attempt_record.feature
  @regression @REG-001 @AC_OFFB-11_AC12 @OFFB-11
  Scenario: a read gives the same values later, also after a later attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the answer is 201
    And I note the answer as "A1"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    Then the answer is 201
    When I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  # from run 5 offb26_forced_confirm.feature
  @regression @REG-001 @D156 @OFFB-26
  Scenario: the confirmation answer equals the attempt as read
    Given participant P is ACTIVE
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And I note the answer as "F"
    When I read the attempt "F" of P
    Then the answer is 200
    And the attempt read equals "F" in every member except notification

  # from run 5 offb09_interrupted.feature
  @regression @REG-001 @AC_OFFB-9_AC2 @AC_OFFB-9_AC7 @E124 @OFFB-9
  Scenario: the repeat after an interruption skips the checks, revokes what is left and completes
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c3" of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And I note the answer as "A1"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And "operator2" off-boards P
    Then the answer is 201
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And checks is empty
    And revokedCredentials is 2
    And failedRevocations is 0
    And requestedBy is the subject of "operator2"
    And the attempt has a new id other than "A1"
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And PATCH "REVOKED" was sent only for the credentials "c2, c3" of P
    When I read the attempt "A1" of P
    Then the answer is 200
    And result is "INTERRUPTED"
    And the attempt read equals "A1" in every member except notification

  # from run 5 offb03_refusals.feature
  @regression @REG-002 @AC_OFFB-3_AC15 @D134 @E123 @slow @negative @OFFB-3
  Scenario: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 500 when P is set to OFFBOARDING and reading P back fails on every try
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given reading P back works again and shows ACTIVE
    When I wait 30 seconds
    Then no attempt record of P is logged
    When I off-board P
    Then the answer is not refused with "resourceInUse"

  # from run 5 offb09_interrupted.feature
  @regression @REG-002 @AC_OFFB-9_AC11 @Q107 @E123 @slow @OFFB-9
  Scenario: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDING for P
    And I wait 3 seconds
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    Then an attempt record of P with result "INTERRUPTED" and recovered true is logged
    And no EmailNotification for P is published within 5 seconds

  # from run 5 x_ui_accessibility.feature
  @regression @REG-003 @ui @a11y @NFR-10 @D129 @E109
  Scenario: the participant list SC1 has no WCAG 2.1 AA violation
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation


  # from run 6 fuzzing, reproduced by hand on 9 Dec 2026
  @regression @REG-004 @D120 @AD-15
  Scenario: a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?states=PENDING" with the header "Content-Type" set to "multipart/form-data"
    Then the answer is 400 in the problem form

  @regression @REG-005 @AC_OFFB-9_AC11 @Q107 @slow @docker
  Scenario: open attempts whose status cannot be read do not hold back the recovery of a newer attempt
    Given the calls go to the lock-test backend
    And the store holds 25 older open attempts whose participant the Identity Provider does not know
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 60 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    Then the attempt of P has an end entry within 90 seconds
    And an attempt record of P with result "COMPLETED" and recovered true is logged
