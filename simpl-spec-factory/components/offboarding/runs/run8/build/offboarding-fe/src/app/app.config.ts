import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, withRouterConfig } from '@angular/router';
import {
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  createInterceptorCondition,
  includeBearerTokenInterceptor,
  provideKeycloak,
  withAutoRefreshToken,
  AutoRefreshTokenService,
  UserActivityService,
  IncludeBearerTokenCondition,
} from 'keycloak-angular';
import { APP_ROUTES } from './app.routes';
import { APP_CONFIG, AppConfig } from './core/config';
import { correlationInterceptor } from './core/correlation.interceptor';

function escapeRegExp(text: string): string {
  return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

/** The bearer token goes only to the Offboarding API and the Identity Provider API of this origin. */
export function bearerConditions(config: AppConfig): IncludeBearerTokenCondition[] {
  return [config.apiBase, config.idpBase].map((base) =>
    createInterceptorCondition<IncludeBearerTokenCondition>({
      urlPattern: new RegExp(
        `^(${escapeRegExp(window.location.origin)})?${escapeRegExp(base.replace(/\/$/, ''))}(/.*)?$`,
        'i',
      ),
      bearerPrefix: 'Bearer',
    }),
  );
}

export function appConfig(config: AppConfig): ApplicationConfig {
  return {
    providers: [
      provideZoneChangeDetection({ eventCoalescing: true }),
      { provide: APP_CONFIG, useValue: config },
      provideKeycloak({
        config: { url: config.keycloakUrl, realm: config.realm, clientId: config.clientId },
        initOptions: {
          onLoad: 'login-required',
          pkceMethod: 'S256',
          checkLoginIframe: false,
        },
        features: [withAutoRefreshToken({ onInactivityTimeout: 'none', sessionTimeout: 3600000 })],
        providers: [AutoRefreshTokenService, UserActivityService],
      }),
      { provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: bearerConditions(config) },
      provideHttpClient(withInterceptors([correlationInterceptor, includeBearerTokenInterceptor])),
      provideRouter(APP_ROUTES, withRouterConfig({ canceledNavigationResolution: 'computed' })),
    ],
  };
}
