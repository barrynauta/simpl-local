import { ChangeDetectionStrategy, Component } from '@angular/core';

/** D27, REG-010: a logged-in user without the needed role. */
@Component({
  selector: 'app-access-denied',
  templateUrl: './access-denied.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccessDeniedComponent {}
