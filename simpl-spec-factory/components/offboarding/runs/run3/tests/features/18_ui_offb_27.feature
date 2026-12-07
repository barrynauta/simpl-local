@ui
Feature: A forced off-boarding is requested and confirmed in the list (OFFB-27)
  # Run in the browser by ./run.sh ui (steps in features/steps/ui_steps.py); the UI verdict rests on this run (D129).
  # Texts named in the scenarios are the keys of specs/ux/texts.json as the UI stories name them.

  @AC_OFFB-27_AC1 @ui
  Scenario: Request forced off-boarding is offered only when no check FAILED
    Given I have confirmed the off-boarding of participant P
    When the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED
    Then the stopped result offers the action Request forced off-boarding next to Close
    And when any check is FAILED, the action is not shown

  @AC_OFFB-27_AC2 @ui
  Scenario: The request dialog shows the checks, the rule and sends once
    Given I chose Request forced off-boarding for participant P
    When the request dialog opens
    Then it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule
    And Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends createForcedOffboardingRequest once
    And after a 201 answer I see that the request waits for a second operator, until when

  @AC_OFFB-27_AC3 @ui
  Scenario: A pending request shows on the detail page and replaces Off-board
    Given a forced request for participant P is PENDING
    When a user with role IATTR_M opens the detail page of P
    Then the status field shows that a forced off-boarding waits for confirmation
    And the action Review forced off-boarding replaces Off-board

  @AC_OFFB-27_AC4 @ui
  Scenario: The second operator reviews and confirms or cancels
    Given I am operator O2, not the requester, and I chose Review forced off-boarding for participant P
    When the review dialog opens
    Then it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed
    And Confirm forced off-boarding sends confirmForcedOffboardingRequest once and moves to the running state; Cancel request sends cancelForcedOffboardingRequest; Close sends nothing

  @AC_OFFB-27_AC5 @ui
  Scenario: The requester sees no confirm button
    Given I am operator O1, the requester, and I chose Review forced off-boarding for participant P
    When the review dialog opens
    Then it says that another operator must confirm the request, and it has no confirm button
    And I can cancel my request or close the dialog

  @AC_OFFB-27_AC6 @ui
  Scenario: The FORCED result is shown in full
    Given operator O2 confirmed a forced request for participant P
    When the answer is 201 with result FORCED
    Then I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state
    And P is shown with status Offboarded

  @AC_OFFB-27_AC7 @ui
  Scenario: 409 answers on confirm or cancel show their text and are not repeated
    Given I confirm or cancel a forced request for participant P
    When the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse
    Then I see the error text for that answer, the status of P read again, and the UI does not send the call again by itself
