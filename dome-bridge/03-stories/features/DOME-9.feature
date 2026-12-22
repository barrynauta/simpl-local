# Generated from DOME-9.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-9 @P1
Feature: DOME-9 [API] Schema Manager keeps the DOME search schema as its own schema type
  As a Federation Manager,
  I want the DOME search schema kept apart from the schemas of my data space,
  so that DOME search fields never mix with the resource descriptions of the data space.

  @AC_DOME-9_AC1 @main @DOME-R04
  Scenario: DOME-9 AC1 (main)
    Given discovery was enabled for sandbox
    When the Bridge requests the schema of type DOME_SEARCH
    Then the Schema Manager answers 200 OK with one schema and its version

  @AC_DOME-9_AC2 @main @DOME-R04
  Scenario: DOME-9 AC2 (main)
    Given discovery was enabled for sandbox
    When a Federation Manager lists the data space schemas
    Then the list does not contain the DOME_SEARCH schema

  @AC_DOME-9_AC3 @main @DOME-R04
  Scenario: DOME-9 AC3 (main)
    Given the DOME Marketplace cannot search on the field colour
    When a DOME_SEARCH schema with a field colour is loaded
    Then the Schema Manager answers 400 Bad Request with a problem body that names colour
    And the former DOME_SEARCH schema stays in place

  @AC_DOME-9_AC4 @corner @DOME-R04
  Scenario: DOME-9 AC4 (corner)
    Given the DOME_SEARCH schema version 1.0 is loaded
    When version 1.0 is loaded again
    Then the Schema Manager answers 200 OK
    And it still holds one DOME_SEARCH schema of version 1.0

  @AC_DOME-9_AC5 @corner @DOME-R04 @I7
  Scenario: DOME-9 AC5 (corner)
    Given discovery is enabled
    And a Bridge replica has just started
    When a search reaches that replica
    Then the replica searches with the DOME search schema it read from the Schema Manager

  @AC_DOME-9_AC6 @corner @DOME-R04 @I7 @getSchemaByType
  Scenario: DOME-9 AC6 (corner)
    Given the Bridge holds the DOME_SEARCH schema version 1.0
    And version 1.1 is loaded in the Schema Manager
    When 5 minutes pass
    Then the Bridge uses version 1.1
