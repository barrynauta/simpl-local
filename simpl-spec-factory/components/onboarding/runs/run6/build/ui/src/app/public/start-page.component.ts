import { Component, inject, signal } from '@angular/core';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { AuthService } from '../core/auth.service';

export const START_TITLE = 'Public Dataspace Onboarding Site';
export const START_TEXT =
  'Apply to become a participant of the data space. Log in, or register a new account, to create an onboarding request for your organisation and follow it until the governance authority decides on it.';
export const START_BUTTON = 'Access the onboarding portal';
export const APPLICANT_LANDING = '/onboarding/application/onboarding-requests';

/** D66: the one public page; its button starts the applicant Keycloak login (and from there registration). */
@Component({
  selector: 'app-start-page',
  imports: [...EUI_BUTTON],
  template: `
    <section class="app-page app-start" aria-labelledby="start-title">
      <h1 id="start-title">{{ title }}</h1>
      <p class="app-start__text">{{ text }}</p>
      <button euiButton euiPrimary type="button" [disabled]="busy()" (click)="access()">{{ button }}</button>
    </section>
  `,
})
export class StartPageComponent {
  private readonly auth = inject(AuthService);
  get title() {
    return START_TITLE;
  }
  get text() {
    return START_TEXT;
  }
  get button() {
    return START_BUTTON;
  }
  readonly busy = signal(false);

  async access(): Promise<void> {
    this.busy.set(true);
    try {
      await this.auth.login('applicant', `${window.location.origin}${APPLICANT_LANDING}`);
    } finally {
      this.busy.set(false);
    }
  }
}
