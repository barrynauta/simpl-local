## Failure groups (8 failed scenarios, 8 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **1 scenarios**: `ASSERT FAILED: expected 415, got 400: {"type":"urn:problem-type:simpl:badRequest","title":"Bad Request","status":400,"detail":"The request is not valid.","instance":"/contract/v1/agreements/neg-b76db54a-<n>-bdb312/search","correlationId":"<uuid>","errors":[{"field":"con`
   - failed step: Then the response is a problem with status 415 and type "unsupportedMediaType" (1)
   - in 1 features, for example: A body without a Content-Type answers 415 and no record is created
2. **1 scenarios**: `ASSERT FAILED: expected 403, got 400: {"type":"urn:problem-type:simpl:badRequest","title":"Bad Request","status":400,"detail":"The request is not valid.","instance":"/contract/v1/usageContracts/neg-b76db54a-<n>-b35034/actions","correlationId":"<uuid>","errors":[{"field`
   - failed step: Then the response is a problem with status 403 and type "forbidden" (1)
   - in 1 features, for example: 403 comes before 400 for a user without the write role
3. **1 scenarios**: `ASSERT FAILED: expected 403, got 415: {"type":"urn:problem-type:simpl:unsupportedMediaType","title":"Unsupported Media Type","status":415,"detail":"The media type of the request body is not supported","instance":"/contract/v1/usageContracts/neg-b76db54a-<n>-c9d079/actions","correlationId":"4c1a3b87`
   - failed step: Then the response is a problem with status 403 and type "forbidden" (1)
   - in 1 features, for example: 403 comes before 415 for a user without the write role
4. **1 scenarios**: `ASSERT FAILED: expected 403, got 406: {"type":"urn:problem-type:simpl:notAcceptable","title":"Not Acceptable","status":406,"detail":"The requested media type is not supported","instance":"/contract/v1/reporting/contractStatistics","correlationId":"<uuid>"}`
   - failed step: Then the response is a problem with status 403 and type "forbidden" (1)
   - in 1 features, for example: 403 comes before 406 for a key outside its scope
5. **1 scenarios**: `ASSERT FAILED: expected 200, got 409: {"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,"detail":"The usage contract offer is not open for a decision","instance":"/contract-ui/v1/contractOffers/neg-b76db54a-<n>-e2bd9a/ACCEPTED","correlationId":"d2e755da-1d52-4b3c-b3c3-fedaef`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending -- @1.1 
6. **1 scenarios**: `ASSERT FAILED: expected 200, got 409: {"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,"detail":"The usage contract offer is not open for a decision","instance":"/contract-ui/v1/contractOffers/neg-b76db54a-<n>-e4fa8e/ACCEPTED","correlationId":"ccd52a77-af00-47c5-ae6e-51bc05`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending -- @1.2 
7. **1 scenarios**: `ASSERT FAILED: expected 200, got 409: {"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,"detail":"The usage contract offer is not open for a decision","instance":"/contract-ui/v1/contractOffers/neg-b76db54a-<n>-d6eeee/ACCEPTED","correlationId":"e11f771e-88c0-<n>-b50b-1f8bcd`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending -- @1.3 
8. **1 scenarios**: `ASSERT FAILED: expected 200, got 409: {"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,"detail":"The usage contract offer is not open for a decision","instance":"/contract-ui/v1/contractOffers/neg-b76db54a-<n>-<n>/ACCEPTED","correlationId":"9ab3debf-9dad-446d-ba73-f1ba43`
   - failed step: Then the response status is 200 (1)
   - in 1 features, for example: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending -- @1.4 
