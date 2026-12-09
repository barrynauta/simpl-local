import { Component, inject } from '@angular/core';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { AuthService } from '../../core/auth.service';

export const ACCESS_DENIED_TITLE = 'Access denied';
export const ACCESS_DENIED_TEXT = 'You do not have the necessary permissions to access this page.';

/** Access denied (SIMPL-255/AC3, SIMPL-271/AC3, D27, SIMPL-22676/AC5). */
@Component({
  selector: 'app-access-denied',
  imports: [...EUI_BUTTON],
  template: `
    <section class="page-card" data-testid="access-denied">
      <h1>{{ title }}</h1>
      <p>{{ text }}</p>
      @if (auth.authenticated()) {
        <button euiButton euiSecondary type="button" (click)="auth.logout()">Log out</button>
      }
    </section>
  `,
})
export class AccessDeniedPage {
  protected readonly auth = inject(AuthService);
  protected readonly title = ACCESS_DENIED_TITLE;
  protected readonly text = ACCESS_DENIED_TEXT;
}
