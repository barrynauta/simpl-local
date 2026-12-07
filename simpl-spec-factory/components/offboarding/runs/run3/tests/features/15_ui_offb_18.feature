@ui
Feature: Off-boarding is started from the participant list (OFFB-18)
  # Run in the browser by ./run.sh ui (steps in features/steps/ui_steps.py); the UI verdict rests on this run (D129).
  # Texts named in the scenarios are the keys of specs/ux/texts.json as the UI stories name them.

  @AC_OFFB-18_AC1 @ui
  Scenario: The Off-board action is offered in the list for an ACTIVE participant
    Given I am logged in with role IATTR_M and I view the participant list
    When a participant in the list has status ACTIVE and isAuthority false
    Then I see the Off-board action for that participant next to the revoke and suspend actions

  @AC_OFFB-18_AC2 @ui
  Scenario: The Off-board action is offered on the detail page
    Given I am logged in with role IATTR_M
    When I open the detail page of an ACTIVE participant
    Then I see the Off-board action next to the revoke and suspend actions

  @AC_OFFB-18_AC3 @ui
  Scenario: Choosing Off-board shows the dialog and sends no call
    Given I am logged in with role IATTR_M and view an ACTIVE participant P
    When I choose the Off-board action
    Then I see the confirmation dialog for the off-boarding of P
    And no call to the Offboarding service has been made yet

  @AC_OFFB-18_AC4 @ui
  Scenario: Confirming with a reason sends one POST
    Given the confirmation dialog for participant P is shown
    When I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then the UI sends one POST /v1/participants/{participantId}/offboardings for P with that reason
    And when the answer arrives I see the result

  @AC_OFFB-18_AC5 @ui
  Scenario: Cancelling the dialog makes no call
    Given the confirmation dialog for participant P is shown
    When I cancel it
    Then no call to the Offboarding service is made
    And P is shown with its unchanged status

  @AC_OFFB-18_AC6 @ui
  Scenario: The Off-board action is not offered for OFFBOARDED, authority, unknown isAuthority or a user without IATTR_M
    Given I view the participant list or a participant's detail page
    When the participant is OFFBOARDED, has isAuthority true or no isAuthority in the answer, or I am logged in without role IATTR_M
    Then the Off-board action is not offered for it

  @AC_OFFB-18_AC7 @ui
  Scenario: The repeat action replaces Off-board for OFFBOARDING
    Given I am logged in with role IATTR_M
    When I view a participant with status OFFBOARDING in the list or on its detail page
    Then the repeat off-boarding action is offered for it instead of the Off-board action

  @AC_OFFB-18_AC8 @ui
  Scenario: A running off-boarding is shown for up to 75 seconds
    Given I have confirmed the off-boarding of participant P
    When the answer has not yet arrived
    Then I see that the off-boarding of P is running, until the answer arrives or the 75 seconds have passed

  @AC_OFFB-18_AC9 @ui
  Scenario: The confirm button stays disabled for an invalid reason
    Given the confirmation dialog or the repeat confirmation dialog for participant P is shown
    When the reason field is empty, holds fewer than 20 characters or only spaces
    Then the confirm button is disabled and no call is made
    And when I leave the field, I see the error text for the reason next to it, linked to the field for screen readers
    And the repeat confirmation shows the field empty, not filled with an earlier reason

  @AC_OFFB-18_AC10 @ui
  Scenario: The dialog stays open while the off-boarding runs
    Given the off-boarding of participant P is running
    When I press Escape, click outside the dialog, follow a link inside the application or use the browser's Back button
    Then the dialog stays open and nothing is cancelled
    And for the link and the Back button I am first asked whether to leave, with the text that I will not see the result
    And when I reload or close the page, the browser asks first

  @AC_OFFB-18_AC11 @ui
  Scenario: Keyboard focus follows the dialog states
    Given I use only the keyboard and confirm the off-boarding of participant P from the participant list
    When the dialog moves to running, then to the result, and I close it
    Then while running, focus is on the dialog itself; when the result is shown, focus is on its heading
    And after Close, focus is on the organisation link of P in the list read again, or on the list heading when P is no longer listed
    And at no point does focus leave the dialog while it is open
