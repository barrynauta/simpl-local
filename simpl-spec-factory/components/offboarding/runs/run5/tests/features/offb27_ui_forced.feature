@ui @OFFB-27 @D129 @E109
Feature: OFFB-27 [UI] Request and confirm a forced off-boarding in the participant list

  # Gherkin only: step 60 adds the browser steps (features/steps/ui_steps.py holds placeholders).

  @AC_OFFB-27_AC1
  Scenario: the stopped result offers Request forced off-boarding
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with a NOT_POSSIBLE check and no FAILED check
    Then in the UI the result offers Request forced off-boarding next to Close
    And in the UI the action is not shown when a check is FAILED

  @AC_OFFB-27_AC2
  Scenario: the request dialog
    Given in the UI I chose Request forced off-boarding for P
    When in the UI the request dialog opens
    Then in the UI it shows the checks not performed, the second-operator rule and the reason field
    And in the UI Send request stays disabled until the reason is valid and sends one request
    And in the UI after 201 I see that the request waits for a second operator, until when

  @AC_OFFB-27_AC3
  Scenario: the detail page shows a pending request
    Given in the UI a forced request for P is PENDING
    When in the UI a user with IATTR_M opens the detail page of P
    Then in the UI the status field shows that a forced off-boarding waits for confirmation
    And in the UI Review forced off-boarding replaces Off-board

  @AC_OFFB-27_AC4
  Scenario: the review dialog for another operator
    Given in the UI I am operator O2 and chose Review forced off-boarding for P
    When in the UI the review dialog opens
    Then in the UI it shows the requester, the time, the reason, the expiry and the checks not performed
    And in the UI Confirm sends one confirmation, Cancel request sends a cancellation and Close sends nothing

  @AC_OFFB-27_AC5
  Scenario: the review dialog for the requester
    Given in the UI I am operator O1, the requester, and chose Review forced off-boarding for P
    When in the UI the review dialog opens
    Then in the UI it says another operator must confirm and has no confirm button
    And in the UI I can cancel my request or close the dialog

  @AC_OFFB-27_AC6
  Scenario: the FORCED result
    Given in the UI operator O2 confirmed a forced request for P
    When in the UI the answer is 201 with result FORCED
    Then in the UI I see the forced text, the reason, who asked and confirmed, the checks, the counts and the e-mail state
    And in the UI P is shown with status Offboarded

  @AC_OFFB-27_AC7
  Scenario: 409 answers to confirm or cancel
    Given in the UI I confirm or cancel a forced request for P
    When in the UI the answer is 409 sameOperator, invalidState or resourceInUse
    Then in the UI I see the matching error text and the status of P read again
    And in the UI the call is not sent again by itself
