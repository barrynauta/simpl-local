Feature: Evaluation of validation rules
  After submit the rules snapshotted into a request run; their outcomes decide the next
  status (SIMPL-10611, SIMPL-6362, SIMPL-12206, D8, D17, D22, D23). Precedence: a
  required rule REJECTED returns the request for correction; any FAULT sends it to
  review; all SUCCESS with a forApproval rule and an identity attribute approves it;
  otherwise review.

  Background:
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |

  @AC_SIMPL-10611_AC1 @D8 @D60
  Scenario: All rules SUCCESS and none for approval: the request goes to IN_REVIEW
    Given the template for "DATA_PROVIDER" has an active presence check rule "present" on "Document A" with required true and auto approval false
    And the template for "DATA_PROVIDER" has an active content check rule "content" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "present" on the document "Document A" is "SUCCESS"
    And the rule execution of "content" on the document "Document A" is "SUCCESS"
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200

  @AC_SIMPL-10611_AC2 @D8 @D17
  Scenario: All rules SUCCESS with a rule for approval and an identity attribute: automatic approval (D8, D17)
    Given the template for "DATA_PROVIDER" has an active presence check rule "auto" on "Document A" with required true and auto approval true
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "APPROVED"
    And the participant id of the onboarding request is kept
    And the Identity Provider received a participant creation for the onboarding request with the Idempotency-Key header

  @D8 @D17
  Scenario: A rule for approval without any identity attribute leads to IN_REVIEW (D8 outcome 4)
    Given the onboarding procedure template for "DATA_PROVIDER" has no identity attribute
    And the template for "DATA_PROVIDER" has an active presence check rule "auto" on "Document A" with required true and auto approval true
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"

  @D17 @D23 @OWA-API10
  Scenario: When automatic approval fails at the Identity Provider the request goes to IN_REVIEW (D17)
    Given the template for "DATA_PROVIDER" has an active presence check rule "auto" on "Document A" with required true and auto approval true
    And the Identity Provider stub answers "POST /idp/participants" with status 500
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"

  @AC_SIMPL-10611_AC3 @D8 @D22
  Scenario: A rule that ends in FAULT sends the request to IN_REVIEW (D8 outcome 2)
    Given the template for "DATA_PROVIDER" has an active content check rule "broken" on "Document A" with required true and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "broken" on the document "Document A" is "FAULT"

  @D8 @D22 @OWA-API10
  Scenario Outline: An invalid answer, a timeout or a redirect of the validation service gives FAULT (D22)
    Given the template for "DATA_PROVIDER" has an active content check rule "odd" on "Document A" with required true and auto approval false, and the validation service answers "<answer>"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "odd" on the document "Document A" is "FAULT"

    Examples:
      | answer                 |
      | an invalid body        |
      | after the read timeout |
      | with a redirect        |

  @D22 @OWA-API7
  Scenario: The validation service receives the document id, file name, MIME type and content (D22)
    Given the template for "DATA_PROVIDER" has an active content check rule "content" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the validation service received the content of the document "Document A" for the rule "content"

  @AC_SIMPL-10611_AC4 @D8
  Scenario: A non-required rule REJECTED sends the request to IN_REVIEW (D8 outcome 4)
    Given the template for "DATA_PROVIDER" has an active content check rule "soft" on "Document A" with required false and auto approval false, and the validation service answers "REJECTED"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "soft" on the document "Document A" is "REJECTED"

  @AC_SIMPL-10611_AC5 @D8
  Scenario: A required rule REJECTED returns the request to IN_PROGRESS (D8 outcome 1)
    Given the template for "DATA_PROVIDER" has an active content check rule "hard" on "Document A" with required true and auto approval false, and the validation service answers "REJECTED"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "hard" on the document "Document A" is "REJECTED"

  @D8
  Scenario: A required REJECTED wins over a FAULT (D8 precedence)
    Given the template for "DATA_PROVIDER" has an active content check rule "hard" on "Document A" with required true and auto approval false, and the validation service answers "REJECTED"
    And the template for "DATA_PROVIDER" has an active content check rule "broken" on "Document A" with required false and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"

  @D8
  Scenario: A FAULT wins over automatic approval (D8 precedence)
    Given the template for "DATA_PROVIDER" has an active presence check rule "auto" on "Document A" with required true and auto approval true
    And the template for "DATA_PROVIDER" has an active content check rule "broken" on "Document A" with required false and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"

  @D8
  Scenario: A presence check on an empty document is REJECTED (D8)
    Given the template for "DATA_PROVIDER" has an active presence check rule "needsB" on "Document B" with required false and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "needsB" on the document "Document B" is "REJECTED"

  @D8
  Scenario Outline: Composite strategies combine the outcomes of their children (D8)
    Given the template for "DATA_PROVIDER" has an active composite rule "comp" with strategy "<strategy>" over presence checks on "Document A,Document B"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "<status>"

    Examples:
      | strategy     | status      |
      | ALL          | IN_PROGRESS |
      | AT_LEAST_ONE | IN_REVIEW   |

  # ------------------------------------------------------------------ evaluateFaultRules

  @AC_SIMPL-6362_AC1 @D7 @D8
  Scenario: The NOTARY re-runs the FAULT rules of a request IN_REVIEW (D7)
    Given the template for "DATA_PROVIDER" has an active content check rule "flaky" on "Document A" with required true and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "flaky" on the document "Document A" is "FAULT"
    And the validation service now answers "slowly" for the rule "flaky"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/evaluateFaultRules"
    Then the response status is 204
    And the onboarding request status is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "flaky" on the document "Document A" is "SUCCESS"

  @AC_SIMPL-6362_AC2 @D5 @negative
  Scenario: Re-running FAULT rules when there is none answers 400 preconditionNotMet (D5 step 9)
    Given the template for "DATA_PROVIDER" has an active presence check rule "fine" on "Document A" with required true and auto approval false
    And "applicant1" has an onboarding request for "DATA_PROVIDER" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/evaluateFaultRules"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Validation rule executions in FAULT status not found"
    And the onboarding request status is "IN_REVIEW"

  @D7 @negative
  Scenario: Re-running FAULT rules outside IN_REVIEW answers 409 (D7)
    Given "applicant1" has an onboarding request for "DATA_PROVIDER" in status "IN_PROGRESS"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/evaluateFaultRules"
    Then the response is a problem "invalidState" with status 409

  @D26 @OWASP-02 @negative
  Scenario: The APPLICANT cannot re-run FAULT rules (D26)
    Given "applicant1" has an onboarding request for "DATA_PROVIDER" in status "IN_REVIEW"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/evaluateFaultRules"
    Then the response is a problem "accessDenied" with status 403

  # ------------------------------------------------------------------ stuck evaluation job

  # Not counted as coverage of SIMPL-12206/AC2 or Q7: with the stack's 10 s read
  # timeout the validation call ends in FAULT through normal handling, so this
  # cannot prove the stuck-evaluation job. That needs a restart hook (owner question).
  @D7 @wip
  Scenario: An evaluation stuck longer than the evaluation timeout moves to IN_REVIEW with FAULT executions (D7)
    # The test stack keeps the evaluation timeout at PT15M (build profile), so this
    # scenario cannot finish in a normal run. It runs against a stack with a short
    # ONBOARDING_EVALUATION_TIMEOUT only.
    Given the template for "DATA_PROVIDER" has an active content check rule "stuck" on "Document A" with required true and auto approval false, and the validation service answers "after the read timeout"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "stuck" on the document "Document A" is "FAULT"
