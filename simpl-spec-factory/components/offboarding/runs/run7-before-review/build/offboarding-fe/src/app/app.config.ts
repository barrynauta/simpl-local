import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import Keycloak from 'keycloak-js';
import { provideKeycloak } from 'keycloak-angular';
import { inject } from '@angular/core';
import { SESSION } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { APP_CONFIG } from './config';
import { AppConfig } from './models';
import { OFFBOARDING_ROUTES } from './offboarding.routes';

/** Login with Keycloak, authorization code with PKCE (client offboarding-ui, realm simpl), from the runtime config. */
export function buildAppConfig(config: AppConfig): ApplicationConfig {
  return {
    providers: [
      provideBrowserGlobalErrorListeners(),
      { provide: APP_CONFIG, useValue: config },
      provideKeycloak({
        config: { url: config.issuer, realm: config.realm, clientId: config.clientId },
        initOptions: { onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false },
      }),
      { provide: SESSION, useFactory: () => inject(Keycloak) },
      provideRouter(OFFBOARDING_ROUTES, withComponentInputBinding()),
      provideHttpClient(withInterceptors([authInterceptor])),
    ],
  };
}
