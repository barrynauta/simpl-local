@ui
Feature: The result of an off-boarding attempt is shown (OFFB-19)
  # Run in the browser by ./run.sh ui (steps in features/steps/ui_steps.py); the UI verdict rests on this run (D129).
  # Texts named in the scenarios are the keys of specs/ux/texts.json as the UI stories name them.

  @AC_OFFB-19_AC1 @ui
  Scenario: COMPLETED shows the completed text
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result COMPLETED
    Then I see the completed text
    And P is shown with status Offboarded

  @AC_OFFB-19_AC2 @ui
  Scenario: STOPPED with a FAILED contract check shows the active count
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result STOPPED and the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    Then I see the stopped text
    And I see that the contract check failed with 2 active items
    And P is shown with status Active

  @AC_OFFB-19_AC3 @ui
  Scenario: A NOT_POSSIBLE check is shown apart from a failed one
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE
    Then I see that this check could not be performed, distinct from a check that failed with active items

  @AC_OFFB-19_AC4 @ui
  Scenario: Two FAILED checks are shown together
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result STOPPED and both checks have outcome FAILED
    Then I see both failed checks with their activeCount at the same time

  @AC_OFFB-19_AC5 @ui
  Scenario: INTERRUPTED shows the interrupted text and the repeat action
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result INTERRUPTED
    Then I see the interrupted text
    And P is shown with status Offboarding and the repeat off-boarding action

  @AC_OFFB-19_AC6 @ui
  Scenario: The repeat action asks for confirmation first
    Given participant P is shown with status Offboarding and the repeat off-boarding action
    When I choose repeat off-boarding
    Then I see the confirmation dialog first, and no call is made before I confirm
    And once I confirm, the UI sends POST /v1/participants/{participantId}/offboardings for P
    And I see the result of the new attempt

  @AC_OFFB-19_AC7 @ui
  Scenario: A NOT_APPLICABLE check is not shown as failed
    Given the answer is 201 with a check of outcome NOT_APPLICABLE
    When I see the result
    Then that check is not shown as failed or as not possible

  @AC_OFFB-19_AC8 @ui
  Scenario: 409 invalidState shows that the off-boarding is not allowed
    Given I have confirmed the off-boarding of participant P
    When the answer is 409 with problem type urn:problem-type:simpl:offboarding:invalidState
    Then I see an error text that the off-boarding is not allowed for P
    And P is shown with its status as read from the Identity Provider

  @AC_OFFB-19_AC9 @ui
  Scenario: 409 resourceInUse shows that another off-boarding runs and the call is not repeated
    Given I have confirmed the off-boarding of participant P
    When the answer is 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse
    Then I see an error text that another off-boarding of P is running
    And the UI does not send the call again by itself

  @AC_OFFB-19_AC10 @ui
  Scenario: 403, 404, 500 and 503 show a matching error text
    Given I have confirmed the off-boarding of participant P
    When the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable
    Then I see an error text matching the answer
    And for 403, 500 and 503, P is shown with its status as read again from the Identity Provider
    And for 404, P is no longer shown in the participant list, and when I started from the detail page of P, closing the error takes me to the participant list

  @AC_OFFB-19_AC11 @ui
  Scenario: The list shows the current status after any attempt
    Given an off-boarding attempt for participant P has ended with any result
    When I return to the participant list
    Then P is shown with its current status as read from the Identity Provider, not with the status from before the attempt

  @AC_OFFB-19_AC12 @ui
  Scenario: COMPLETED with NO_ADDRESS tells the operator to inform P another way
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result COMPLETED and notification NO_ADDRESS
    Then I see that no e-mail was sent to P and that I must inform P another way
    And I see how many credentials were revoked and how many accounts were disabled in this attempt

  @AC_OFFB-19_AC13 @ui
  Scenario: 401 shows that the session has ended
    Given I have confirmed the off-boarding of participant P
    When the answer is 401 authenticationRequired
    Then I see the text that my session has ended, without a status line for P
    And closing it leads to the existing login of the frontend
    And the UI does not send the call again by itself

  @AC_OFFB-19_AC14 @ui
  Scenario: Unknown or mismatching answers show the unexpected-answer text
    Given I have confirmed the off-boarding of participant P
    When the answer is 400, 406, or an answer the UI does not know
    Then I see the error text for invalid input only for a 400 with problem type invalidInput, and the text for a format that cannot be answered only for a 406 with problem type notAcceptable
    And for a 400 or 406 with another problem type, and for every other answer the UI does not know, I see the text for an unexpected answer
    And P is shown with its status as read again from the Identity Provider
    And the UI does not send the call again by itself

  @AC_OFFB-19_AC15 @ui @slow
  Scenario: No answer within 75 seconds shows the wait text
    Given I have confirmed the off-boarding of participant P
    When no answer arrives within 75 seconds, or the connection fails
    Then I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status
    And P is shown with its status as read again from the Identity Provider
    And the UI does not send the call again by itself

  @AC_OFFB-19_AC16 @ui
  Scenario: The 409 invalidState text follows what was read, not the problem detail
    Given I have confirmed the off-boarding of participant P
    When the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither
    Then I see the text that P is already offboarded, the text that P is the governance authority, or the general text that the off-boarding is not allowed in its current status, as matches what was read
    And the text is never taken from the detail of the problem answer

  @AC_OFFB-19_AC17 @ui
  Scenario: An error with P at OFFBOARDING offers the repeat action
    Given I have confirmed the off-boarding of participant P
    When the answer is an error and reading P again gives status OFFBOARDING
    Then the error state shows P with status Offboarding and offers repeat off-boarding
    And choosing it opens the repeat confirmation; no call is made before I confirm

  @AC_OFFB-19_AC18 @ui
  Scenario: The follow-up texts match the check outcomes
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check
    Then I see only the text that tells me to inform the participant of what was found, only the text that tells me to wait and try again, or both texts, as matches the outcomes
