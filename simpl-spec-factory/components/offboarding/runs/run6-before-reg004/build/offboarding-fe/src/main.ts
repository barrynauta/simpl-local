import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { provideKeycloak } from 'keycloak-angular';
import { authInterceptor } from './app/api.service';
import { AppComponent } from './app/app.component';
import { DEFAULT_CONFIG, loadConfig } from './app/config';
import { routes } from './app/routes';

async function start(): Promise<void> {
  const cfg = await loadConfig().catch(() => DEFAULT_CONFIG);
  const config: ApplicationConfig = {
    providers: [
      provideRouter(routes),
      provideHttpClient(withInterceptors([authInterceptor])),
      provideKeycloak({
        config: { url: cfg.keycloakUrl, realm: cfg.realm, clientId: cfg.clientId },
        initOptions: { onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false },
      }),
    ],
  };
  await bootstrapApplication(AppComponent, config);
}

if (document.querySelector('offb-root')) {
  void start();
} else {
  // Loaded as a module federation remote (remoteEntry.js): the shell places <offboarding-app>.
  customElements.define(
    'offboarding-app',
    class extends HTMLElement {
      connectedCallback(): void {
        if (!this.querySelector('offb-root')) {
          this.appendChild(document.createElement('offb-root'));
          void start();
        }
      }
    }
  );
}
