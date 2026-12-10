import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, TimeoutError, map, timeout } from 'rxjs';
import { APP_CONFIG, REREAD_TIMEOUT_MS, UI_TIMEOUT_MS } from './config';
import { ForcedRequest, Offboarding, Participant, ParticipantPage, ParticipantStatus } from './models';
import { ApiError, toApiError } from './problem';
import { toApiParams } from './list-query';

/** Turns whatever a call failed with into the ApiError the dialogs work with. */
export function asApiError(error: unknown): ApiError {
  if (error instanceof TimeoutError) {
    return { status: 0, code: null, timedOut: true };
  }
  if (error instanceof HttpErrorResponse) {
    return toApiError(error.status, error.error);
  }
  return { status: 0, code: null };
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly config = inject(APP_CONFIG);
  private readonly uiTimeout = inject(UI_TIMEOUT_MS);
  private readonly rereadTimeout = inject(REREAD_TIMEOUT_MS);

  private get api(): string {
    return this.config.apiBase;
  }
  private get idp(): string {
    return this.config.idpBase;
  }

  // ---- Identity Provider (Tier 1 v2) ----

  listParticipants(statuses: ParticipantStatus[], page: number): Observable<ParticipantPage> {
    const params = new HttpParams({ fromObject: toApiParams(statuses, page) });
    return this.http.get<ParticipantPage>(`${this.idp}/participants`, { params });
  }

  getParticipant(id: string): Observable<Participant> {
    return this.http.get<Participant>(`${this.idp}/participants/${encodeURIComponent(id)}`);
  }

  /** The participant read again after an error (P6); fails fast so the error text is not held back for long. */
  rereadParticipant(id: string): Observable<Participant> {
    return this.getParticipant(id).pipe(timeout(this.rereadTimeout));
  }

  /** Revoke, suspend or re-activate the credential in use (updateCredential). */
  setCredentialStatus(
    credentialId: string,
    status: 'REVOKED' | 'SUSPENDED' | 'VALID',
    reason: string,
  ): Observable<unknown> {
    return this.http.patch(`${this.idp}/credentials/${encodeURIComponent(credentialId)}`, { status, reason });
  }

  /** Renew: the manual renewal, createCredential. */
  renewCredential(participantId: string, reason: string): Observable<unknown> {
    return this.http.post(`${this.idp}/participants/${encodeURIComponent(participantId)}/credentials`, { reason });
  }

  // ---- Offboarding API ----

  offboard(participantId: string, reason: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(`${this.api}/participants/${encodeURIComponent(participantId)}/offboardings`, { reason })
      .pipe(timeout(this.uiTimeout));
  }

  getOffboarding(participantId: string, offboardingId: string): Observable<Offboarding> {
    return this.http.get<Offboarding>(
      `${this.api}/participants/${encodeURIComponent(participantId)}/offboardings/${encodeURIComponent(offboardingId)}`,
    );
  }

  createForcedRequest(participantId: string, reason: string): Observable<ForcedRequest> {
    return this.http
      .post<ForcedRequest>(`${this.api}/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests`, {
        reason,
      })
      .pipe(timeout(this.uiTimeout));
  }

  listPendingForcedRequests(participantId: string): Observable<ForcedRequest[]> {
    const params = new HttpParams().set('states', 'PENDING');
    return this.http
      .get<{ items?: ForcedRequest[] }>(
        `${this.api}/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests`,
        { params },
      )
      .pipe(map((body) => body.items ?? []));
  }

  confirmForcedRequest(participantId: string, requestId: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(
        `${this.api}/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests/${encodeURIComponent(
          requestId,
        )}/confirmation`,
        null,
      )
      .pipe(timeout(this.uiTimeout));
  }

  cancelForcedRequest(participantId: string, requestId: string): Observable<ForcedRequest> {
    return this.http
      .post<ForcedRequest>(
        `${this.api}/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests/${encodeURIComponent(
          requestId,
        )}/cancellation`,
        null,
      )
      .pipe(timeout(this.uiTimeout));
  }
}
