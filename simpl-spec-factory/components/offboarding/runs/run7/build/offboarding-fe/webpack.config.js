// Module federation (decision D160): the Simpl shell loads the routes of this micro-frontend as a remote.
// Standalone, the application is built with the Angular application builder (angular.json) and needs no federation.
const { shareAll, withModuleFederationPlugin } = require('@angular-architects/module-federation/webpack');

module.exports = withModuleFederationPlugin({
  name: 'offboardingFe',
  filename: 'remoteEntry.js',
  exposes: {
    './Routes': './src/app/offboarding.routes.ts',
  },
  shared: {
    ...shareAll({ singleton: true, strictVersion: true, requiredVersion: 'auto' }),
  },
});
