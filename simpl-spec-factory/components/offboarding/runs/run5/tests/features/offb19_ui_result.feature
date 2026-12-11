@ui @OFFB-19 @D129 @E109
Feature: OFFB-19 [UI] The Governance Authority sees the result of an off-boarding attempt

  # Gherkin only: step 60 adds the browser steps (features/steps/ui_steps.py holds placeholders).

  @AC_OFFB-19_AC1
  Scenario: a COMPLETED answer
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 with result COMPLETED
    Then in the UI I see the completed text
    And in the UI P is shown with status Offboarded

  @AC_OFFB-19_AC2
  Scenario: a STOPPED answer with a FAILED contract check
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with ACTIVE_CONTRACTS FAILED and activeCount 2
    Then in the UI I see the stopped text and that the contract check failed with 2 active items
    And in the UI P is shown with status Active

  @AC_OFFB-19_AC3
  Scenario: a NOT_POSSIBLE check is shown as not performed
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with a NOT_POSSIBLE check
    Then in the UI I see that this check could not be performed, distinct from a failed check

  @AC_OFFB-19_AC4
  Scenario: two FAILED checks are shown together
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with both checks FAILED
    Then in the UI I see both failed checks with their activeCount

  @AC_OFFB-19_AC5
  Scenario: an INTERRUPTED answer
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 with result INTERRUPTED
    Then in the UI I see the interrupted text
    And in the UI P is shown with status Offboarding and the repeat action

  @AC_OFFB-19_AC6
  Scenario: the repeat asks for confirmation first
    Given in the UI P is shown with status Offboarding and the repeat action
    When in the UI I choose repeat off-boarding
    Then in the UI I see the confirmation dialog and no call is made before I confirm
    And in the UI after confirming one POST is sent and I see the new result

  @AC_OFFB-19_AC7
  Scenario: a NOT_APPLICABLE check is not shown as failed
    Given in the UI the answer is 201 with a NOT_APPLICABLE check
    When in the UI I see the result
    Then in the UI that check is not shown as failed or not possible

  @AC_OFFB-19_AC8
  Scenario: 409 invalidState
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 409 invalidState
    Then in the UI I see that the off-boarding is not allowed for P
    And in the UI P is shown with its status as read from the Identity Provider

  @AC_OFFB-19_AC9
  Scenario: 409 resourceInUse
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 409 resourceInUse
    Then in the UI I see that another off-boarding of P is running
    And in the UI the call is not sent again by itself

  @AC_OFFB-19_AC10
  Scenario: 403, 404, 500 and 503
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 403, 404, 500 or 503
    Then in the UI I see the matching error text
    And in the UI for 403, 500 and 503 P is shown with its status read again
    And in the UI for 404 P is no longer listed and closing from the detail page leads to the list

  @AC_OFFB-19_AC11
  Scenario: the list shows the current status after an attempt
    Given in the UI an off-boarding attempt for P has ended
    When in the UI I return to the participant list
    Then in the UI P is shown with its current status as read from the Identity Provider

  @AC_OFFB-19_AC12
  Scenario: COMPLETED with NO_ADDRESS
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 COMPLETED with notification NO_ADDRESS
    Then in the UI I see that no e-mail was sent and I must inform P another way
    And in the UI I see the counts of revoked credentials and disabled accounts

  @AC_OFFB-19_AC13
  Scenario: 401 authenticationRequired
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 401
    Then in the UI I see that my session has ended, without a status line for P
    And in the UI closing it leads to the login
    And in the UI the call is not sent again by itself

  @AC_OFFB-19_AC14
  Scenario: 400, 406 and unknown answers
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 400, 406 or an answer the UI does not know
    Then in the UI I see the matching text, or the text for an unexpected answer
    And in the UI P is shown with its status read again
    And in the UI the call is not sent again by itself

  @AC_OFFB-19_AC15 @slow
  Scenario: no answer within 75 seconds
    Given in the UI I have confirmed the off-boarding of P
    When in the UI no answer arrives within 75 seconds or the connection fails
    Then in the UI I see that no answer was received and I should wait a minute
    And in the UI P is shown with its status read again
    And in the UI the call is not sent again by itself

  @AC_OFFB-19_AC16
  Scenario: 409 invalidState text matches what was read
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 409 invalidState and P read again is OFFBOARDED, the authority or neither
    Then in the UI I see the matching text, never taken from the problem detail

  @AC_OFFB-19_AC17
  Scenario: an error with P OFFBOARDING offers the repeat
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is an error and P read again is OFFBOARDING
    Then in the UI P is shown with status Offboarding and the repeat action
    And in the UI choosing it opens the repeat confirmation without a call

  @AC_OFFB-19_AC18
  Scenario: the STOPPED advice matches the outcomes
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with FAILED, NOT_POSSIBLE or both
    Then in the UI I see the inform text, the wait text, or both, as matches the outcomes
