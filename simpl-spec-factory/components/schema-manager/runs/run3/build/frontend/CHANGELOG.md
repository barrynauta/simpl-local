# Changelog

All notable changes of the Schema Manager UI. The format follows Keep a Changelog; versions follow SemVer.

## [1.0.0] - 2026-12-13

### Added

- Schema list with filters (status, schema type, resource type), paging, and sorting of the current page.
- Schema page with the versions list, the latest content download and the version downloads.
- Create schema form and new version form with inline validation and the decided error texts.
- Revoke with a confirmation popup.
- Login with Keycloak (authorization code with PKCE); write actions need GA_SCHEMA_ADMIN.
