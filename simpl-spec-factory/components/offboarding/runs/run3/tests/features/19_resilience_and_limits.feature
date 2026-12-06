Feature: Restore, shutdown, limits and observability of the service (NFR-04, NFR-07, NFR-08)

  @D125 @Q104 @slow @fault
  Scenario: An attempt is the same after the database is dumped, dropped, restored and the backend restarted
    Given I am "operator1"
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the attempt has result "STOPPED"
    When the database is dumped, dropped, restored and the backend restarted
    Then the attempt read again has the same body as before

  @D124 @Q103
  Scenario: The backend container carries the limits and restart policy of the compose file
    Then the backend container has 1 CPU, 1 GiB of memory, restart policy "unless-stopped" and a stop grace period of 25 seconds

  @D125 @Q107 @slow @fault
  Scenario: SIGTERM in the middle of an attempt ends the container within 20 seconds and the attempt is closed
    Given I am "operator1"
    And participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 2000 milliseconds late with 0 agreements and 0 negotiations
    When I start the off-boarding of "P" in the background
    And the backend receives SIGTERM 1 seconds after the call started
    Then the backend container has exited within 20 seconds
    When the backend is started again
    And the background call has ended
    Then the background attempt of "P" is read again and has an end entry

  @Q103 @D120 @negative
  Scenario: A body over 16 KiB gives 413 and not a crash
    Given I am "operator1"
    And participant "P" is ACTIVE and its contract check is not possible
    And the request body is 20000 bytes of JSON
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 413 of type "payloadTooLarge"
    And no attempt of "P" is recorded

  @Q108 @NFR-08
  Scenario: The management port serves metrics in text form that name the operation
    Given I am "operator1"
    And participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the management port serves metrics in text form
    And the metrics name the operation "offboardParticipant"

  @Q108 @NFR-08 @wip
  Scenario: The jobs report runs, items and failures
    Given the metric names of the expiry job, the recovery job and the outbox relay
    Then each job reports runs, items and failures on the management port
