# offboarding-fe

Off-boarding screens of the Simpl-Open Identity Provider frontend: the participant list (SC1), the participant detail
(SC2), the off-boarding dialog (D1) and the forced off-boarding dialog (D2), as specified in `specs/ux` of the
off-boarding specification (stories OFFB-18, OFFB-19, OFFB-20, OFFB-27).

- Angular 21 through `@eui/deps-base` 21.4.4, eUI base styles.
- Module federation remote exposing `./Routes`; it also runs standalone.
- Login with Keycloak (keycloak-angular 21, keycloak-js 26), authorization code with PKCE.
- All wording from `src/app/core/texts.json` (a copy of `specs/ux/texts.json`), by key.

## Routes

- `/identity-provider/participants?statuses=OFFBOARDING&statuses=OFFBOARDED&page=2`
- `/identity-provider/participants/{participantId}`

## Commands

    yarn install --frozen-lockfile
    yarn test --coverage
    yarn lint
    yarn build
    docker build -t offboarding-fe .

Guides: `documents/installation-guide.md`, `documents/deployment-guide.md`, `documents/upgrade-guide.md`.
Licence: EUPL-1.2 (`LICENSE`).
