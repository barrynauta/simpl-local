# offboarding-fe

User interface of the Offboarding component of Simpl-Open: the participant list (SC1) and detail (SC2) of the Identity Provider frontend with the off-boarding dialog (D1) and the forced off-boarding dialog (D2).

- Angular 21 with `@eui/deps-base` 21.4.4, module federation (`@angular-architects/module-federation`), `keycloak-angular`, Jest, yarn.
- Routes: `/identity-provider/participants` and `/identity-provider/participants/{participantId}`; `/` leads to the list.
- Texts come from `src/app/texts.json` (the catalogue `specs/ux/texts.json`), by key.
- Login with Keycloak (client `offboarding-ui`, authorization code with PKCE); configuration from `/config.json`.

See `documents/` for installation, deployment and upgrade, `UI-NOTES.md` for the assumptions of this build, and `CHANGELOG.md`.

    yarn install && yarn test:cov && yarn build
    docker build -t offboarding-fe .

Licence: EUPL-1.2, see LICENSE and NOTICE.
