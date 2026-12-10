Feature: REG-021 Reading eIDAS attributes of a document that is not eIDAS gives the criterion's message

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 5 suite (verbatim, Background steps written into the scenario), see ../REGRESSIONS.md.

  # from run 5 lifecycle_eidas.feature (row eidas1 of the outline)
  @regression @REG-021 @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario: eidas1 reading eIDAS attributes of a document that is not EIDAS gets 400 with the criterion's message
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "eIDAS identity document", "mandatory": false,
                                 "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    When "eidas1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "eIDAS attributes are available only on documents of type eIDAS"
