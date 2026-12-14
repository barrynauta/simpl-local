import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { appConfig } from './app/app.config';
import { loadRuntimeConfig } from './app/core/config';
import { ALLOW_TEST_AUTH } from './environments/build-flags';

// D68: the runtime config is read before the app starts.
loadRuntimeConfig(async (input, init) => fetch(input, init), ALLOW_TEST_AUTH)
  .then(async (config) => bootstrapApplication(AppComponent, appConfig(config)))
  .catch((error: unknown) => {
    console.error(error);
  });
