# Schema Manager UI: overview

The UI is a single page application (Vue 3, PrimeVue, Tailwind) served by nginx. nginx also proxies
`/v1/` to the Schema Manager backend, so the browser talks to one origin.

Pages:

- Schema list: filters (schema type, status, resource type), paging, client-side sort of the current page,
  download of the latest content, Revoke for PUBLISHED schemas (GA_SCHEMA_ADMIN only).
- New schema: multipart form; SEARCH clears and disables the resource type.
- Schema detail: versions list, download of a version, New version (GA_SCHEMA_ADMIN only).
- New version: changelog and file; the schema type comes from the schema being viewed.

Login is OIDC with Keycloak (authorisation code with PKCE S256). An expired session sends the user to login.
Error texts are listed in `src/i18n/en.ts`; texts fixed by decisions D32, D33 and D35 are tested word for word.
