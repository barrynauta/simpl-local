import { Routes } from '@angular/router';
import { ParticipantDetailComponent } from './participant-detail.component';
import { ParticipantListComponent } from './participant-list.component';
import { runningGuard } from './running-state';

/** The routes of the micro-frontend: exposed as './Routes' to the Simpl shell and used by the standalone app. */
export const OFFBOARDING_ROUTES: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'identity-provider/participants' },
  { path: 'identity-provider/participants', component: ParticipantListComponent, canDeactivate: [runningGuard] },
  {
    path: 'identity-provider/participants/:participantId',
    component: ParticipantDetailComponent,
    canDeactivate: [runningGuard],
  },
  { path: '**', redirectTo: 'identity-provider/participants' },
];
