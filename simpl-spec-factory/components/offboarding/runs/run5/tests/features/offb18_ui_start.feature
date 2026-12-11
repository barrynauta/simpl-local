@ui @OFFB-18 @D129 @E109
Feature: OFFB-18 [UI] The Governance Authority starts the off-boarding from the participant list

  # Gherkin only: step 60 adds the browser steps (features/steps/ui_steps.py holds placeholders).

  @AC_OFFB-18_AC1
  Scenario: the Off-board action is offered in the list for an ACTIVE participant that is not the authority
    Given in the UI I am logged in with role IATTR_M
    And in the UI participant P is ACTIVE with isAuthority false
    When in the UI I view the participant list
    Then in the UI I see the Off-board action for P next to the revoke and suspend actions

  @AC_OFFB-18_AC2
  Scenario: the Off-board action is offered on the detail page
    Given in the UI I am logged in with role IATTR_M
    And in the UI participant P is ACTIVE
    When in the UI I open the detail page of P
    Then in the UI I see the Off-board action next to the revoke and suspend actions

  @AC_OFFB-18_AC3
  Scenario: choosing Off-board opens the confirmation dialog without a call
    Given in the UI I am logged in with role IATTR_M and view the ACTIVE participant P
    When in the UI I choose the Off-board action
    Then in the UI I see the confirmation dialog for the off-boarding of P
    And in the UI no call to the Offboarding service has been made

  @AC_OFFB-18_AC4
  Scenario: confirming with a reason sends one off-boarding call
    Given in the UI the confirmation dialog for P is shown
    When in the UI I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then in the UI one POST /v1/participants/{participantId}/offboardings is sent for P with that reason
    And in the UI I see the result as described in OFFB-19

  @AC_OFFB-18_AC5
  Scenario: cancelling the dialog makes no call
    Given in the UI the confirmation dialog for P is shown
    When in the UI I cancel it
    Then in the UI no call to the Offboarding service is made
    And in the UI P is shown with its unchanged status

  @AC_OFFB-18_AC6
  Scenario: the Off-board action is not offered when not allowed
    Given in the UI I view the participant list or a participant's detail page
    When in the UI the participant is OFFBOARDED, is the authority, has no isAuthority, or I lack IATTR_M
    Then in the UI the Off-board action is not offered for it

  @AC_OFFB-18_AC7
  Scenario: an OFFBOARDING participant offers the repeat action
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view a participant with status OFFBOARDING
    Then in the UI the repeat off-boarding action is offered instead of Off-board

  @AC_OFFB-18_AC8 @slow
  Scenario: the running state is shown until the answer or 75 seconds
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer has not arrived yet
    Then in the UI I see that the off-boarding of P is running until the answer arrives or 75 seconds have passed

  @AC_OFFB-18_AC9
  Scenario: an invalid reason disables the confirm button
    Given in the UI the confirmation dialog or the repeat confirmation dialog for P is shown
    When in the UI the reason field is empty, shorter than 20 characters or only spaces
    Then in the UI the confirm button is disabled and no call is made
    And in the UI leaving the field shows the reason error linked to the field
    And in the UI the repeat confirmation shows the field empty

  @AC_OFFB-18_AC10
  Scenario: a running off-boarding cannot be cancelled by leaving
    Given in the UI the off-boarding of P is running
    When in the UI I press Escape, click outside, follow a link or use Back
    Then in the UI the dialog stays open and nothing is cancelled
    And in the UI for a link or Back I am first asked whether to leave
    And in the UI reloading or closing the page asks first

  @AC_OFFB-18_AC11
  Scenario: keyboard focus follows the dialog
    Given in the UI I use only the keyboard and confirm the off-boarding of P from the list
    When in the UI the dialog moves to running, then to the result, and I close it
    Then in the UI focus is on the dialog while running and on the result heading after
    And in the UI after Close focus is on P's organisation link or on the list heading
    And in the UI focus never leaves the open dialog
