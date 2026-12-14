import { ChangeDetectionStrategy, Component } from '@angular/core';

/** SIMPL-22676 AC5: a request that does not exist or does not belong to the user. */
@Component({
  selector: 'app-no-permission',
  templateUrl: './no-permission.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoPermissionComponent {}
