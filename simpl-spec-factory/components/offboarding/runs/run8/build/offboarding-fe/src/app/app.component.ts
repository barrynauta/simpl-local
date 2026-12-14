import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { TextsService } from './core/texts.service';

/** Standalone shell: title, the logged-in user and the routes. */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  template: `
    <header class="app-header">
      <a class="app-title" routerLink="/identity-provider/participants">{{ texts.t('app.title') }}</a>
      <span class="app-user">{{ texts.t('app.user', { userName: auth.userName(), role: auth.roleLabel() }) }}</span>
    </header>
    <main class="app-main">
      <router-outlet />
    </main>
  `,
})
export class AppComponent {
  readonly texts = inject(TextsService);
  readonly auth = inject(AuthService);
}
