@eidas-off
Feature: eIDAS feature switched off (API)
  These scenarios run against the second backend started with ONBOARDING_EIDAS_ENABLED=false
  (decision D68, EIDAS_OFF_API_URL). It shares the store with the normal backend, so data
  that needs the feature is set up through the eIDAS-enabled backend first.

  Background:
    Given I save identity attribute code number 1 as "IA1"
    And I save the managed MIME type "application/pdf" as "PDF"
    And a fresh onboarding procedure template "T" for "CONSUMER" with, set up through the eIDAS-enabled backend
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "EidasDoc", "mandatory": false, "mime": "application/pdf", "type": "EIDAS"}]}
      """

  @AC_SIMPL-20251_AC6 @D24 @D68 @negative
  Scenario: Creating an eIDAS rule is refused while the feature is off
    Given I save the rule body for template "T" as "B", set up through the eIDAS-enabled backend
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template "T" has 0 validation rules

  @D24 @D36 @D68 @negative
  Scenario: Updating an eIDAS rule is refused while the feature is off
    Given the template "T" has a rule "E" set up through the eIDAS-enabled backend
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    And I save the rule body for template "T" with the id of rule "E" as "B"
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS changed {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{E.id}" with body
      """
      {B}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template "T" has a validation rule named "eIDAS {RID}"

  @D24 @D36 @D68 @negative
  Scenario: A bulk rule PUT that contains an eIDAS rule is refused while the feature is off
    Given I save the rule body for template "T" as "B", set up through the eIDAS-enabled backend
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"content": [{B}]}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template "T" has 0 validation rules

  @D24 @D68
  Scenario: Rules that do not need eIDAS can still be created while the feature is off
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the template "T" has a validation rule named "Presence {RID}"

  @AC_SIMPL-20519_AC4 @D24 @D68 @negative
  Scenario: Creating a template with an EIDAS document template is refused while the feature is off
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "eIDAS off {RID}",
       "documentTemplates": [{"name": "Statutes", "description": "d", "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
                             {"name": "EidasDoc", "description": "e", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template list has no template for "APPLICATION_PROVIDER"

  @AC_SIMPL-20519_AC5 @D24 @D36 @D68 @negative
  Scenario: Adding an EIDAS document template on update is refused while the feature is off
    Given a fresh onboarding procedure template "U" for "DATA_PROVIDER" with, set up through the eIDAS-enabled backend
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{U.id}" with body
      """
      {"participantType": {"id": "{U.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{U_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
        {"name": "EidasDoc", "description": "eIDAS document", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{U.id}"
    Then the response field "documentTemplates" has 1 items

  @D24 @D5 @negative
  Scenario: Without the T2IAA_M role the role check answers before the feature switch
    When notary1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"ruleType": "EIDAS", "name": "eIDAS {RID}", "description": "d", "validSince": "{now-1h}", "active": true,
       "forApproval": false, "required": true, "documentTemplate": {"id": "{T_doc.EidasDoc.id}"},
       "eidasAttribute": {"id": "{uuid}"}, "eidasPersonType": "NATURAL_PERSON", "eidasAttributeCondition": "IS_PRESENT"}
      """
    Then the response is a problem "accessDenied" with status 403
