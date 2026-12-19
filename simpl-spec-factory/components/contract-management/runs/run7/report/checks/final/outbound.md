# Outbound addresses (code and configuration, stub journals)

Engine check (pipeline/outbound_check.py): the paths the build calls against the OpenAPI files of its input; the full path is server path + operation path. Observed: it never stops a run.

Errors: 0. Other: 80.

| Level | Rule | Where | Call | Why |
|---|---|---|---|---|
| warning | UNKNOWN | http://localhost:8596/consent/__calls (stubs, 2072 calls) | `GET /consent/consentAssertions` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-05160dfd0e85` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-06c98b3431ad` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-0a1f6ca78559` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-0fdd588d206c` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-125c6db7d903` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-174b5db1c2d8` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1cc3b05ea838` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1e7ff41b9611` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1e87f6309d3a` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-2038686ccfd1` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-221923339604` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-28b6712ac8d2` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-2d991147e4e9` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-2fdbc4e92f28` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-31c17b3f9ae5` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-339860f6e26a` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-41609a6ec145` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-4169ab0a8869` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-417aee981575` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-41a49c9e9c0b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-4906d5d0c44b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-4c97221785d9` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-54b64f7b10bb` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-5a0a4ffa605e` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-5d2414b67224` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-6ae2676bde68` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-6af48dc8f850` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-6c971a465201` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-709619bb952f` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-71f056cf46bc` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-76ac352eb6ff` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-786a7db08ecd` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-789b4bb23ad5` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-78bc61ba7610` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-7f3c8ddacd1b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-8632bd6b5879` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-918548caf992` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-943c08b91945` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-981eb8c14678` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-9e71dc5905f1` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-a051cd74e1ce` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-a12855ff5239` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-a3862d6acfc5` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-a72cceeb1781` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-aab9cd734680` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-ad950fe17790` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-be783a1cd7d3` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c096ef7675dc` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c756731d3999` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c75bb0d8857b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c76fd18eac7b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c84191e2a496` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-ca2c5946a280` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-ca6edbcc1cdd` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-cb3904e09c3c` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-cbb1d1c718d0` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-dc56eca5020a` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-dcef46e9ae0c` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-dd9009dccb63` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-e14b476e5348` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-e320a2b851b6` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-e478d371977d` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-e5f56f16c4a3` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-f4bddf2f9abc` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-fb75736e2cd7` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-ffa976814381` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/vc-issuer/__calls (stubs, 651 calls) | `GET /vc-issuer/credentials/status` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/B1YoRMVW` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/J2lOJ0eNw1qL` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/opUt` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/w8` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 20192 calls) | `POST /connector/notifications/{}` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 249 calls) | `POST /connector/signed/{}/false` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 803 calls) | `POST /connector/signed/{}/true` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/counterparty/__calls (stubs, 196 calls) | `POST /counterparty/usageContracts/{}/lifecycleMessages` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/signer/__calls (2 hosts, 1284 calls) | `POST /signer/signatures` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/signer/__calls (stubs, 636 calls) | `POST /signer/signatures/validation` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/vc-issuer/__calls (2 hosts, 1293 calls) | `POST /vc-issuer/credentials` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/wallet/__calls (stubs, 1404 calls) | `POST /wallet/credentials` | no operation in the input specifications matches |
