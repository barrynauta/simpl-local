Feature: Failing and slow dependencies
  A down dependency answers 503 dependencyUnavailable, a timeout 504 dependencyTimeout
  (D23); the request keeps its state and no upstream detail leaks (D4, D17).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @D17 @D23 @E6 @negative @NFR-07 @BLG-err-sanit
  Scenario: The Identity Provider fails during approval: 503 and the request stays IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers HTTP 500 to participant creation
    When "notary1" approves "R1"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the response field "detail" does not contain "stub"
    And "R1" has the status "IN_REVIEW"
    And "R1" has no participant id

  @D17 @D23 @E6 @negative @NFR-07
  Scenario: The Identity Provider is too slow during approval: 504 and the request stays IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers participant creation after 20 seconds
    When "notary1" approves "R1"
    Then the response is a problem "dependencyTimeout" with status 504
    And "R1" has the status "IN_REVIEW"

  @D17 @D23 @E6 @negative @NFR-07
  Scenario: The attribute assignment fails: 503, the participant is removed again, the request stays IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Security Attributes Provider answers HTTP 500 to attribute assignment
    And I note the time
    When "notary1" approves "R1"
    Then the response is a problem "dependencyUnavailable" with status 503
    And "R1" has the status "IN_REVIEW"
    And the Identity Provider was asked to delete a participant during this scenario

  @D17 @D23
  Scenario: After the dependency recovers the approval succeeds
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers HTTP 500 to participant creation
    And "notary1" approves "R1"
    And the response status is 503
    When the stub mappings of this scenario are removed
    And "notary1" approves "R1"
    Then the response status is 200
    And "R1" has the status "APPROVED"

  @D13 @E6
  Scenario: The NOTARY's deletion of an approved request never touches the Identity Provider
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And I note the participant id of "R1"
    When "notary1" deletes the onboarding request "R1"
    Then the response status is 204
    And the Identity Provider received no deletion of the participant of "R1"

  @D23 @D10 @E6 @negative @NFR-07
  Scenario: The Tier 1 authentication provider fails during an eIDAS fetch: 503 and nothing stored
    Given the template also has an optional eIDAS document "eID document"
    And "eidas1" has created the onboarding request "R1"
    And the Tier 1 authentication provider answers HTTP 500 for eIDAS documents
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the document "eID document" of "R1" has no content but still exists

  @D23 @D10 @E6 @negative @NFR-07
  Scenario: The Tier 1 authentication provider is too slow: 504 and nothing stored
    Given the template also has an optional eIDAS document "eID document"
    And "eidas1" has created the onboarding request "R1"
    And the Tier 1 authentication provider answers eIDAS documents after 20 seconds
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response is a problem "dependencyTimeout" with status 504
    And the document "eID document" of "R1" has no content but still exists

  @D18 @D23 @D4 @E6 @negative @BLG-err-sanit
  Scenario: An invalid eIDAS document from the provider answers 503 and nothing is stored
    Given the template also has an optional eIDAS document "eID document"
    And "eidas1" has created the onboarding request "R1"
    And the Tier 1 authentication provider answers an eIDAS document that is not JSON
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the response field "detail" does not contain "this is not a JSON document"
    And the document "eID document" of "R1" has no content but still exists

  @D23 @E6
  Scenario: Operations that need no dependency keep working while the Identity Provider is down
    Given "applicant1" has created the onboarding request "R1"
    And the Identity Provider answers HTTP 500 to participant creation
    When "notary1" sends GET "/v1/onboardingRequests/{R1}"
    Then the response status is 200
    When "applicant1" adds the comment "Still working {RID}" to "R1"
    Then the response status is 200
