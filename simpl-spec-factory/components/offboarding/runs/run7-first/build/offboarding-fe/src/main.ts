import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { buildAppConfig } from './app/app.config';
import { loadConfig } from './app/config';

// The runtime configuration (/config.json, written by the container entrypoint) is read before the app starts.
loadConfig()
  .then((config) => bootstrapApplication(AppComponent, buildAppConfig(config)))
  .catch((error) => console.error(error));
