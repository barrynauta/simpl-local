## Failure groups (70 failed scenarios, 25 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **32 scenarios**: `ASSERT FAILED: setup publish: expected 202, got 409 {"detail":"The operation is not allowed while the offering record is PUBLISHED","status":409,"title":"Not allowed in the current state","type":"urn:problem-type:simpl:domeBridge:invalidState","correlationId":"<hex>"}`
   - failed step: Given svc-1 has state PUBLISHED with aiServiceVersion 1.0 (7); Given svc-1 has state PUBLISHED (7); Given svc-1 has state ALIGNING (3)
   - in 3 features, for example: DOME-15 AC19 (corner); DOME-15 AC20 (corner)
2. **4 scenarios**: `ASSERT FAILED: expected 200, got 503 {"status":503,"title":"DOME is not available","type":"urn:problem-type:simpl:domeBridge:domeUnavailable","correlationId":"<hex>"}`
   - failed step: Then it receives 200 OK with Translation AI (1); Then I receive 200 OK (1); Then it receives 200 OK with 20 offerings and total 25 (1)
   - in 1 features, for example: DOME-6 AC10 (corner); DOME-6 AC12 (main)
3. **3 scenarios**: `ASSERT FAILED:`
   - failed step: And the Bridge patches that DOME offering and creates no new one (2); And DOME receives one withdrawal for svc-1 (1)
   - in 2 features, for example: DOME-14 AC14 (corner); DOME-15 AC12 (corner)
4. **3 scenarios**: `ASSERT FAILED: 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t35-ce113f","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t35-ce113f","attempts":<n>,"updatedAt":"<time>","environment":"sandbox`
   - failed step: When the Bridge retries (1); And no record exists for svc-1 (1); Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with attempts 2 (1)
   - in 1 features, for example: DOME-15 AC16 (corner); DOME-15 AC22 (corner)
5. **3 scenarios**: `ASSERT FAILED: timed out after <n> s waiting for offering svc-<n>-559645d9-<n> in ('FAILED',); last read 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t35-ce113f","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t35-`
   - failed step: Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1 (2); Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1 (1)
   - in 1 features, for example: DOME-15 AC25 (corner); DOME-15 AC27 (corner)
6. **3 scenarios**: `ASSERT FAILED: setup: search should succeed: 503 {"status":503,"title":"DOME is not available","type":"urn:problem-type:simpl:domeBridge:domeUnavailable","correlationId":"<hex>"}`
   - failed step: And the last 4 call attempts to DOME each answered 500 (1); And 4 call attempts to DOME answered 500, then 1 succeeded, then 4 more answered 500 (1); And the circuit opened after 5 failed call attempts (1)
   - in 1 features, for example: DOME-6 AC16 (corner); DOME-6 AC17 (corner)
7. **2 scenarios**: `ASSERT FAILED: setup publish: expected 202, got 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t11-ca2ee5","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t11-ca2ee5","attempts":<n>,"updatedAt":"<time>`
   - failed step: Given svc-1 has state FAILED with no domeOfferingId (1); Given svc-1 has state PUBLISHING (1)
   - in 1 features, for example: PUT on a record in state FAILED is refused -- @1.1 ; PUT on a record in state PUBLISHING is refused -- @1.2 
8. **2 scenarios**: `ASSERT FAILED: withdrawal sent while the work was running`
   - failed step: And the Bridge sends no withdrawal for svc-1 before the publication has ended (1); And the Bridge sends no withdrawal for svc-1 before the alignment has ended (1)
   - in 1 features, for example: DOME-14 AC12 (corner); DOME-14 AC13 (corner)
9. **2 scenarios**: `ASSERT FAILED: setup publish: expected 202, got 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t35-ce113f","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t35-ce113f","attempts":<n>,"updatedAt":"<time>`
   - failed step: And svc-1 has state PUBLISHING (1); And svc-1 version 1.0 has state FAILED with no domeOfferingId (1)
   - in 1 features, for example: DOME-15 AC15 (corner); DOME-15 AC17 (corner)
10. **1 scenarios**: `ASSERT FAILED: 200 {"aiServiceId":"lim-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t9-8a6811","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t9-8a6811","attempts":<n>,"updatedAt":"<time>","environment":"sandbox"}`
   - failed step: Then the request is accepted (1)
   - in 1 features, for example: description of 60 KB is accepted -- @1.5 
11. **1 scenarios**: `ASSERT FAILED: 409 {"detail":"The operation is not allowed while the offering record is PUBLISHED","status":409,"title":"Not allowed in the current state","type":"urn:problem-type:simpl:domeBridge:invalidState","correlationId":"<hex>"}`
   - failed step: Then the request is accepted (1)
   - in 1 features, for example: aiServiceVersion of 50 is accepted -- @1.6 
12. **1 scenarios**: `ASSERT FAILED: setup publish: expected 202, got 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"PUBLISHED","domeOfferingId":"po-t17-b18f6f","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t17-b18f6f","attempts":<n>,"updatedAt":"<time>`
   - failed step: When DOME holds two offerings for "svc-1" when the first create fails (1)
   - in 1 features, for example: of two found offerings the one updated last is taken
13. **1 scenarios**: `ASSERT FAILED: onboarding changed: 404 {"status":404,"title":"No such resource","type":"urn:problem-type:simpl:domeBridge:notFound","correlationId":"<hex>"}`
   - failed step: And no onboarding is stored (1)
   - in 1 features, for example: DOME-10 AC10 (corner)
14. **1 scenarios**: `ASSERT FAILED: timed out after <n> s waiting for the DOME offering of svc-<n>-559645d9-<n> to be retired`
   - failed step: And its DOME offering has lifecycleStatus retired (1)
   - in 1 features, for example: DOME-14 AC9 (corner)
15. **1 scenarios**: `ASSERT FAILED: 200 {"aiServiceId":"svc-<n>-559645d9-<n>","aiServiceVersion":"<n>","state":"WITHDRAWN","domeOfferingId":"po-t14-8c7290","href":"http://dome:<n>/tmf-api/productCatalogManagement/v4/productOffering/po-t14-8c7290","attempts":<n>,"updatedAt":"<time>","environment":"sandbox`
   - failed step: And svc-1 later has state WITHDRAWN with no domeOfferingId (1)
   - in 1 features, for example: DOME-14 AC15 (corner)

10 smaller groups (10 scenarios) are in the list below.
