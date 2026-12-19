# Outbound addresses (code and configuration, stub journals)

Engine check (pipeline/outbound_check.py): the paths the build calls against the OpenAPI files of its input; the full path is server path + operation path. Observed: it never stops a run.

Errors: 0. Other: 36.

| Level | Rule | Where | Call | Why |
|---|---|---|---|---|
| warning | UNKNOWN | http://localhost:8596/consent/__calls (stubs, 773 calls) | `GET /consent/consentAssertions` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-05160dfd0e85` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-0a1f6ca78559` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-125c6db7d903` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1cc3b05ea838` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1e7ff41b9611` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-1e87f6309d3a` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-28b6712ac8d2` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-4169ab0a8869` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-54b64f7b10bb` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-6c971a465201` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-71f056cf46bc` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-786a7db08ecd` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-789b4bb23ad5` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-78bc61ba7610` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-7f3c8ddacd1b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-a3862d6acfc5` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-aab9cd734680` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c096ef7675dc` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-c76fd18eac7b` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-ca6edbcc1cdd` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-dc56eca5020a` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/participants/__calls (stubs, 1 calls) | `GET /participants/participants/did:web:consumer-e320a2b851b6` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/vc-issuer/__calls (stubs, 206 calls) | `GET /vc-issuer/credentials/status` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/B1YoRMVW` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/J2lOJ0eNw1qL` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/opUt` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 2 calls) | `POST /connector/notifications/w8` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 650 calls) | `POST /connector/notifications/{}` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 41 calls) | `POST /connector/signed/{}/false` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/connector/__calls (stubs, 78 calls) | `POST /connector/signed/{}/true` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/counterparty/__calls (stubs, 66 calls) | `POST /counterparty/usageContracts/{}/lifecycleMessages` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/signer/__calls (2 hosts, 248 calls) | `POST /signer/signatures` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/signer/__calls (stubs, 201 calls) | `POST /signer/signatures/validation` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/vc-issuer/__calls (2 hosts, 251 calls) | `POST /vc-issuer/credentials` | no operation in the input specifications matches |
| warning | UNKNOWN | http://localhost:8596/wallet/__calls (stubs, 285 calls) | `POST /wallet/credentials` | no operation in the input specifications matches |
