# Notes on the Schema Manager UI

## Screens and decided texts

| Place                                                  | Text                                                                                                          | Decision |
| ------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------- | -------- |
| Create form, 409 same name                             | A schema with that name already exists.                                                                       | D32      |
| Create form and new version form, 409 published SEARCH | There exists already a published federated search schema definition                                           | D32      |
| Forms, 400                                             | the problem title, then one line for the detail and one per validation issue                                  | D22, D32 |
| List load failure                                      | Could not load schemas. Please try again later. (no table, no filters, no paging)                             | D32      |
| Revoke popup                                           | Do you want to revoke "{name}"? with Cancel and Confirm                                                       | D33      |
| Revoke success                                         | Success / Schema status changed                                                                               | D33      |
| Download success                                       | Schema "{name}" has been downloaded successfully; Schema "{name}" version "{version}" downloaded successfully | D35      |
| Download failure                                       | Download Error with the problem detail                                                                        | D35      |
| 401 anywhere                                           | the user is sent to the Keycloak login                                                                        | D26, D32 |
| 403                                                    | You do not have permission to perform this action.                                                            | D26      |

Texts without a decision (create success 'Schema "{name}" created', new version success, the versions load
error, the empty list 'No schemas found.' from SIMPL-32258) are in `src/locales/en.json`.

## Problem types

`src/api/problems.ts` splits the `type` URN on ':' (`urn:problem-type:<namespace>:<name>`). Namespace `simpl`
gives badRequest, unauthorized, forbidden, notFound, methodNotAllowed, notAcceptable, conflict,
payloadTooLarge, unsupportedMediaType, internalServerError, serviceUnavailable; `urn:problem-type:iana:notFound`
gives the 'Not Found' kind of D47. Any other type falls back to the HTTP status. Each kind has a component test
in `tests/unit/problem-texts.spec.ts` that shows its decided text in the UI.

## Labels that differ from values (DDD-05)

| Value               | Label                             |
| ------------------- | --------------------------------- |
| schemaType RESOURCE | Resource description schema (D36) |
| schemaType SEARCH   | Federated search schema (D36)     |

Status values (PUBLISHED, REVOKED) and resource types (Data, Application, Infrastructure) are shown as stored.

## Use of @simpl/vue-components 2.31.6 (REUSE: ui-components)

Used: SButton, SModal (revoke popup), SFeedbackMessage (form error box), SPaginator (wrapped in
`src/components/PagingControls.vue`, which names its four icon buttons for screen readers and hides it on an
empty result; the library has no prop for either), SLoadingSpinner, the shared
vue-i18n instance with `registerLocaleMessages`, and the theme CSS (base-theme.css, primevue-theme.css) with
PrimeVue in unstyled mode.

Not used, with the reason:

- **SToastNotification**: the library bundles its own copy of PrimeVue `useToast` with a private injection
  symbol and exports no ToastService, so an application cannot provide the toast service the component needs
  ("No PrimeVue Toast provided!"). Each instance also renders its own Toast container. The UI uses the PrimeVue
  Toast it wraps directly (`src/components/NotificationArea.vue`).
- **SInput, SSelect, SInputTextarea, SFileSelect**: their props are not typed in the published declarations
  (generic attribute bags), so native inputs with Tailwind classes and labels are used for the form fields,
  which keeps the inline validation and accessibility under test.
- The library declares `tailwindcss` 4.2.1 exactly as a peer and as a dependency; the technology stack asks for
  ^4.3.2. `package.json` overrides it to the application's Tailwind (4.3.5).

## Libraries outside the technology stack

- `keycloak-js` 26.2.5: login with the authorization code flow and PKCE (S256) against the realm `simpl`, public
  client `schema-manager-ui`. The stack names no OAuth client library for the UI; keycloak-js is the client of
  the identity provider the build profile runs.
- Dev only: `@vitejs/plugin-vue`, `@tailwindcss/vite`, `@vitest/coverage-v8`, `@vue/test-utils`, `jsdom`,
  `vue-tsc`, and Playwright for Python (e2e only, outside package.json).

## Known limits

- Sorting is on the rows of the current page only, in the browser (D31).
- The CSP allows `style-src 'unsafe-inline'`: PrimeVue sets inline style attributes (dialog, toast positions).
- The bundle is large (about 2.9 MB, 0.8 MB gzipped) because `@simpl/vue-components` ships as one module with
  its icon set and JSON Forms.

## Runtime settings (MACH-07)

The image is the same for every environment. At start the nginx entrypoint renders
`templates/default.conf.template` with `BACKEND_URL`, `KEYCLOAK_URL`, `KEYCLOAK_REALM` and `KEYCLOAK_CLIENT_ID`
(defaults in the Dockerfile, values in the chart). The UI reads `/config.json` before login
(`loadSettings` in `src/auth/auth.ts`) and falls back to the build-time defaults when it is missing.
