// env-config.js of schema-manager-fe 1.8.0 (the chart writes it with an init container, charts/templates/deployment.yaml:32-60 of schema-manager-fe v1.8.0).
// Values: authority-gaia-x-edc 1.2.7 charts/templates/application.yaml (simpl_schema_manager_ui env), with :8443 (D21).
window._env_ = {
  PUBLIC_AUTH_KEYCLOAK_SERVER_URL: "https://authority.be.auth.simpl.test:8443",
  PUBLIC_AUTH_KEYCLOAK_REALM: "authority",
  PUBLIC_AUTH_KEYCLOAK_CLIENT_ID: "frontend-cli",
  PUBLIC_SCHEMA_MANAGER_API_URL: "https://authority.be.auth.simpl.test:8443/schema-manager",
};
