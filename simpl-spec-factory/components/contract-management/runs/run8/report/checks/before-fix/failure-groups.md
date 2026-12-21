## Failure groups (17 failed scenarios, 14 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **3 scenarios**: `ASSERT FAILED: {'result': 'REJECTED', 'rejectionReason': 'INVALID_CONSUMER_SIGNATURE', 'validatedAt': '<time>'}`
   - failed step: Then the validation ends with result REJECTED (3)
   - in 2 features, for example: An unknown recipient means nothing is published; A duplicate submission sends no second email
2. **2 scenarios**: `ASSERT FAILED: {"contractAgreementId":"<uuid>","status":"TERMINATED"}`
   - failed step: Then the status answer is TERMINATED (2)
   - in 1 features, for example: The connector can terminate a Consumer-side usage contract that is finalizing; The connector can terminate a Consumer-side offer that is CREATED
3. **1 scenarios**: `ASSERT FAILED:  expected 200, got 400: POST http://localhost:<n>/contract/v1/usageContracts/neg-<hex>/actions -> {"type":"urn:problem-type:simpl:badRequest","title":"Bad Request","status":400,"detail":"Invalid request body","instance":"/contract/v1/usageContracts/neg-<hex>/act`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A reason is plain text and stored as given -- @1.3 
4. **1 scenarios**: `ASSERT FAILED: {'result': 'FAILED', 'rejectionReason': 'TECHNICAL_VALIDATION_ERROR', 'detail': 'Signer Service could not determine the signature', 'validatedAt': '<time>'}`
   - failed step: Then the validation ends with result FAILED (1)
   - in 1 features, for example: Success and technical errors send no email -- @1.2 
5. **1 scenarios**: `ASSERT FAILED: {"contractAgreementId":"<uuid>","status":"FINALIZED"}`
   - failed step: Then the status answer is FINALIZED (1)
   - in 1 features, for example: Confirming a finalized Consumer-side usage contract changes nothing
6. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/agreements/neg-<hex>/search -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/agreements/neg-<hex>/search","correlationId`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: The wrong kind of credential gives 401 -- @1.5 
7. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/credentials/agreements/<uuid>/definitions/def-<hex>/create -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contr`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: The wrong kind of credential gives 401 -- @1.6 
8. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract-ui/v1/contractOffers/neg-<hex> -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract-ui/v1/contractOffers/neg-<hex>","correlationId`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: The wrong kind of credential gives 401 -- @1.7 
9. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/usageContracts -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/usageContracts","correlationId":"<uuid>"}`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: The wrong kind of credential gives 401 -- @1.8 
10. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: POST http://localhost:<n>/contract/v1/usageContracts/neg-<hex>/actions -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/usageContracts/neg-<hex>/actions","cor`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: The wrong kind of credential gives 401 -- @1.9 
11. **1 scenarios**: `ASSERT FAILED: {'connection': 'Upgrade, HTTP2-Settings', 'content-length': '163', 'host': 'stubs:<n>', 'http2-settings': 'AAEAAEAAAAIAAAAAAAMAAAAAAAQBAAAAAAUAAEAAAAYABgAA', 'upgrade': 'h2c', 'user-agent': 'Java-http-client/<n>.13.1', 'accept': 'application/json', 'accept-encoding': 'deflate', 'con`
   - failed step: And the connector notification carries the same correlation id and trace (1)
   - in 1 features, for example: Correlation id and trace context reach the connector
12. **1 scenarios**: `ASSERT FAILED: health shows details: {'status': 'UP', 'groups': ['liveness', 'readiness'], 'components': {'readiness': {'status': 'UP'}, 'liveness': {'status': 'UP'}}}`
   - failed step: Then health is UP with the liveness and readiness groups and no component details (1)
   - in 1 features, for example: Health needs no credentials and shows no details -- @1.1 
13. **1 scenarios**: `ASSERT FAILED: health shows details: {'status': 'UP', 'groups': ['liveness', 'readiness'], 'components': {'liveness': {'status': 'UP'}, 'readiness': {'status': 'UP'}}}`
   - failed step: Then health is UP with the liveness and readiness groups and no component details (1)
   - in 1 features, for example: Health needs no credentials and shows no details -- @1.2 
14. **1 scenarios**: `ASSERT FAILED:  expected 401, got 403: GET http://localhost:<n>/contract/v1/reporting/contractStatistics -> {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/reporting/contractStatistics","correlationId":"e590d8e2-faaf-4d91`
   - failed step: Then the answer is a 401 problem (1)
   - in 1 features, for example: A missing or invalid key gives 401 -- @1.3 
