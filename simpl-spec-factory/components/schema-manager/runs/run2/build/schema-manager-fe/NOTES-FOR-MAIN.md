# Notes for the main build (frontend)

## Wiring

- Image: build from `work/schema-manager-fe/Dockerfile`, container port 8080, healthcheck `GET /healthz` (in the image).
- Compose: publish `4533:8080`. Environment: `API_UPSTREAM=http://schema-manager-be:8080` (the backend service
  name and port on the compose network), `KEYCLOAK_URL=http://localhost:8293`, `KEYCLOAK_REALM=simpl`,
  `KEYCLOAK_CLIENT_ID=schema-manager-ui`, `API_BASE=/v1`, `DNS_RESOLVER=127.0.0.11` (default).
- nginx passes `/v1/...` unchanged and sends `Host: $http_host`, so backend Location headers come out as
  `http://localhost:4533/v1/...` through the UI.
- When the backend cannot be reached nginx answers 502 with a problem+json body of type
  `urn:problem-type:simpl:internalServerError` (contract has no 502 type).
- Keycloak client `schema-manager-ui`: public, standard flow, PKCE S256, redirect `http://localhost:4533/*`,
  web origin `http://localhost:4533`, audience mapper for the backend audience, roles in `realm_access.roles`.
- E2E: `npm run e2e` with `BASE_URL` (default http://localhost:4533), `TOKEN_URL` (default the build profile
  token endpoint), client `schema-tests`, users ga-admin and ga-viewer. Exit 0 when all checks pass.
- Memory: nginx needs about 10 MiB; a 64 MiB limit and 0.25 CPU are enough.

## Deviations

- `@simpl/vue-components ^2.31.0` is not used: it is not available outside the Simpl package registry.
  The pages use PrimeVue components and Tailwind instead.
- Exact versions are pinned (tech stack gives ranges): vue 3.5.47, vue-router 4.6.5, pinia 3.0.4,
  vue-i18n 11.4.27, primevue 4.5.5, @primeuix/themes 2.0.3, tailwindcss 4.3.5, vite 8.4.2,
  typescript 5.8.3, vitest 4.1.12, prettier 3.6.2, keycloak-js 26.2.5.

## Spec gaps found

- D38 says the UI runs on port 4200; the build profile says 4533. The build profile was followed.
- D32 fixes no text for the success message after create and after a new version. Used:
  'Schema "{name}" created successfully.' and 'Version "{version}" of schema "{name}" created successfully.'
- D32 says a form error shows "the title and one line per description". The UI shows the contract title as
  summary, then the problem detail, then one line per issue description (the detail carries the
  'Syntax Error: ' style prefix the stories ask to show).
- No decided text for network failure, timeout and expired session; texts are in `src/i18n/en.ts`.
- SIMPL-32790 offers 'You do not have permission to view this page.' for 403 on the list; D32 decides one
  text for every failed list load, so 403 also shows 'Could not load schemas. Please try again later.'
- SIMPL-32800 asks to go to the detail page after create; D32 (newer, decided) sends the user back to the
  list with a success message. D32 was followed.
- The versions list has no status column (D11) and no creator column (D30).
