import { Component, computed, inject } from '@angular/core';
import { NavigationStart, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_ALERT } from '@eui/components/eui-alert';
import { AuthService, ROLE_APPLICANT, ROLE_MANAGER, ROLE_NOTARY } from './core/auth.service';
import { MessagesService } from './core/messages.service';
import { APPLICANT_LIST, MIME_TYPES_PAGE, NOTARY_LIST, TEMPLATES_PAGE } from './core/domain';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ...EUI_BUTTON, ...EUI_ALERT],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly messages = inject(MessagesService);
  private readonly router = inject(Router);

  protected readonly links = computed(() => {
    const roles = this.auth.roles();
    const l: { path: string; label: string; exact: boolean }[] = [];
    if (roles.includes(ROLE_APPLICANT)) l.push({ path: APPLICANT_LIST, label: 'My onboarding requests', exact: false });
    if (roles.includes(ROLE_NOTARY)) l.push({ path: NOTARY_LIST, label: 'Onboarding requests', exact: true });
    if (roles.includes(ROLE_MANAGER)) {
      l.push({ path: TEMPLATES_PAGE, label: 'Onboarding procedures', exact: false });
      l.push({ path: MIME_TYPES_PAGE, label: 'MIME types', exact: false });
    }
    return l;
  });

  constructor() {
    // Messages belong to the page they were raised on.
    let first = true;
    this.router.events.subscribe((e) => {
      if (e instanceof NavigationStart) {
        if (!first) this.messages.clear();
        first = false;
      }
    });
  }

  protected logout(): void {
    void this.auth.logout();
  }
}
