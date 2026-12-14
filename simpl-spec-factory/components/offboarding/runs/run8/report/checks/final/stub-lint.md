# Stub lint

Engine check (pipeline/stub_lint.py): the WireMock stubs of the build against the OpenAPI files of its input. A stub that answers what no specification has hides a wrong call. Observed: it never stops a run.

Errors: 0. Warnings: 3.

| Level | Rule | Stub | Method and path | Why |
|---|---|---|---|---|
| warning | BASE_DIFFERS | build/work/stack/stubs/mappings/usersroles-get.json | GET `/usersroles/users/[0-9a-fA-F-]{36}` | stack prefix /usersroles in place of the server path /tier1/v2: right only if production configures the base URL with it |
| warning | BASE_DIFFERS | build/work/stack/stubs/mappings/usersroles-put.json | PUT `/usersroles/users/[0-9a-fA-F-]{36}` | stack prefix /usersroles in place of the server path /tier1/v2: right only if production configures the base URL with it |
| warning | NO_SPEC | build/work/stack/stubs/mappings/onboarding-users.json | GET `/onboarding/v1/participants/[0-9a-fA-F-]{36}/tier1Users` | no operation in the input specifications matches GET /onboarding/v1/participants/{}/tier1Users |
