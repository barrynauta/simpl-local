import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideAnimations } from '@angular/platform-browser/animations';

import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { RUNTIME_CONFIG, RuntimeConfig } from './core/runtime-config';
import { apiInterceptor, IDP_BASE, ONBOARDING_BASE } from './core/api.interceptor';
import { BASE_PATH as ONBOARDING_V1_BASE } from './api/generated/onboarding-v1';
import { BASE_PATH as ONBOARDING_V2_BASE } from './api/generated/onboarding-tier1-v2';
import { BASE_PATH as APPINFO_BASE } from './api/generated/applicationinfo-v1';
import { BASE_PATH as IDP_BASE_PATH } from './api/generated/identityprovider-tier1-v2';

export function buildAppConfig(runtime: RuntimeConfig): ApplicationConfig {
  return {
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideZoneChangeDetection({ eventCoalescing: true }),
      provideAnimations(),
      { provide: RUNTIME_CONFIG, useValue: runtime },
      provideHttpClient(withInterceptors([apiInterceptor])),
      // Generated clients get placeholder base paths; apiInterceptor maps them at call time.
      { provide: ONBOARDING_V1_BASE, useValue: `${ONBOARDING_BASE}/v1` },
      { provide: ONBOARDING_V2_BASE, useValue: `${ONBOARDING_BASE}/tier1/v2` },
      { provide: APPINFO_BASE, useValue: `${ONBOARDING_BASE}/v1` },
      { provide: IDP_BASE_PATH, useValue: `${IDP_BASE}/tier1/v2` },
      provideAppInitializer(() => inject(AuthService).init()),
      provideRouter(routes, withComponentInputBinding()),
    ],
  };
}
