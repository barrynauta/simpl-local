import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService, ROLE_NOTARY, ROLE_TEMPLATE_MANAGER } from '../core/auth.service';

export const ACCESS_DENIED_TITLE = 'Access denied';
export const ACCESS_DENIED_TEXT = 'You do not have the necessary permissions to access this page.';

/** D27, SIMPL-255, SIMPL-271 AC3, REG-010, REG-017: no redirect, a page with the message. */
@Component({
  selector: 'app-access-denied',
  imports: [RouterLink],
  template: `
    <section class="app-page app-access-denied" aria-labelledby="access-denied-title">
      <h1 id="access-denied-title">{{ title }}</h1>
      <div class="app-alert app-alert--error" role="alert">
        <p class="app-alert__message">{{ text }}</p>
      </div>
      @if (isTemplateManager || isNotary) {
        <p>Pages you can use:</p>
        <ul>
          @if (isNotary) {
            <li><a routerLink="/onboarding/administration">Onboarding requests</a></li>
          }
          @if (isTemplateManager) {
            <li><a routerLink="/onboarding/administration/management/onboarding-procedures">Onboarding procedure templates</a></li>
          }
        </ul>
      }
    </section>
  `,
})
export class AccessDeniedComponent {
  private readonly auth = inject(AuthService);
  get title() {
    return ACCESS_DENIED_TITLE;
  }
  get text() {
    return ACCESS_DENIED_TEXT;
  }
  readonly isNotary = this.auth.hasRole('management', ROLE_NOTARY);
  readonly isTemplateManager = this.auth.hasRole('management', ROLE_TEMPLATE_MANAGER);
}

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <section class="app-page" aria-labelledby="not-found-title">
      <h1 id="not-found-title">Page not found</h1>
      <p>The page you asked for does not exist.</p>
      <p><a routerLink="/">Go to the start page</a></p>
    </section>
  `,
})
export class NotFoundComponent {}
