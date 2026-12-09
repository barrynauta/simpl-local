Feature: Authentication and roles through the Tier 1 gateway
  Calls go through the real gateway (E1, E2). No token gives 401, a token without the role of the operation gives
  403 (D5, D26). Management users use the management prefix and realm, applicants the applicant prefix and realm.

  @AC_SIMPL-5114_AC6 @D26 @E2 @OWASP-02 @negative
  Scenario: A user without the T2IAA_M role cannot manage onboarding procedure templates
    Given the flow template id is known as "T"
    When notary1 sends GET "/v1/onboardingProcedureTemplates/{T}"
    Then the response status is 403
    When other1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"description": "x", "documentTemplates": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 403
    When notary1 sends PUT "/v1/onboardingProcedureTemplates/{T}" with body:
      """
      {"description": "x", "documentTemplates": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 403
    When other1 sends DELETE "/v1/onboardingProcedureTemplates/{T}"
    Then the response status is 403
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T}"
    Then the response status is 200

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario: A user without the T2IAA_M role cannot change MIME types
    Given the MIME type "application/pdf" is known as "M"
    When other1 sends GET "/v1/mimeTypes"
    Then the response status is 403
    When other1 sends GET "/v1/mimeTypes/{M}"
    Then the response status is 403
    When notary1 sends PUT "/v1/mimeTypes/{M}" with body:
      """
      {"id": "{M}", "label": "PDF", "value": "application/pdf", "description": "changed by {RID}"}
      """
    Then the response status is 403
    When notary1 sends DELETE "/v1/mimeTypes/{M}"
    Then the response status is 403
    When other1 sends POST "/v1/mimeTypes" with body:
      """
      {"value": "text/csv", "description": "csv {RID}"}
      """
    Then the response status is 403

  @AC_SIMPL-5236_AC7 @AC_SIMPL-5152_AC3 @D26 @OWASP-02 @negative
  Scenario: A user with neither NOTARY nor APPLICANT reaches no onboarding request operation
    Given applicant1 has an onboarding request "R1"
    When other1 sends GET "/v1/onboardingRequests"
    Then the response status is 403
    When other1 sends GET "/v1/onboardingRequests/{R1}"
    Then the response status is 403
    When other1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response status is 403
    When other1 sends DELETE "/v1/onboardingRequests/{R1}"
    Then the response status is 403
    When other1 sends POST "/v1/onboardingRequests/{R1}/comments" with body:
      """
      {"content": "not allowed {RID}"}
      """
    Then the response status is 403
    And request "R1" does not have the comment "not allowed {RID}"
    And request "R1" has status IN_PROGRESS

  @AC_SIMPL-5504_AC2 @AC_SIMPL-5505_AC3 @AC_SIMPL-6270_AC3 @D5 @D26 @negative
  Scenario: Only the NOTARY approves, rejects or requests a revision
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When manager1 approves request "R1"
    Then the response status is 403
    When other1 rejects request "R1" with cause "no"
    Then the response status is 403
    When manager1 requests a revision of request "R1"
    Then the response status is 403
    When anonymous requests a revision of request "R1"
    Then the response status is 401
    And request "R1" has status IN_REVIEW

  @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-10510_AC6 @AC_SIMPL-20251_AC4 @AC_SIMPL-20251_AC5 @D26 @negative
  Scenario: Validation rules need the T2IAA_M role and a token
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    When notary1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the response status is 403
    When other1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "X {RID}", "description": "x", "validSince": "{NOW}", "active": true, "forApproval": false, "required": true, "documentTemplate": {"id": "{STPL.A}"}}
      """
    Then the response status is 403
    When notary1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}" with body:
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "X {RID}", "description": "x", "validSince": "{NOW}", "active": true, "forApproval": false, "required": true, "documentTemplate": {"id": "{STPL.A}"}}
      """
    Then the response status is 403
    When anonymous sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the response status is 401
    When anonymous sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Y {RID}", "description": "y", "validSince": "{NOW}", "active": true, "forApproval": false, "required": true, "documentTemplate": {"id": "{STPL.A}"}}
      """
    Then the response status is 401
    When anonymous sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}" with body:
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Y {RID}", "description": "y", "validSince": "{NOW}", "active": true, "forApproval": false, "required": true, "documentTemplate": {"id": "{STPL.A}"}}
      """
    Then the response status is 401
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "X {RID}"
    And the list "content" of the response has no item whose "name" is "Y {RID}"

  @AC_SIMPL-7928_AC5 @AC_SIMPL-7929_AC6 @D26 @negative
  Scenario: Identity attributes of templates and requests need the right role
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And the identity attribute codes are known
    When notary1 sends PUT "/v1/onboardingProcedureTemplates/{TPL}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 403
    When manager1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 403
    When other1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 403

  @AC_SIMPL-20249_AC4 @AC_SIMPL-20249_AC5 @D26 @negative
  Scenario: Fetching eIDAS attributes needs the APPLICANT role and a token
    Given applicant1 has an onboarding request "R1"
    When other1 sends POST "/v1/onboardingRequests/{R1}/documents/{R1.A}/eidasAttributes"
    Then the response status is 403
    When anonymous sends POST "/v1/onboardingRequests/{R1}/documents/{R1.A}/eidasAttributes"
    Then the response status is 401

  @AC_SIMPL-20596_AC7 @AC_SIMPL-20596_AC8 @D26 @negative
  Scenario: Reading eIDAS attributes of a document needs APPLICANT or NOTARY and a token
    Given eidas1 has an onboarding request "R1"
    When other1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 403
    When manager1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 403
    When anonymous sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 401

  @AC_SIMPL-20637_AC2 @AC_SIMPL-20637_AC3 @D26 @negative
  Scenario: The eIDAS attribute catalogue needs the T2IAA_M role and a token
    When notary1 sends GET "/v1/eidasAttributes"
    Then the response status is 403
    When anonymous sends GET "/v1/eidasAttributes"
    Then the response status is 401

  @AC_SIMPL-22405_AC13 @AC_SIMPL-22405_AC14 @D26 @negative
  Scenario: Updating a request needs NOTARY or APPLICANT and a token
    Given applicant1 has an onboarding request "R1"
    When anonymous sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 3}
      """
    Then the response status is 401
    When manager1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 3}
      """
    Then the response status is 403
    And request "R1" field "expirationTimeframe" is "30"

  @AC_SIMPL-22686_AC4 @AC_SIMPL-22686_AC5 @D14 @D26 @negative
  Scenario: Creating a request needs the APPLICANT role and a token
    Given the flow template id is known as "T"
    When notary1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org N {RID}", "contactEmail": "n-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    # E2: the gateway route table decides whether the authority prefix routes /tier1/v2 at all (403 or 404).
    Then the response status is one of 403, 404
    When anonymous sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org N {RID}", "contactEmail": "n-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 401
    And no onboarding request for organisation "Org N {RID}" exists

  @AC_SIMPL-23296_AC2 @D26 @negative
  Scenario: The user session data needs a token
    When anonymous sends GET "/tier1/v2/user"
    Then the response status is 401

  @AC_SIMPL-31514_AC5 @AC_SIMPL-31514_AC6 @D13 @D26 @negative
  Scenario: Only the NOTARY deletes a decided request, and only with a token
    Given applicant1 has an onboarding request "R1" in status REJECTED
    When manager1 deletes request "R1"
    Then the response status is 403
    When anonymous deletes request "R1"
    Then the response status is 401
    And request "R1" still exists

  @AC_SIMPL-31515_AC6 @AC_SIMPL-31515_AC7 @D13 @D26 @negative
  Scenario: Deleting an open request needs the APPLICANT or NOTARY role and a token
    Given applicant1 has an onboarding request "R1"
    When other1 deletes request "R1"
    Then the response status is 403
    When anonymous deletes request "R1"
    Then the response status is 401
    And request "R1" still exists

  @D26 @E2 @OWASP-02 @negative
  Scenario: An applicant token is refused on management operations of templates and MIME types
    When applicant1 sends POST "/v1/mimeTypes" with body:
      """
      {"value": "text/csv", "description": "csv {RID}"}
      """
    Then the response status is one of 403, 404
    When applicant1 sends GET "/v1/eidasAttributes"
    Then the response status is one of 403, 404

  @D26 @E2 @negative
  Scenario: A malformed bearer token is refused by the gateway
    When anonymous sends GET "/v1/onboardingRequests" with header "Authorization" set to "Bearer not-a-token"
    Then the response status is 401
