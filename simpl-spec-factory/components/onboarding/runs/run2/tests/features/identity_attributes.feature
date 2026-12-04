Feature: Identity attributes of templates and requests
  The T2IAA_M selects the identity attributes of a template; the NOTARY may replace
  those of a request while it is IN_REVIEW (SIMPL-7928, SIMPL-7929, D17, D73).

  # ------------------------------------------------------------------ template

  @AC_SIMPL-7928_AC1 @D21
  Scenario: A template that has just been created has no identity attributes
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes"
    Then the response status is 200
    And the response body is a list of 0 items

  @AC_SIMPL-7928_AC2 @D73
  Scenario: The T2IAA_M replaces the identity attributes of a template
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}]
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with body:
      """
      [{"code": "{CODE:1}"}]
      """
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes"
    Then the response list "$" holds exactly the values "{CODE:1}" of "code"

  @AC_SIMPL-7928_AC3 @D73 @D4 @negative
  Scenario: An unknown identity attribute code on a template answers 400 in the problem format (D73)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with body:
      """
      [{"code": "{CODE:1}"}]
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}, {"code": "UNKNOWN_CODE_{RID}"}]
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes"
    Then the response list "$" holds exactly the values "{CODE:1}" of "code"

  @AC_SIMPL-7928_AC4 @D5 @negative
  Scenario Outline: A malformed identity attribute body answers 400
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with this raw body as "application/json":
      """
      <raw>
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | raw                 |
      | [{"code": 12}]      |
      | {"code": "x"}       |
      | [{"name": "x"}]     |
      | [{                  |

  @AC_SIMPL-7928_AC5 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M the template identity attributes answer 403
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "<user>" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}]
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @D21 @negative
  Scenario: The identity attributes of an unknown template answer 404 (D21)
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{UNKNOWN}/identityAttributes"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ request

  @AC_SIMPL-7929_AC1 @D17
  Scenario: A request copies the identity attributes of its template at creation (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:0},{CODE:1}"
    And "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/identityAttributes"
    Then the response status is 200
    And the response list "$" holds exactly the values "{CODE:0},{CODE:1}" of "code"

  @D17
  Scenario: A later change of the template does not touch the request's identity attributes (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request for "CONSUMER"
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:1}"
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/identityAttributes"
    Then the response list "$" holds exactly the values "{CODE:0}" of "code"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17
  Scenario: The NOTARY replaces the identity attributes of a request IN_REVIEW (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      [{"code": "{CODE:1}"}]
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/identityAttributes"
    Then the response list "$" holds exactly the values "{CODE:1}" of "code"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: The NOTARY clears the identity attributes of a request IN_REVIEW (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      []
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/identityAttributes"
    Then the response body is a list of 0 items

  @AC_SIMPL-7929_AC5 @D17 @D73 @negative
  Scenario: An identity attribute code not in the catalogue answers 400 and changes nothing (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      [{"code": "UNKNOWN_CODE_{RID}"}]
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/identityAttributes"
    Then the response list "$" holds exactly the values "{CODE:0}" of "code"

  @AC_SIMPL-7929_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: Without NOTARY the request identity attributes answer 403
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    When "<user>" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}]
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       |
      | manager1   |
      | applicant1 |

  @D17 @D7 @negative
  Scenario Outline: The request identity attributes can be replaced only IN_REVIEW (D17)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      [{"code": "{CODE:1}"}]
      """
    Then the response is a problem "invalidState" with status 409

    Examples:
      | status      |
      | EVALUATING  |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D17 @negative
  Scenario: The identity attributes of an unknown request answer 404 (D17)
    When "notary1" sends PUT "/v1/onboardingRequests/{UNKNOWN}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}]
      """
    Then the response is a problem "resourceNotFound" with status 404
