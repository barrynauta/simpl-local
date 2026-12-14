import { Routes } from '@angular/router';
import { ParticipantsList } from './participants-list';
import { ParticipantDetail } from './participant-detail';

export const routes: Routes = [
  { path: 'identity-provider/participants', component: ParticipantsList },
  { path: 'identity-provider/participants/:participantId', component: ParticipantDetail },
  { path: '', pathMatch: 'full', redirectTo: 'identity-provider/participants' },
  { path: '**', redirectTo: 'identity-provider/participants' },
];
