import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { AuthService } from './core/auth.service';
import { ROLE_MANAGER, ROLE_NOTARY, TEMPLATES_URL } from './core/guards';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, EuiButtonComponent],
  templateUrl: './app.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppComponent {
  protected readonly templatesUrl = TEMPLATES_URL;
  private readonly auth = inject(AuthService);
  protected readonly session = this.auth.session;
  protected readonly loginFailed = this.auth.loginFailed;
  protected readonly isApplicant = computed(() => this.session()?.realm === 'applicant');
  protected readonly isNotary = computed(() => this.session()?.realm === 'management' && this.auth.hasRole(ROLE_NOTARY));
  protected readonly isManager = computed(() => this.session()?.realm === 'management' && this.auth.hasRole(ROLE_MANAGER));

  protected async logout(): Promise<void> {
    await this.auth.logout();
  }
}
