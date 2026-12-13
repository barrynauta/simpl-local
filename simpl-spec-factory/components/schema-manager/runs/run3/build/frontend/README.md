# Schema Manager UI (schema-manager-fe)

The user interface of the Simpl-Open Schema Manager, for the Governance Authority: list schemas, create a
schema, create a new version, revoke a schema and download schema content. It uses only the public API of the
Schema Manager (`/v1`), which nginx proxies to the backend.

## Stack

Vue 3, Vite, TypeScript, PrimeVue (unstyled, with the theme CSS of `@simpl/vue-components`), Tailwind CSS,
pinia, vue-router, vue-i18n (the shared instance of `@simpl/vue-components`), keycloak-js for the login.

## Run

The UI is built and started by `bash stack.sh up` in `work/` and served at http://localhost:4533.
Log in as `ga-admin` (all actions) or `ga-viewer` (read only), password `Password1!`.

For development: `npm ci`, then `npm run dev` (port 4533, proxies `/v1` to http://localhost:8296).
`npm ci` needs the registry of the `@simpl` scope, which `.npmrc` sets.

## Scripts

| Script           | What it does                                                                                     |
| ---------------- | ------------------------------------------------------------------------------------------------ |
| `npm run build`  | type check and production build into `dist/`                                                     |
| `npm test`       | unit and component tests with Vitest, coverage report in `coverage/` (line threshold 80 percent) |
| `npm run lint`   | Prettier check and type check                                                                    |
| `npm run format` | Prettier write                                                                                   |

## End-to-end checks

Against the running stack:

- `bash e2e/check.sh`: nginx and the API through the proxy on error paths (401, 403, 400, 409, 404).
- `e2e/.venv/bin/python e2e/axe_check.py`: WCAG 2.1 AA check (axe-core) of the list and details pages.
- `e2e/.venv/bin/python e2e/ui_check.py`: browser checks with Playwright for Python (create the venv with
  `python3 -m venv e2e/.venv && e2e/.venv/bin/pip install -r e2e/requirements.txt`).

## Configuration

Build-time variables (Vite): `VITE_KEYCLOAK_URL` (default http://localhost:8293), `VITE_KEYCLOAK_REALM`
(simpl), `VITE_KEYCLOAK_CLIENT_ID` (schema-manager-ui).

More in `documents/`.
