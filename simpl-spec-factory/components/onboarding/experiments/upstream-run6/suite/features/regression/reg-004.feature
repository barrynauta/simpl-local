Feature: REG-004 Templates: the type of an existing document template cannot change

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 2 suite (verbatim), see ../REGRESSIONS.md.

  # from run 2 templates.feature
  # Adapted: the body carries a description, which the template body requires.
  @regression @REG-004 @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: Changing the type of an existing document template answers 400 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"}, "description": "Template {RID}",
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response field "documentTemplates[0].type" is "UPLOAD"
