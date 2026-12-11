import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { loadRuntimeConfig } from './app/core/config';
import { AuthService, realmForPath } from './app/core/auth.service';

async function start(): Promise<void> {
  // D68: the configuration is read at container start, so it is fetched before bootstrap.
  const config = await loadRuntimeConfig();
  const auth = new AuthService(config);
  // Protected areas: initialise the realm's session first, so the Keycloak callback in the URL is
  // processed before the router runs. Without a session keycloak-js redirects to the login page.
  const realm = realmForPath(window.location.pathname);
  if (realm) {
    await auth.init(realm, true);
  }
  await bootstrapApplication(App, appConfig(config, auth));
}

start().catch((err) => console.error(err));
