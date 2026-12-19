## Failure groups (13 failed scenarios, 13 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **1 scenarios**: `ASSERT FAILED: traceparent was ['<n>-<hex>-<hex>-<n>']`
   - failed step: And the outgoing call for "A" to the "connector" stub carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736" (1)
   - in 1 features, for example: The trace context is passed on to the connector
2. **1 scenarios**: `ASSERT FAILED: expected 401, got 200: {"items":[{"contractNegotiationId":"neg-eb305ae9-<n>-<n>","side":"PROVIDER","resourceDescriptionId":"asset-eb305ae9-<n>-<n>","consumerId":"cons-eb305ae9-<n>-a28ebf","lifecycleStatus":"TERMINATED","processStatus":"NONE","establishmentStatus":"TERMINATED","avai`
   - failed step: Then the response is a problem with status 401 and type "unauthorized" (1)
   - in 1 features, for example: An expired access token is refused with 401 by both services
3. **1 scenarios**: `ASSERT FAILED: expected 400, got 415: {"type":"urn:problem-type:simpl:unsupportedMediaType","title":"Unsupported Media Type","status":415,"detail":"The media type of the request body is not supported","instance":"/contract/v1/agreements/neg-eb305ae9-<n>-715b01/search","correlationId":"4ee20dff-<n>`
   - failed step: Then the response is a problem with status 400 and type "badRequest" (1)
   - in 1 features, for example: A body that is not JSON is refused and no record is created
4. **1 scenarios**: `ASSERT FAILED: expected 500, got 409: {"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,"detail":"A usage contract offer exists for this contractNegotiationId","instance":"/contract/v1/contractOffers/neg-eb305ae9-<n>-f2babf","correlationId":"fa78b4fe-547d-4cac-<n>-5c0eea348`
   - failed step: Then the response is a problem with status 500 and type "internalServerError" (1)
   - in 1 features, for example: When the UI backend call fails nothing is stored and the answer is 500
5. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/contractOffers/neg-eb305ae9-<n>-e48813","correlationId":"<uuid>"}`
   - failed step: Then the response is a problem with status 401 and type "unauthorized" (1)
   - in 1 features, for example: Only the connector key may deliver an offer
6. **1 scenarios**: `ASSERT FAILED: expected 400, got 415: {"type":"urn:problem-type:simpl:unsupportedMediaType","title":"Unsupported Media Type","status":415,"detail":"The media type of the request body is not supported","instance":"/contract/v1/verifications/neg-eb305ae9-<n>-b26c9a","correlationId":"6562d75c-38e6-412`
   - failed step: Then the response is a problem with status 400 and type "badRequest" (1)
   - in 1 features, for example: Text that is not JSON is refused with 400
7. **1 scenarios**: `ASSERT FAILED: expected 409, got 404: {"type":"urn:problem-type:simpl:notFound","title":"Not Found","status":404,"detail":"Usage contract not found","instance":"/contract/v1/agreements/<uuid>/definitions/def-eb305ae9-<n>-de07dd/status","correlationId":"28b927d8-e83a-<n>`
   - failed step: Then the response is a problem with status 409 and type "conflict" (1)
   - in 1 features, for example: A confirmation that does not fit the state is refused -- @1.2 
8. **1 scenarios**: `ASSERT FAILED: expected 200, got 404: {"type":"urn:problem-type:simpl:notFound","title":"Not Found","status":404,"detail":"Usage contract not found","instance":"/contract/v1/agreements/<uuid>/definitions/def-eb305ae9-<n>-046ec1/status","correlationId":"3aa7d58b-3db5-<n>`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: The connector ends an establishment that has not been finalised -- @1.1 
9. **1 scenarios**: `ASSERT FAILED: expected 409, got 404: {"type":"urn:problem-type:simpl:notFound","title":"Not Found","status":404,"detail":"Usage contract not found","instance":"/contract/v1/credentials/agreements/<uuid>/definitions/def-eb305ae9-<n>-67589a/issue","correlationId":"a5296`
   - failed step: Then the response is a problem with status 409 and type "conflict" (1)
   - in 1 features, for example: POST issue answers 409 when the usage contract is not validated -- @1.2 
10. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/reporting/contractStatistics","correlationId":"<uuid>"}`
   - failed step: Then the response is a problem with status 401 and type "unauthorized" (1)
   - in 1 features, for example: The statistics are refused without a valid API key -- @1.3 
11. **1 scenarios**: `ASSERT FAILED: no call at participants mentions neg-eb305ae9-<n>-cfbd92`
   - failed step: And the "participants" stub received calls that mention "A" (1)
   - in 1 features, for example: A rejected validation publishes an email notification to the Consumer
12. **1 scenarios**: `ASSERT FAILED: expected 200, got 500: {"type":"urn:problem-type:simpl:internalServerError","title":"Internal Server Error","status":500,"detail":"The request could not be completed. Quote the correlationId when you report it.","instance":"/contract-ui/v1/contractOffers/neg-eb305ae9-<n>-55cd10/ACCEP`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending -- @1.4 
13. **1 scenarios**: `ASSERT FAILED: expected 409, got 500: {"type":"urn:problem-type:simpl:internalServerError","title":"Internal Server Error","status":500,"detail":"The request could not be completed. Quote the correlationId when you report it.","instance":"/contract/v1/contractOffers/neg-eb305ae9-<n>-858eb3/accept",`
   - failed step: Then the response is a problem with status 409 and type "conflict" (1)
   - in 1 features, for example: A second accept while the first is still running is refused with 409
