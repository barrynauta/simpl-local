Feature: REG-011 Request update: a body without a supported field answers 400

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 requests_update.feature
  # @D31 is dropped (8 Dec 2026); the criterion SIMPL-22405/AC4 itself still asks for 400 when no supported field is sent.
  @regression @REG-011 @AC_SIMPL-22405_AC4 @negative @requests @D12 @D18
  Scenario Outline: The NOTARY sends none of the supported fields: 400 and nothing changes
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "organization" is "{R1.organization}"

    Examples:
      | body                                        |
      | {}                                          |
      | {"organization": "Org {RID} Renamed"}       |
      | {"status": {"value": "APPROVED"}}           |

  # from run 3 requests_update.feature
  # @D31 is dropped (8 Dec 2026); the criterion SIMPL-22405/AC8 itself still asks for 400 when no supported field is sent.
  @regression @REG-011 @AC_SIMPL-22405_AC8 @negative @requests @D12 @D18
  Scenario: The owner sends no supported field: 400
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
