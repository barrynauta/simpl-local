# Documentation

- [architecture.md](architecture.md): components, layers, request flow, store layout, events and e-mail, patterns.
- [api-notes.md](api-notes.md): how the API behaves where the OpenAPI alone does not say it (the decisions).
- [INTERFACES.md](INTERFACES.md): the interfaces the backend calls (Vocabulary Manager, Identity Provider,
  Authentication Provider, Apprise, webhook receivers) and the stubs that stand in for them.
- Component READMEs: `../schema-manager-be/README.md`, `../schema-manager-fe/README.md`.
- The decided OpenAPI: `../schema-manager-be/openapi/openapi.yaml`, served at `GET /v1/openapi.yaml`.
