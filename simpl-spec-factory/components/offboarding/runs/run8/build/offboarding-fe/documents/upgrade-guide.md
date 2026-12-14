# Upgrade guide

## 1.0.0

First version. No data is kept by the UI; an upgrade replaces the image. The page address keeps the list filter
(`statuses=`) and page (`page=`), so links made with 1.0.0 stay valid; unknown status values are dropped with a note.

When the Angular or eUI version changes, the Simpl shell and this remote must share the same major versions of
`@angular/*`, `rxjs`, `keycloak-js` and `keycloak-angular` (singletons in `webpack.config.js`).
