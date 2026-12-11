# offboarding-fe

Angular micro-frontend of the Offboarding component: the participant list (SC1) and detail (SC2) of the Identity
Provider screens with the off-boarding dialogs D1 and D2. Stack (technology-stack.yaml): Angular through
@eui/deps-base 21.4.4, @angular-architects/module-federation 21.2.2, keycloak-angular 21.0.0, keycloak-js 26.2.4,
yarn, Jest 30.4.2 with jest-preset-angular 16.1.5, ESLint, Prettier 2.8.8. All wording comes from
`src/app/texts.json` by key (one exception: the existing "Renew" label, whose text is not in the catalogue).

## Build, run, test

    yarn install
    yarn build            # dist/offboarding-fe/browser
    yarn test             # Jest; yarn test:coverage writes coverage/
    yarn lint
    docker build -t offb-factory-run6-ui:local .   # nginx on port 80, proxies /v1/ and /tier1/v2/

## Runtime

- `/config.json` is read at start (keycloakUrl, realm, clientId, apiBase, idpBase). Login: Keycloak client
  `offboarding-ui`, authorization code with PKCE, `login-required`.
- Routes: `/identity-provider/participants`, `/identity-provider/participants/{participantId}`.
- Role: `IATTR_M` from `realm_access.roles` or `resource_access['offboarding-be'].roles`. Without it the screens are read only.
- List filter: `?statuses=ACTIVE&statuses=OFFBOARDING` (comma separated also read), `page=` counted from 1.
  Unknown values are dropped with a note.
- Module federation: `/remoteEntry.js` is an ES module container (`init`, `get('./app')`). After `get('./app')` the
  shell places `<offboarding-app></offboarding-app>`. Standalone, `index.html` bootstraps `<offb-root>`. This is a
  hand-written container around the esbuild bundle, not a webpack federation build (Angular 21 `@angular/build`
  has no webpack federation); the shell must load it as a module.

## Stable ids (also `data-testid` with the same value)

List: `status-filter-toggle`, `status-filter-panel`, `status-option-{STATUS}`, `chip-{STATUS}`, `chip-remove-{STATUS}`,
`clear-filter`, `filter-note`, `result-count`, `participants-table`, `row-{id}`, `org-link-{id}`, `status-{id}`,
`offboard-{id}`, `repeat-offboard-{id}`, `revoke-{id}`, `suspend-{id}`, `reactivate-{id}`, `pager-prev`, `pager-next`,
`pager-status`, `list-retry`, `list-empty`, `list-error`. A disabled action shows its reason in `{id of the button}-reason` (role tooltip).

Detail: `back-link`, `detail-title`, `detail-id`, `detail-status`, `detail-since`, `status-heading`, `status-detail`,
`forced-pending`, `offboard-button`, `repeat-offboard-button`, `review-forced-button`, `revoke-{credentialId}`,
`suspend-{credentialId}`, `reactivate-{credentialId}`, `renew-{credentialId}`.

Dialog: `offb-dialog`, `offb-reason`, `offb-reason-error`, `offb-confirm-cancel`, `offb-submit`, `offb-close`,
`offb-repeat`, `offb-request-forced`, `offb-forced-hint`, `offb-result-heading`, `offb-status-now`, `offb-checks`,
`check-{CHECK}`, `offb-notification`, `offb-reference`, `offb-error-heading`, `offb-error-text`, `offb-error-status`,
`offb-error-reference`, `forced-reason`, `forced-reason-error`, `forced-cancel`, `forced-submit`, `forced-sent`
(`offb-forced-sent`), `forced-reason-shown`, `forced-own`, `forced-confirm`, `forced-cancel-request`, `forced-cancelled`.

## Behaviour notes

- 75 second limit for the off-boarding call (also the confirmation of a forced request); then `offb.error.noAnswer`.
- Problem type: the part after the last ':' (URN) or the last '/' (URL); the type decides the text. Unknown type or none: `offb.error.unknown`.
- After a 401 the Close action calls `keycloak.login`.
- Leaving the page while an off-boarding runs is held by a router guard and `beforeunload`.
