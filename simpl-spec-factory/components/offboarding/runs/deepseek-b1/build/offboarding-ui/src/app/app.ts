import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { userName, hasRole } from './config';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  template: `
    <header style="background:#0b57d0;color:#fff;padding:10px 16px;display:flex;justify-content:space-between;">
      <span>{{ title }}</span>
      <span>{{ user }}</span>
    </header>
    <router-outlet></router-outlet>
  `,
})
export class App {
  title = 'Identity Provider';
  get user(): string {
    return userName() ? userName() + (hasRole('IATTR_M') ? ' (IATTR_M)' : '') : '';
  }
}
