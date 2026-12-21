Feature: Overview and details of usage contracts (SIMPL-30959, 30960)

  @AC_SIMPL-30959_AC1 @D21 @D5
  Scenario Outline: The overview filters with AND logic
    Given a Consumer-side usage contract in establishment status CREATED
    When cm-writer reads the overview filtered on <filters>
    Then the overview holds <result>

    Examples:
      | filters                                                              | result                       |
      | contract negotiation id                                              | exactly this usage contract  |
      | resource name                                                        | exactly this usage contract  |
      | part of the resource name in upper case                              | exactly this usage contract  |
      | part of the provider name in upper case                              | exactly this usage contract  |
      | resource name, provider name, lifecycle status PENDING, process status NONE | exactly this usage contract |
      | resource name, lifecycle status ACTIVE                               | nothing                      |
      | contract negotiation id, process status ACCEPTED                     | nothing                      |

  @AC_SIMPL-30959_AC1 @D21 @D26
  Scenario: A reader sees the overview row with its columns
    Given a Consumer-side usage contract in establishment status FINALIZED
    When cm-reader reads the overview filtered on resource name
    Then the overview holds exactly this usage contract
    And the overview row shows lifecycle status ACTIVE and process status NONE
    And the usage contract has a lastUpdatedDate in UTC

  @AC_SIMPL-30959_AC1 @D21
  Scenario: The overview is paged and sorted by last change
    Given three usage contracts share a resource name
    Then the overview pages them newest change first

  @AC_SIMPL-30959_AC2 @D21
  Scenario: No match gives an empty table
    When the overview is read for a resource name nobody has
    Then the overview holds nothing

  @AC_SIMPL-30959_AC3 @D26 @negative
  Scenario Outline: Without a role the overview and details are closed
    When <caller> calls the operation <operation>
    Then the answer is a <status> problem

    Examples:
      | caller    | operation | status |
      | nobody    | list      | 401    |
      | cm-norole | list      | 403    |
      | cm-norole | details   | 403    |
      | cm-norole | ui-list   | 403    |
      | cm-norole | ui-get    | 403    |

  @D21 @D31 @D36 @negative @NFR-04 @Q3
  Scenario Outline: Invalid list parameters are refused
    When the overview is read with <name> set to <value>
    Then the answer is a 400 problem

    Examples:
      | name            | value   |
      | size            | 101     |
      | size            | 0       |
      | page            | -1      |
      | lifecycleStatus | BROKEN  |
      | processStatus   | broken  |
      | surprise        | x       |

  @D36 @D31 @D57
  Scenario: The offer list is paged
    Given a Consumer-side usage contract in establishment status CREATED
    When the offer list is read with size 1
    Then the offer list answers a page of at most 1 offers

  @D36 @D31 @negative @NFR-04 @Q3
  Scenario Outline: Invalid offer list parameters are refused
    When the offer list is read with <name> <value>
    Then the answer is a 400 problem

    Examples:
      | name     | value |
      | size     | 101   |
      | size     | 0     |
      | page     | -1    |
      | surprise | x     |

  @AC_SIMPL-30960_AC1 @D21 @D9 @D4
  Scenario: The details show identifiers, names, statuses and the human-readable version
    Given a Consumer-side usage contract in establishment status CREATED
    When cm-reader reads the details
    Then the details show the Consumer-side usage contract with all its identifiers and names
    And the cm-reader reads the offer on the UI backend with status CREATED

  @AC_SIMPL-30960_AC1 @D21
  Scenario: The details of a Provider-side usage contract
    Given a Provider-side usage contract in establishment status CREATED
    When cm-writer reads the details
    Then the details show the Provider-side usage contract with all its identifiers and names
    And the available actions for cm-writer are none

  @D21 @negative
  Scenario: Details of an unknown usage contract give 404
    When the user reads the details of an unknown usage contract
    Then the answer is a 404 problem
