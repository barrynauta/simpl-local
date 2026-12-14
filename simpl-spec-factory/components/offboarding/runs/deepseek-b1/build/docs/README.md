# Offboarding service: documentation

This directory holds the design documentation for the Offboarding service (`offboarding-be`) and its
participant list UI (`offboarding-ui`), the component this build produces.

| File | What it covers |
|---|---|
| `README.md` | This index and how to run the stack |
| `architecture.md` | Component, neighbours, interfaces and flow |
| `api-notes.md` | The HTTP API, problem types and the check order |
| `data-model.md` | CDM mapping, logical model, physical schema |
| `threat-model.md` | STRIDE analysis of the interfaces I1 to I15 |
| `operations.md` | Run, observe, backup, restore and recover |
| `glossary.md` | Terms used throughout (copied from the input) |
| `asyncapi.yaml` | The `notifications` message the service publishes |

The traceability of every in-scope story, acceptance criterion and decision to code and tests is in
`../TRACEABILITY.md`. Build and quality notes are in `../BUILD-LOG.md`, `../QUALITY.md`,
`../REUSE.md` and `../DEVIATIONS.md`.

## How to run

The stack is a Docker Compose project (`offb-factory-run7`). From the `work/` directory:

```
./stack.sh up          # build images, start everything, run smoke
./stack.sh down        # stop and remove
./stack.sh store-down-up    # start with the store (PostgreSQL) unavailable
./stack.sh store-down-down  # stop the store-down variant
./stack.sh images      # list the images the compose file resolves
```

`stack.sh up` waits for Keycloak and the backend, then runs `smoke.sh`, which drives one off-boarding
end to end and checks the 401/403 refusals. See `operations.md` for the ports, health endpoints and
the management port.
