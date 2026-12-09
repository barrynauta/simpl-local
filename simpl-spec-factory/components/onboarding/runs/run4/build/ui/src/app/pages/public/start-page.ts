import { Component, inject } from '@angular/core';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { AuthService } from '../../core/auth.service';

/**
 * Public start page (D66, SIMPL-22684/AC1, SIMPL-23304/AC1): title, a short text and the
 * 'Access the onboarding portal' button, shown whether eIDAS is enabled or not. Keycloak's login
 * page offers registration (D3) and, when configured, the external eIDAS identity provider.
 */
@Component({
  selector: 'app-start-page',
  imports: [...EUI_BUTTON],
  template: `
    <section class="page-card start-page">
      <h1 data-testid="start-title">Welcome to the Simpl-Open data space onboarding portal</h1>
      <p data-testid="start-text">
        Organisations that want to join the data space apply here. Log in or register, create an onboarding request
        for your organisation, upload the documents the onboarding procedure asks for and submit the request to the
        governance authority for review. You can follow the status of your requests at any time.
      </p>
      <div class="toolbar">
        <button euiButton euiPrimary type="button" data-testid="access-portal" (click)="access()">
          Access the onboarding portal
        </button>
      </div>
      <p class="note">
        Governance authority staff:
        <a href="#" data-testid="authority-login" (click)="authority($event)">Governance authority login</a>
      </p>
    </section>
  `,
})
export class StartPage {
  private readonly auth = inject(AuthService);

  access(): void {
    void this.auth.login('applicant', '/landing');
  }

  authority(e: Event): void {
    e.preventDefault();
    void this.auth.login('management', '/landing');
  }
}
