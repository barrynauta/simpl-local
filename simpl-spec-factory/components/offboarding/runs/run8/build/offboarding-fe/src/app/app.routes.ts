import { Routes } from '@angular/router';
import { PARTICIPANT_ROUTES } from './remote-routes';

/** Standalone routes: the stack has no Simpl shell, so the remote also runs on its own. */
export const APP_ROUTES: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'identity-provider/participants' },
  ...PARTICIPANT_ROUTES,
  { path: '**', redirectTo: 'identity-provider/participants' },
];
