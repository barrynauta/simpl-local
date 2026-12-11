import { HttpClient, HttpInterceptorFn, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, from, switchMap, timeout } from 'rxjs';
import { AuthService } from './auth.service';
import { getConfig } from './config';
import { ForcedRequest, Offboarding, Participant, ParticipantPage, Status } from './models';

/** The UI waits at most 75 seconds for the off-boarding call (U4). */
export const OFFBOARD_TIMEOUT_MS = 75000;
export const PAGE_SIZE = 10;

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  return from(auth.token()).pipe(
    switchMap((token) => next(token ? req.clone({ setHeaders: { Authorization: 'Bearer ' + token } }) : req))
  );
};

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  private get be(): string {
    return getConfig().apiBase;
  }

  private get idp(): string {
    return getConfig().idpBase;
  }

  listParticipants(statuses: Status[], page: number): Observable<ParticipantPage> {
    let params = new HttpParams().set('page', String(page)).set('pageSize', String(PAGE_SIZE));
    for (const s of statuses) {
      params = params.append('statuses', s);
    }
    return this.http.get<ParticipantPage>(this.idp + '/participants', { params });
  }

  getParticipant(id: string): Observable<Participant> {
    return this.http.get<Participant>(this.idp + '/participants/' + encodeURIComponent(id));
  }

  updateCredential(
    credentialId: string,
    status: 'REVOKED' | 'SUSPENDED' | 'VALID',
    reason: string
  ): Observable<unknown> {
    return this.http.patch(this.idp + '/credentials/' + encodeURIComponent(credentialId), { status, reason });
  }

  createCredential(participantId: string): Observable<unknown> {
    return this.http.post(this.idp + '/participants/' + encodeURIComponent(participantId) + '/credentials', {});
  }

  offboard(participantId: string, reason: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(this.be + '/participants/' + encodeURIComponent(participantId) + '/offboardings', { reason })
      .pipe(timeout(OFFBOARD_TIMEOUT_MS));
  }

  getOffboarding(participantId: string, offboardingId: string): Observable<Offboarding> {
    return this.http.get<Offboarding>(
      this.be +
        '/participants/' +
        encodeURIComponent(participantId) +
        '/offboardings/' +
        encodeURIComponent(offboardingId)
    );
  }

  createForcedRequest(participantId: string, reason: string): Observable<ForcedRequest> {
    return this.http.post<ForcedRequest>(this.forcedBase(participantId), { reason });
  }

  listPendingForced(participantId: string): Observable<{ items: ForcedRequest[] }> {
    return this.http.get<{ items: ForcedRequest[] }>(this.forcedBase(participantId), {
      params: new HttpParams().set('states', 'PENDING'),
    });
  }

  confirmForced(participantId: string, requestId: string): Observable<Offboarding> {
    return this.http
      .post<Offboarding>(this.forcedBase(participantId) + '/' + encodeURIComponent(requestId) + '/confirmation', {})
      .pipe(timeout(OFFBOARD_TIMEOUT_MS));
  }

  cancelForced(participantId: string, requestId: string): Observable<ForcedRequest> {
    return this.http.post<ForcedRequest>(
      this.forcedBase(participantId) + '/' + encodeURIComponent(requestId) + '/cancellation',
      {}
    );
  }

  private forcedBase(participantId: string): string {
    return this.be + '/participants/' + encodeURIComponent(participantId) + '/forcedOffboardingRequests';
  }
}
