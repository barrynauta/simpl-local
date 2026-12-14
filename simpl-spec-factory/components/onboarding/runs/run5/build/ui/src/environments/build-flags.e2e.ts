/**
 * Build-time flags for the e2e build only (ng serve --configuration e2e).
 * This file replaces build-flags.ts through angular.json fileReplacements and is
 * never part of the production image.
 */
export const ALLOW_TEST_AUTH = true;
