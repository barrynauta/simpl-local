Feature: Regression scenarios kept in every suite (input/regressions)

  Background:
    Given I am "operator1"

  # REG-001 Timestamps: an answer carries the same instant a later read returns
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


  # REG-002 The recovery job logs the attempt record it closes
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
  @regression @REG-002 @AC_OFFB-9_AC11 @Q107 @E123 @slow @docker @OFFB-9
  Scenario: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDING for P
    And I wait 3 seconds
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    Then an attempt record of P with result "INTERRUPTED" and recovered true is logged
    And no EmailNotification for P is published within 5 seconds


  # REG-003 The status filter of the participant list has its visible text in its accessible name
  # from run 5 x_ui_accessibility.feature
  @regression @REG-003 @ui @a11y @NFR-10 @D129 @E109
  Scenario: the participant list SC1 has no WCAG 2.1 AA violation
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
    And in the UI the axe rule "label-content-name-mismatch", enabled by its id, reports no violation
    And in the UI the accessible name of the status filter button contains its visible text


  # REG-004 A malformed Content-Type on a read answers 400, not 500
  # from run 6 fuzzing, reproduced by hand on 9 Dec 2026
  @regression @REG-004 @D120 @D161 @AD-15
  Scenario: a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?states=PENDING" with the header "Content-Type" set to "multipart/form-data"
    Then the answer is 400 with problem type "invalidInput"


  # REG-005 Open attempts that cannot be closed do not hold back the recovery of newer ones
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


  # REG-006 (run 7): a store lost while a transaction opens answers 503, never 500
  @regression @REG-006 @AC_OFFB-11_AC18 @Q104 @E115 @docker @slow @negative
  Scenario: REG-006 the store is lost after the changes: 503, and the recovery job writes the record later
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the store is stopped
    And the background call has answered
    Then the answer is 503 with problem type "dependencyUnavailable"
    When the store is started again
    Then an attempt record of P with result "COMPLETED" and recovered true is logged within 160 seconds
