## Failure groups (14 failed scenarios, 14 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **1 scenarios**: `ASSERT FAILED: []`
   - failed step: And the connector was tried at least 2 times with the notification (1)
   - in 1 features, for example: A failing connector does not undo the check and the notification is retried
2. **1 scenarios**: `ASSERT FAILED: [{'path': '/notifications/<uuid>', 'headers': {'connection': 'Upgrade, HTTP2-Settings', 'content-length': '179', 'host': 'stubs:<n>', 'http2-settings': 'AAEAAEAAAAIAAAAAAAMAAAAAAAQBAAAAAAUAAEAAAAYABgAA', 'upgrade': 'h2c', 'user-agent': 'Java-http-client/`
   - failed step: And the connector call for this negotiation carries the same trace (1)
   - in 1 features, for example: The correlation id and the trace context reach the connector
3. **1 scenarios**: `ASSERT FAILED: [{'path': '/usageContracts/<uuid>/lifecycleMessages', 'headers': {'connection': 'Upgrade, HTTP2-Settings', 'content-length': '189', 'host': 'stubs:<n>', 'http2-settings': 'AAEAAEAAAAIAAAAAAAMAAAAAAAQBAAAAAAUAAEAAAAYABgAA', 'upgrade': 'h2c', 'user-agent':`
   - failed step: And the counter-party has received no "REQUEST_REVOCATION" (1)
   - in 1 features, for example: Revocation is not offered for a usage contract that is not active -- @1.7 
4. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/credentials/agreements/<uuid>/definitions/def-c6c7a8e61a3d/create -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform `
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A missing or wrong API key creates no offer -- @1.3 
5. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/usageContracts -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1/usageContracts","correlationId":"ed993f3`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A user without the role cannot read the overview -- @1.4 
6. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/agreements/<uuid>/file -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1/ag`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: The stored usage contract needs an API key
7. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/agreements/<uuid>/search -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.2 
8. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/usageContracts/<uuid>/lifecycleMessages -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.3 
9. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/usageContracts/<uuid> -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1/usa`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.4 
10. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/usageContracts/<uuid>/actions -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contra`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.5 
11. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract-ui/v1/contractOffers/<uuid> -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract-ui`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.7 
12. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract-ui/v1/contractOffers -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract-ui/v1/contractOffers","correlationId":"<n>`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A wrong kind of credential or a wrong key is refused -- @1.8 
13. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/reporting/contractStatistics -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1/reporting/contractStatisti`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: A missing or invalid key gives 401 -- @1.3 
14. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/contractClauseDocuments -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"The caller is not allowed to perform this operation.","instance":"/contract/v1/contractClauseDocuments","corr`
   - failed step: Then the response is a problem 401 "unauthorized" (1)
   - in 1 features, for example: Only a user with CONTRACT_WRITE may upload -- @1.4 
