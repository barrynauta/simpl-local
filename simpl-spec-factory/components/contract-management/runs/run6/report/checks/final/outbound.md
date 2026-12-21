# Outbound addresses (code and configuration)

Engine check (pipeline/outbound_check.py): the paths the build calls against the OpenAPI files of its input; the full path is server path + operation path. Observed: it never stops a run.

Errors: 0. Other: 16.

| Level | Rule | Where | Call | Why |
|---|---|---|---|---|
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/config/CmConfig.java:93 | `/agreements/search` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:92 | `/agreements/search` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:116 | `/agreements/{contractAgreementId}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:196 | `/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:124 | `/agreements/{contractAgreementId}/file` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:73 | `/agreements/{contractNegotiationId}/search` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:233 | `/contractOffers/{contractNegotiationId}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-ui/src/main/java/eu/simpl/contract/ui/web/OfferController.java:42 | `/contractOffers/{contractNegotiationId}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-ui/src/main/java/eu/simpl/contract/ui/web/OfferController.java:69 | `/contractOffers/{contractNegotiationId}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:244 | `/contractOffers/{contractNegotiationId}/{operation}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-ui/src/main/java/eu/simpl/contract/ui/web/OfferController.java:78 | `/contractOffers/{contractNegotiationId}/{operation}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/client/PartyClient.java:43 | `/contractOffers/{id}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-ui/src/main/java/eu/simpl/contract/ui/service/OfferService.java:91 | `/contractOffers/{id}/{operation}` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:160 | `/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:175 | `/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue` | no server path: the configured base URL must end with /contract/v1 |
| info | RELATIVE | build/work/backend/contract-manager/src/main/java/eu/simpl/contract/manager/web/ConnectorController.java:215 | `/verifications/{contractNegotiationId}` | no server path: the configured base URL must end with /contract/v1 |
