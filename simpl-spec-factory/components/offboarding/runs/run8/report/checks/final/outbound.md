# Outbound addresses (code and configuration, stub journals)

Engine check (pipeline/outbound_check.py): the paths the build calls against the OpenAPI files of its input; the full path is server path + operation path. Observed: it never stops a run.

Errors: 0. Other: 13.

| Level | Rule | Where | Call | Why |
|---|---|---|---|---|
| warning | BASE_DIFFERS | http://localhost:8480 | `GET /usersroles/users/{}` | stack prefix /usersroles in place of the server path /tier1/v2: fine only when the base URL in production ends with /tier1/v2 |
| warning | BASE_DIFFERS | http://localhost:8480 | `PUT /usersroles/users/{}` | stack prefix /usersroles in place of the server path /tier1/v2: fine only when the base URL in production ends with /tier1/v2 |
| warning | UNKNOWN | http://localhost:8480 | `GET /onboarding/v1/participants/{}/tier1Users` | no operation in the input specifications matches |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:111 | `/credentials/{id}` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:124 | `/credentials/{id}` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:39 | `/participants/{id}` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestCatalogueClient.java:33 | `/participants/{id}/activeResourceDescriptionSummary` | no server path: the configured base URL must end with /v1 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:83 | `/participants/{id}/credentials` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:50 | `/participants/{id}/status` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestIdentityProviderClient.java:60 | `/participants/{id}/status` | no server path: the configured base URL must end with /tier1/v2 |
| info | RELATIVE | build/work/offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/client/RestUsersRolesClient.java:67 | `/users/{id}` | no server path: the configured base URL must end with /tier1/v2 |
| info | UNMATCHED | http://localhost:8481 (60 hosts, 152 calls) | `GET /contract/v1/activeContractSummary` | no stub answers this call; the path is in the specifications |
| info | UNMATCHED | http://localhost:8480 | `GET /idp/tier1/v2/participants/{}` | no stub answers this call; the path is in the specifications |
