import { inject } from '@angular/core';
import { CanDeactivateFn, Routes } from '@angular/router';
import { ParticipantDetailComponent } from './participant-detail.component';
import { ParticipantListComponent } from './participant-list.component';
import { RunningService } from './running.service';
import { t } from './texts';

/** In-app navigation is held while an off-boarding runs (U3, P4). */
export const leaveGuard: CanDeactivateFn<unknown> = () => {
  const running = inject(RunningService);
  return !running.running() || window.confirm(t('offb.running.leaveWarning'));
};

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'identity-provider/participants' },
  { path: 'identity-provider/participants', component: ParticipantListComponent, canDeactivate: [leaveGuard] },
  {
    path: 'identity-provider/participants/:participantId',
    component: ParticipantDetailComponent,
    canDeactivate: [leaveGuard],
  },
  { path: '**', redirectTo: 'identity-provider/participants' },
];
