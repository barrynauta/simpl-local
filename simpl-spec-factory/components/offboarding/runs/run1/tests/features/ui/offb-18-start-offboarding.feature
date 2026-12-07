@ui
Feature: OFFB-18 Governance Authority starts the off-boarding of a participant from the participant list
  UI of E109 (routes /identity-provider/participants and /identity-provider/participants/{participantId}); the list
  layout is the one D111 takes from U1. Wording comes from texts.json by key. Browser steps are added in step 60.

  @AC_OFFB-18_AC1 @D111 @E109
  Scenario: The Off-board action is offered in the list for an ACTIVE participant that is not the authority
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I open the participant list
    Then in the UI the row of P offers the Off-board action next to Revoke and Suspend

  @AC_OFFB-18_AC2 @D111 @E109
  Scenario: The Off-board action is offered on the detail page of an ACTIVE participant
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I open the detail page of P
    Then in the UI the detail page offers the Off-board action next to Revoke and Suspend

  @AC_OFFB-18_AC3 @E109
  Scenario: Choosing Off-board opens the confirmation dialog without a call
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I open the participant list
    And in the UI I choose the Off-board action for P
    Then in the UI I see the confirmation dialog for P
    And in the UI no call to the Offboarding service has been made

  @AC_OFFB-18_AC4 @E109
  Scenario: Confirming with a reason sends one POST with that reason
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    When in the UI I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then in the UI one POST /v1/participants/{participantId}/offboardings for P was sent with that reason
    And in the UI I see the result of the attempt

  @AC_OFFB-18_AC5 @E109
  Scenario: Cancelling the dialog makes no call
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    When in the UI I cancel the dialog
    Then in the UI no call to the Offboarding service has been made
    And in the UI P is shown with status "Active"

  @AC_OFFB-18_AC6 @E109
  Scenario Outline: The Off-board action is not offered
    Given in the UI I am logged in as "<user>"
    And the Identity Provider lists participant P with status <status> and isAuthority <authority>
    When in the UI I open the participant list
    Then in the UI the row of P does not offer the Off-board action
    When in the UI I open the detail page of P
    Then in the UI the detail page does not offer the Off-board action

    Examples:
      | user      | status     | authority |
      | operator1 | OFFBOARDED | false     |
      | operator1 | ACTIVE     | true      |
      | operator1 | ACTIVE     | absent    |
      | notary1   | ACTIVE     | false     |

  @AC_OFFB-18_AC7 @E109
  Scenario: A participant in OFFBOARDING offers the repeat action instead of Off-board
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDING and isAuthority false
    When in the UI I open the participant list
    Then in the UI the row of P offers the repeat off-boarding action and not the Off-board action
    When in the UI I open the detail page of P
    Then in the UI the detail page offers the repeat off-boarding action and not the Off-board action

  @AC_OFFB-18_AC8 @E109
  Scenario: While the answer is outstanding the dialog shows that the off-boarding runs, for at most 75 seconds
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And the Offboarding service answers the off-boarding of P after 20 seconds
    And in the UI the confirmation dialog for P is shown
    When in the UI I give a valid reason and confirm
    Then in the UI I see that the off-boarding of P is running until the answer arrives

  @AC_OFFB-18_AC9 @E109 @negative
  Scenario Outline: An invalid reason keeps the confirm button disabled and shows the error text on leaving the field
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status <status> and isAuthority false
    And in the UI the confirmation dialog for P is shown
    When in the UI I enter the reason "<reason>" and leave the field
    Then in the UI the confirm button is disabled and no call is made
    And in the UI I see the error text for the reason, linked to the field
    And in the UI the reason field was empty when the dialog opened

    Examples:
      | status      | reason          |
      | ACTIVE      | (empty)         |
      | ACTIVE      | too short       |
      | ACTIVE      | (spaces only)   |
      | OFFBOARDING | (empty)         |

  @AC_OFFB-18_AC10 @E109
  Scenario: While running, Escape, a click outside, a link or Back do not close the dialog
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And the Offboarding service answers the off-boarding of P after 20 seconds
    And in the UI the off-boarding of P is running
    When in the UI I press Escape, click outside the dialog, follow a link and use Back
    Then in the UI the dialog stays open and nothing is cancelled
    And in the UI I am asked whether to leave before the link and Back are followed, with the text "offb.running.leaveWarning"
    And in the UI the browser asks before a reload

  @AC_OFFB-18_AC11 @E109 @NFR-10
  Scenario: Keyboard focus stays in the dialog and returns to the organisation link after Close
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I confirm the off-boarding of P from the list with the keyboard only
    Then in the UI focus is on the dialog while running and on the result heading when the result is shown
    And in the UI after Close focus is on the organisation link of P or on the list heading
    And in the UI focus never left the dialog while it was open
