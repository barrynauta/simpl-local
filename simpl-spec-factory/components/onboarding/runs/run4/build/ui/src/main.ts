import { bootstrapApplication } from '@angular/platform-browser';
import { buildAppConfig } from './app/app.config';
import { App } from './app/app';
import { loadRuntimeConfig } from './app/core/runtime-config';

// D68: the runtime configuration is read before bootstrap.
loadRuntimeConfig()
  .then((cfg) => bootstrapApplication(App, buildAppConfig(cfg)))
  .catch((err) => console.error(err));
