# Outbound addresses (code and configuration)

Engine check (pipeline/outbound_check.py): the paths the build calls against the OpenAPI files of its input; the full path is server path + operation path. Observed: it never stops a run.

Errors: 0. Other: 1.

| Level | Rule | Where | Call | Why |
|---|---|---|---|---|
| info | RELATIVE | build/work/backend/src/main/java/eu/europa/ec/simpl/schemamanager/notification/ProviderDirectory.java:104 | `/participants/{participantId}/identityAttributes` | no server path: the configured base URL must end with /tier1/v2 |
