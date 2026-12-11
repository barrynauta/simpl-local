import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { AuthService, ROLE_NOTARY, ROLE_TEMPLATE_MANAGER } from './core/auth.service';

/** Application shell: banner with navigation per area, main landmark with the routed page. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ...EUI_BUTTON],
  template: `
    <a class="app-skip-link" href="#main-content">Skip to main content</a>
    <header class="app-header">
      <div class="app-header__brand">
        <a routerLink="/" class="app-header__title">Simpl-Open Onboarding</a>
      </div>
      @if (realm(); as r) {
        <nav class="app-header__nav" aria-label="Main navigation">
          <ul>
            @if (r === 'applicant') {
              <li><a routerLink="/onboarding/application/onboarding-requests" routerLinkActive="active">My onboarding requests</a></li>
            } @else {
              @if (isNotary()) {
                <li><a routerLink="/onboarding/administration" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Onboarding requests</a></li>
              }
              @if (isTemplateManager()) {
                <li><a routerLink="/onboarding/administration/management/onboarding-procedures" routerLinkActive="active">Onboarding procedure templates</a></li>
                <li><a routerLink="/onboarding/administration/management/mime-types" routerLinkActive="active">MIME types</a></li>
              }
            }
          </ul>
        </nav>
        <div class="app-header__user">
          <span class="app-header__username" data-testid="current-user">{{ username() }}</span>
          <button euiButton euiSecondary euiSizeS type="button" (click)="logout()">Log out</button>
        </div>
      }
    </header>
    <main id="main-content" class="app-main" tabindex="-1">
      <router-outlet />
    </main>
  `,
})
export class App {
  private readonly auth = inject(AuthService);
  readonly realm = this.auth.activeRealm;
  readonly username = computed(() => this.auth.username(this.realm()));
  readonly isNotary = computed(() => this.realm() === 'management' && this.auth.hasRole('management', ROLE_NOTARY));
  readonly isTemplateManager = computed(
    () => this.realm() === 'management' && this.auth.hasRole('management', ROLE_TEMPLATE_MANAGER),
  );

  logout(): void {
    void this.auth.logout();
  }
}
