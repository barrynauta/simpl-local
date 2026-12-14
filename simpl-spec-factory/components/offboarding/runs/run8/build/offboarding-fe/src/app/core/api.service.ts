import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, timeout } from 'rxjs';
import { APP_CONFIG, OFFBOARDING_TIMEOUT_MS } from './config';
import {
  CredentialStatus,
  ForcedOffboardingRequest,
  Offboarding,
  Participant,
  ParticipantPage,
  ParticipantStatus,
} from './models';

export const PAGE_SIZE = 10;

/** Reason sent with the existing credential actions; the existing frontend flows are not part of this build (D111). */
export const CREDENTIAL_ACTION_REASON = 'Changed by the governance authority operator.';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly config = inject(APP_CONFIG);
  private readonly waitMs = inject(OFFBOARDING_TIMEOUT_MS);

  private idp(path: string): string {
    return `${this.config.idpBase.replace(/\/$/, '')}${path}`;
  }

  private api(path: string): string {
    return `${this.config.apiBase.replace(/\/$/, '')}${path}`;
  }

  listParticipants(statuses: ParticipantStatus[], page: number): Observable<ParticipantPage> {
    let params = new HttpParams().set('page', String(page)).set('pageSize', String(PAGE_SIZE));
    for (const status of statuses) {
      params = params.append('statuses', status);
    }
    return this.http.get<ParticipantPage>(this.idp('/participants'), { params });
  }

  getParticipant(participantId: string): Observable<Participant> {
    return this.http.get<Participant>(this.idp(`/participants/${encodeURIComponent(participantId)}`));
  }

  updateCredential(credentialId: string, status: CredentialStatus): Observable<unknown> {
    return this.http.patch(this.idp(`/credentials/${encodeURIComponent(credentialId)}`), {
      status,
      reason: CREDENTIAL_ACTION_REASON,
    });
  }

  renewCredential(participantId: string): Observable<unknown> {
    return this.http.post(this.idp(`/participants/${encodeURIComponent(participantId)}/credentials`), {
      reason: CREDENTIAL_ACTION_REASON,
    });
  }

  offboard(participantId: string, reason: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(this.api(`/participants/${encodeURIComponent(participantId)}/offboardings`), { reason })
      .pipe(timeout(this.waitMs));
  }

  getOffboarding(participantId: string, offboardingId: string): Observable<Offboarding> {
    return this.http.get<Offboarding>(
      this.api(`/participants/${encodeURIComponent(participantId)}/offboardings/${encodeURIComponent(offboardingId)}`),
    );
  }

  listForcedRequests(participantId: string): Observable<{ items: ForcedOffboardingRequest[] }> {
    const params = new HttpParams().set('states', 'PENDING');
    return this.http.get<{ items: ForcedOffboardingRequest[] }>(
      this.api(`/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests`),
      { params },
    );
  }

  createForcedRequest(participantId: string, reason: string): Observable<ForcedOffboardingRequest> {
    return this.http.post<ForcedOffboardingRequest>(
      this.api(`/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests`),
      { reason },
    );
  }

  confirmForcedRequest(participantId: string, requestId: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(
        this.api(
          `/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests/${encodeURIComponent(
            requestId,
          )}/confirmation`,
        ),
        null,
      )
      .pipe(timeout(this.waitMs));
  }

  cancelForcedRequest(participantId: string, requestId: string): Observable<ForcedOffboardingRequest> {
    return this.http.post<ForcedOffboardingRequest>(
      this.api(
        `/participants/${encodeURIComponent(participantId)}/forcedOffboardingRequests/${encodeURIComponent(
          requestId,
        )}/cancellation`,
      ),
      null,
    );
  }
}
