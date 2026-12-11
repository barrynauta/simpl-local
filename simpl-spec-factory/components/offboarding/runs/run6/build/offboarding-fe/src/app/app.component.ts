import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './auth.service';
import { t } from './texts';

@Component({
  selector: 'offb-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet],
  template: `
    <header class="top">
      <strong data-testid="app-title">{{ t('app.title') }}</strong>
      <span data-testid="app-user">{{ user }}</span>
    </header>
    <main><router-outlet /></main>
  `,
})
export class AppComponent {
  protected readonly t = t;
  private readonly auth = inject(AuthService);
  protected readonly user = t('app.user', {
    userName: this.auth.userName(),
    role: this.auth.isOperator() ? 'IATTR_M' : this.auth.roles()[0] ?? '',
  });
}
