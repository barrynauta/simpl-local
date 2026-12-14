@approval
Feature: Approval creates the participant and assigns its identity attributes

  On approval the component creates the participant in the Identity Provider and assigns the identity
  attributes through the Security Attributes Provider, in one transaction (D17). An unreachable dependency
  answers 503; otherwise the dependency's own status. Stubs answer as the consumed contracts say.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @D17 @AC_SIMPL-5504_AC1
  Scenario: Approval creates the participant and assigns the request's attributes
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to "{IA2},{IA3}"
    And I mark the stub journal
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the request "R1" has status "APPROVED"
    And the identity provider was asked to create the participant of "R1" with the participant type
    And the attribute provider was asked to assign "{IA2},{IA3}" to the participant of "R1"
    And the request "R1" field "participantId" is "{R1.expectedParticipantId}"

  @D17
  Scenario: Approval with an empty attribute set is allowed
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to ""
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the request "R1" has status "APPROVED"

  @D17 @negative
  Scenario: An unreachable Identity Provider gives 503 and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the identity provider fails for "R1" with "fault"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem with status 503
    And the request "R1" has status "IN_REVIEW"
    And the attribute provider was not asked to assign attributes to the participant of "R1"

  @D17 @negative
  Scenario Outline: An Identity Provider answering <status> gives <status> and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the identity provider fails for "R1" with "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem with status <status>
    And the request "R1" has status "IN_REVIEW"

    Examples:
      | status |
      | 409    |
      | 400    |

  @D17 @negative
  Scenario: An unreachable Security Attributes Provider gives 503 and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the attribute provider fails for the participant of "R1" with "fault"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem with status 503
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" field "participantId" is absent

  @D17 @negative
  Scenario Outline: A Security Attributes Provider answering <status> gives <status> and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the attribute provider fails for the participant of "R1" with "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem with status <status>
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" field "participantId" is absent

    Examples:
      | status |
      | 400    |
      | 404    |

  @D17 @D18
  Scenario: The participant id of an approved request is the one the Identity Provider returned
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    Then the request "R1" field "participantId" is "{R1.expectedParticipantId}"

  @D17
  Scenario: A rejected request creates no participant
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And I mark the stub journal
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "No {RID}"}
      """
    Then the response status is 200
    And the identity provider was not asked to create the participant of "R1"
