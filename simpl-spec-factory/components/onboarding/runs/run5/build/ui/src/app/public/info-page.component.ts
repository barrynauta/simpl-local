import { ChangeDetectionStrategy, Component } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';

export const PORTAL_URL = '/onboarding/application/onboarding-requests';

/** D66: the only public page. The button starts the Keycloak login of the applicant realm (and registration from there). */
@Component({
  selector: 'app-info-page',
  imports: [EuiButtonComponent],
  templateUrl: './info-page.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class InfoPageComponent {
  protected accessPortal(): void {
    // A full page load: the applicant realm login runs before the request list opens (D67).
    window.location.assign(PORTAL_URL);
  }
}
