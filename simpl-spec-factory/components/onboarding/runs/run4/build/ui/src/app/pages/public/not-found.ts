import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <section class="page-card" data-testid="not-found">
      <h1>Page not found</h1>
      <p>The page you asked for does not exist.</p>
      <a routerLink="/">Go to the start page</a>
    </section>
  `,
})
export class NotFoundPage {}
