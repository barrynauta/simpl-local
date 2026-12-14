import { APP_INITIALIZER, ApplicationConfig } from '@angular/core';
import { provideRouter, withHashLocation } from '@angular/router';
import { routes } from './app.routes';
import { loadConfig, initKeycloak } from './config';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    {
      provide: APP_INITIALIZER,
      useFactory: () => async () => {
        await loadConfig();
        await initKeycloak();
      },
      multi: true,
    },
  ],
};
