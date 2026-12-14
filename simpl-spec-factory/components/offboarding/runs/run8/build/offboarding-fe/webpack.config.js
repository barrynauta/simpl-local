const { share, withModuleFederationPlugin } = require('@angular-architects/module-federation/webpack');

// Remote of the Simpl shell. The routes are exposed as './Routes'; the same bundle also runs standalone.
module.exports = withModuleFederationPlugin({
  name: 'offboardingFe',
  exposes: {
    './Routes': './src/app/remote-routes.ts',
  },
  shared: share({
    '@angular/core': { singleton: true, strictVersion: true, requiredVersion: '21.2.25' },
    '@angular/common': { singleton: true, strictVersion: true, requiredVersion: '21.2.25' },
    '@angular/common/http': { singleton: true, strictVersion: true, requiredVersion: '21.2.25' },
    '@angular/router': { singleton: true, strictVersion: true, requiredVersion: '21.2.25' },
    '@angular/platform-browser': { singleton: true, strictVersion: true, requiredVersion: '21.2.25' },
    rxjs: { singleton: true, strictVersion: true, requiredVersion: '7.8.2' },
    'keycloak-js': { singleton: true, strictVersion: true, requiredVersion: '26.2.4' },
    'keycloak-angular': { singleton: true, strictVersion: true, requiredVersion: '21.0.0' },
  }),
});
