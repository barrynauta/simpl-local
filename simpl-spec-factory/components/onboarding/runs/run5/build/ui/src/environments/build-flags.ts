/**
 * Build-time flags for the production build.
 * ALLOW_TEST_AUTH must stay false here: the production bundle never honours
 * the test-only 'testAuth' key of config.json, whatever the runtime config says.
 */
export const ALLOW_TEST_AUTH = false;
