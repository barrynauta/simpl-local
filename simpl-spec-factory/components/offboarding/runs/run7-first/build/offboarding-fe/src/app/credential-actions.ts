import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { Participant } from './models';

export type CredentialAction = 'revoke' | 'suspend' | 'reactivate' | 'renew';

const REASON = 'Set by an operator in the participant list.';

/** The existing credential actions call the published Identity Provider operations (E109). Null: nothing to call. */
export function credentialCall(
  api: ApiService,
  action: CredentialAction,
  participant: Participant,
): Observable<unknown> | null {
  if (action === 'renew') {
    return api.renewCredential(participant.id, REASON);
  }
  const credentialId = participant.credential?.credentialId;
  if (!credentialId) {
    return null;
  }
  const status = { revoke: 'REVOKED', suspend: 'SUSPENDED', reactivate: 'VALID' }[action] as
    | 'REVOKED'
    | 'SUSPENDED'
    | 'VALID';
  return api.setCredentialStatus(credentialId, status, REASON);
}
