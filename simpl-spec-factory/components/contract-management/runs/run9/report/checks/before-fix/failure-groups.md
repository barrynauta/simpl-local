## Failure groups (17 failed scenarios, 17 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/credentials/agreements/<uuid>/definitions/def-0d7602450841/create","correlationId":"8848974e-<n>-4a70-a87`
   - failed step: Then the response is the problem 401 (1)
   - in 1 features, for example: The API key is missing or invalid -- @1.3 
2. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract/v1/contractOffers/cn-68ba52c3c4e9","correlationId":"<uuid>"}`
   - failed step: Then the response is the problem 401 (1)
   - in 1 features, for example: Only the connector key delivers offers -- @1.2 
3. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract-ui/v1/contractOffers/cn-265a8bf875df","correlationId":"<uuid>"}`
   - failed step: Then the response is the problem 401 (1)
   - in 1 features, for example: The UI backend accepts only the Contract Manager key on offer creation -- @1.3 
4. **1 scenarios**: `ASSERT FAILED: expected 401, got 403: {"type":"urn:problem-type:simpl:forbidden","title":"Forbidden","status":403,"detail":"Access denied","instance":"/contract-ui/v1/contractOffers","correlationId":"<uuid>"}`
   - failed step: Then the response is the problem 401 (1)
   - in 1 features, for example: The UI backend reading operations need a role -- @1.5 
5. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-f2c64fa28cb8","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-f2c64fa28cb8","resourceName":"Resource f2c64fa28cb8","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given automatic signing of the Provider fails because the wallet is in mode FULL (1)
   - in 1 features, for example: A wallet failure names the storage problem -- @1.2 
6. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-760bb366c011","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-760bb366c011","resourceName":"Resource 760bb366c011","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given automatic signing of the Provider fails because the wallet is in mode CORRUPTED (1)
   - in 1 features, for example: A wallet failure names the storage problem -- @1.3 
7. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-354141162d78","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-354141162d78","resourceName":"Resource 354141162d78","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given automatic signing of the Provider fails because the wallet is in mode FAIL_500 (1)
   - in 1 features, for example: The signing is retried 3 times and issue can sign later
8. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-af364456edbd","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-af364456edbd","resourceName":"Resource af364456edbd","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given automatic signing of the Provider fails because the wallet is in mode FAIL_500 (1)
   - in 1 features, for example: A valid issue body does not change what is signed
9. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-b21b4637f9d8","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-b21b4637f9d8","resourceName":"Resource b21b4637f9d8","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given a Provider-side usage contract "awaiting confirmation" (1)
   - in 1 features, for example: Issue on a record that is not ready -- @1.2 
10. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-42f4e1c7f3dc","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-42f4e1c7f3dc","resourceName":"Resource 42f4e1c7f3dc","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given a Provider-side usage contract "active" (1)
   - in 1 features, for example: Issue on a record that is not ready -- @1.3 
11. **1 scenarios**: `ASSERT FAILED: VC Issuer was not recorded by the stub`
   - failed step: And the VC Issuer was called for this negotiation (1)
   - in 1 features, for example: A valid offer is accepted, signed and waits for the Consumer
12. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-fa81ffc75999","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-fa81ffc75999","resourceName":"Resource fa81ffc75999","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given a Provider-side usage contract "active" (1)
   - in 1 features, for example: A second usage contract for the same Consumer and resource is refused -- @1.1 
13. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-fcc53527cc23","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-fcc53527cc23","resourceName":"Resource fcc53527cc23","consumerId":"did:web:participant.counterparty.te`
   - failed step: Given a Provider-side usage contract "awaiting confirmation" (1)
   - in 1 features, for example: A second usage contract for the same Consumer and resource is refused -- @1.2 
14. **1 scenarios**: `ASSERT FAILED: state not reached in 10s: 200 {"contractNegotiationId":"cn-de4ffefbd1b2","side":"PROVIDER","contractAgreementId":"<uuid>","resourceDescriptionId":"asset-de4ffefbd1b2","resourceName":"Resource de4ffefbd1b2","consumerId":"did:web:participant.counterparty.te`
   - failed step: And the usage contract has a UTC providerSignatureDate (1)
   - in 1 features, for example: The same credential is submitted again after success
15. **1 scenarios**: `ASSERT FAILED: USAGE_CONTRACT_SIGNED was not recorded by the stub`
   - failed step: And the connector received a "USAGE_CONTRACT_SIGNED" notification (1)
   - in 1 features, for example: The Provider signs only its own claims

2 smaller groups (2 scenarios) are in the list below.
