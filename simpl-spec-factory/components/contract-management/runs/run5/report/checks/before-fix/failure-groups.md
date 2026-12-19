## Failure groups (4 failed scenarios, 4 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **1 scenarios**: `ASSERT FAILED: expected 405, got 401: {"type":"urn:problem-type:simpl:unauthorized","title":"Unauthorized","status":401,"detail":"Missing or invalid credentials","instance":"/contract-ui/v1/contractOffers/neg-315ab108-<n>-10ef77","correlationId":"<uuid>"}`
   - failed step: Then the response is a problem with status 405 and type "methodNotAllowed" (1)
   - in 1 features, for example: A wrong method answers 405 -- @1.28 
2. **1 scenarios**: `ASSERT FAILED: expected 400, got 415: {"type":"urn:problem-type:simpl:unsupportedMediaType","title":"Unsupported Media Type","status":415,"detail":"The media type of the request body is not supported","instance":"/contract/v1/agreements/neg-315ab108-<n>-1c2d5d/search","correlationId":"f07df0b9-a9a1`
   - failed step: Then the response is a problem with status 400 and type "badRequest" (1)
   - in 1 features, for example: A body that is not JSON is refused and no record is created
3. **1 scenarios**: `ASSERT FAILED: expected 400, got 415: {"type":"urn:problem-type:simpl:unsupportedMediaType","title":"Unsupported Media Type","status":415,"detail":"The media type of the request body is not supported","instance":"/contract/v1/verifications/neg-315ab108-<n>-b33675","correlationId":"b0d82220-003b-494`
   - failed step: Then the response is a problem with status 400 and type "badRequest" (1)
   - in 1 features, for example: Text that is not JSON is refused with 400
4. **1 scenarios**: `ASSERT FAILED: the stub received <n> further calls: the circuit breaker did not stay open`
   - failed step: And the "counterparty" stub received no further calls (1)
   - in 1 features, for example: Ten failing calls open the breaker and the eleventh does not reach the counter-party
