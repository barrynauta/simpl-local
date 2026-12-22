# Stub lint

Engine check (pipeline/stub_lint.py): the WireMock stubs of the build against the OpenAPI files of its input. A stub that answers what no specification has hides a wrong call. Observed: it never stops a run.

Errors: 0. Warnings: 5.

| Level | Rule | Stub | Method and path | Why |
|---|---|---|---|---|
| warning | NO_SPEC | build/work/stubs/src/main/resources/dome/mappings/baseline.json | GET `/tmf-api/productCatalogManagement/v4/productOffering` | no operation in the input specifications matches GET /tmf-api/productCatalogManagement/v4/productOffering |
| warning | NO_SPEC | build/work/stubs/src/main/resources/dome/mappings/baseline.json#1 | POST `/tmf-api/productCatalogManagement/v4/productOffering` | no operation in the input specifications matches POST /tmf-api/productCatalogManagement/v4/productOffering |
| warning | NO_SPEC | build/work/stubs/src/main/resources/dome/mappings/baseline.json#2 | GET `/tmf-api/productCatalogManagement/v4/productOffering/[^/]+` | no operation in the input specifications matches GET /tmf-api/productCatalogManagement/v4/productOffering/{} |
| warning | NO_SPEC | build/work/stubs/src/main/resources/dome/mappings/baseline.json#3 | PATCH `/tmf-api/productCatalogManagement/v4/productOffering/[^/]+` | no operation in the input specifications matches PATCH /tmf-api/productCatalogManagement/v4/productOffering/{} |
| warning | NO_SPEC | build/work/stubs/src/main/resources/dome/mappings/baseline.json#4 | POST `/oauth2/token` | no operation in the input specifications matches POST /oauth2/token |
