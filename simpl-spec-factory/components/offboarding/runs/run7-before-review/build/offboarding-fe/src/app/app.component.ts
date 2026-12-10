import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './auth.service';
import { t } from './texts';

@Component({
  selector: 'offb-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet],
  template: `
    <header class="app-header">
      <span class="app-title">{{ text('app.title') }}</span>
      <span class="app-user" id="app-user">{{ user }}</span>
    </header>
    <main class="app-main"><router-outlet /></main>
  `,
})
export class AppComponent {
  private readonly auth = inject(AuthService);
  readonly text = t;
  readonly user = t('app.user', { userName: this.auth.userName(), role: this.auth.roleLabel() || '-' });
}
