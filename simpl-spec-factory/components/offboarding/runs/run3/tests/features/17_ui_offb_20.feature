@ui
Feature: The participant list shows the status of each participant (OFFB-20)
  # Run in the browser by ./run.sh ui (steps in features/steps/ui_steps.py); the UI verdict rests on this run (D129).
  # Texts named in the scenarios are the keys of specs/ux/texts.json as the UI stories name them.

  @AC_OFFB-20_AC1 @ui
  Scenario: The list shows a status column
    Given I am logged in with a role that may read the participant list
    When I view the participant list
    Then I see a status column with Active, Offboarding or Offboarded for every participant

  @AC_OFFB-20_AC2 @ui
  Scenario: The detail page shows the status
    Given I am logged in with a role that may read the participant list
    When I open the detail page of a participant
    Then I see its status

  @AC_OFFB-20_AC3 @ui
  Scenario: An OFFBOARDED participant is listed without a filter
    Given participant P has status OFFBOARDED
    When I view the participant list without a filter
    Then P is listed with status Offboarded

  @AC_OFFB-20_AC4 @ui
  Scenario: The filter on Offboarded shows only those
    Given the list holds participants with status Active, Offboarding and Offboarded
    When I filter the list on status Offboarded
    Then only the Offboarded participants are shown

  @AC_OFFB-20_AC5 @ui
  Scenario: OFFBOARDING is not presented as final and the repeat action is for IATTR_M only
    Given I am logged in with role IATTR_M and participant P has status OFFBOARDING
    When I view the participant list
    Then P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action
    And a user with a read-only role such as NOTARY sees the same status without the repeat off-boarding action

  @AC_OFFB-20_AC6 @ui
  Scenario: Clearing the filter shows every status
    Given the list is filtered on status Offboarded
    When I clear the filter
    Then participants of every status are shown again

  @AC_OFFB-20_AC7 @ui
  Scenario: A filter on two statuses shows both and no other
    Given the list holds participants with status Active, Offboarding and Offboarded
    When I filter on Active and Offboarding together
    Then the participants of both statuses are shown and no Offboarded one

  @AC_OFFB-20_AC8 @ui
  Scenario: For OFFBOARDING only Revoke stays available
    Given I am logged in with role IATTR_M
    When I view participant P with status OFFBOARDING in the list or on its detail page
    Then Revoke is available for P
    And Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason readable on hover and on keyboard focus

  @AC_OFFB-20_AC9 @ui
  Scenario: For OFFBOARDED every action is disabled with a reason
    Given I am logged in with role IATTR_M
    When I view participant P with status OFFBOARDED in the list or on its detail page
    Then Revoke, Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus

  @AC_OFFB-20_AC10 @ui
  Scenario: Filter and page survive going back, closing a dialog and reloading
    Given the participant list is filtered with statuses=OFFBOARDING,OFFBOARDED and shows its second page
    When I open a participant's detail page and go back, or close the off-boarding dialog, or reload the page
    Then the list is shown with the same filter on its second page, as kept in the page address
    And the pager under the table shows Page 2 of the number of pages, with Previous and Next
    And when I then change the filter, the list shows its first page

  @AC_OFFB-20_AC11 @ui
  Scenario: An unknown status in the page address is dropped with a note
    Given I open the participant list from a link whose page address holds a status that is not known
    When the list is loaded
    Then the unknown status is dropped before the list is read, so the list loads with the known statuses only
    And I see a note that a status in the statuses= parameter was not known and has been ignored
