import { Routes } from '@angular/router';
import { leaveGuard } from './core/running.service';
import { ParticipantDetailComponent } from './participants/participant-detail.component';
import { ParticipantListComponent } from './participants/participant-list.component';

/**
 * The routes this micro-frontend exposes to the Simpl shell (module federation, './Routes').
 * Guards run on every navigation, query changes included, so a running off-boarding is never left unasked (U3).
 */
export const PARTICIPANT_ROUTES: Routes = [
  {
    path: 'identity-provider/participants',
    children: [
      {
        path: '',
        component: ParticipantListComponent,
        canDeactivate: [leaveGuard],
        runGuardsAndResolvers: 'always',
      },
      {
        path: ':participantId',
        component: ParticipantDetailComponent,
        canDeactivate: [leaveGuard],
        runGuardsAndResolvers: 'always',
      },
    ],
  },
];

export default PARTICIPANT_ROUTES;
