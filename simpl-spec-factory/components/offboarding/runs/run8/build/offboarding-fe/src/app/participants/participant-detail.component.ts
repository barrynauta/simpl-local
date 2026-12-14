import { DatePipe } from '@angular/common';
import { Component, ElementRef, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ListStateService } from '../core/list-state.service';
import { DialogParticipant, ForcedOffboardingRequest, Participant } from '../core/models';
import { TextsService } from '../core/texts.service';
import { DialogClose, DialogStart, OffboardingDialogComponent } from '../offboarding/offboarding-dialog.component';
import { ActionButtonComponent } from '../shared/action-button.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { ActionView, canOffboard, canRepeat, credentialActions } from './participant-actions';

/** SC2 participant detail (SCREENS.md). */
@Component({
  selector: 'app-participant-detail',
  standalone: true,
  imports: [RouterLink, DatePipe, StatusBadgeComponent, ActionButtonComponent, OffboardingDialogComponent],
  templateUrl: './participant-detail.component.html',
})
export class ParticipantDetailComponent implements OnInit {
  readonly texts = inject(TextsService);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly listState = inject(ListStateService);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly participantId = signal('');
  readonly participant = signal<Participant | null>(null);
  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly pendingRequest = signal<ForcedOffboardingRequest | null>(null);
  readonly dialog = signal<{
    participant: DialogParticipant;
    start: DialogStart;
    request: ForcedOffboardingRequest | null;
  } | null>(null);
  readonly canManage = signal(false);
  backQuery: Params = {};

  ngOnInit(): void {
    this.canManage.set(this.auth.canManage());
    this.backQuery = this.listState.query();
    this.route.paramMap.subscribe((params) => {
      this.participantId.set(params.get('participantId') ?? '');
      this.load();
    });
  }

  load(afterLoad?: () => void): void {
    this.loading.set(true);
    this.loadError.set(false);
    this.api.getParticipant(this.participantId()).subscribe({
      next: (read) => {
        this.participant.set(read);
        this.loadForcedRequest(read, afterLoad);
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.loadError.set(true);
        this.participant.set(null);
        if (err instanceof HttpErrorResponse && err.status === 401) {
          this.auth.login();
        }
        if (afterLoad) {
          setTimeout(afterLoad);
        }
      },
    });
  }

  /** For IATTR_M and an ACTIVE participant, a PENDING forced request replaces Off-board (OFFB-27 AC3). */
  private loadForcedRequest(read: Participant, afterLoad?: () => void): void {
    const done = () => {
      this.loading.set(false);
      if (afterLoad) {
        setTimeout(afterLoad);
      }
    };
    if (!this.canManage() || read.status !== 'ACTIVE') {
      this.pendingRequest.set(null);
      done();
      return;
    }
    this.api.listForcedRequests(read.id).subscribe({
      next: (list) => {
        this.pendingRequest.set((list.items ?? []).find((item) => item.state === 'PENDING') ?? null);
        done();
      },
      error: () => {
        this.pendingRequest.set(null);
        done();
      },
    });
  }

  actions(participant: Participant, actions: ('revoke' | 'suspend' | 'reactivate' | 'renew')[]): ActionView[] {
    return this.canManage() ? credentialActions(participant, actions) : [];
  }

  showOffboard(participant: Participant): boolean {
    return canOffboard(participant, this.canManage()) && !this.pendingRequest();
  }

  showRepeat(participant: Participant): boolean {
    return canRepeat(participant, this.canManage());
  }

  showReview(participant: Participant): boolean {
    return this.canManage() && participant.status === 'ACTIVE' && !!this.pendingRequest();
  }

  runCredentialAction(participant: Participant, view: ActionView): void {
    const credentialId = participant.credential?.credentialId;
    const call =
      view.action === 'renew'
        ? this.api.renewCredential(participant.id)
        : credentialId && view.target
        ? this.api.updateCredential(credentialId, view.target)
        : null;
    call?.subscribe({ next: () => this.load(), error: () => this.load() });
  }

  /** After D1 or D2 closes, P is read again and focus goes to the status field heading (P6, P8). */
  onDialogClosed(how: DialogClose): void {
    this.dialog.set(null);
    if (how === 'notFound') {
      this.listState.pendingFocusParticipantId = '';
      void this.router.navigate(['/identity-provider/participants'], { queryParams: this.backQuery });
      return;
    }
    this.load(() => this.focusStatus());
  }

  focusStatus(): void {
    const root = this.host.nativeElement as HTMLElement;
    root.querySelector<HTMLElement>('#status-heading')?.focus();
  }

  openDialog(participant: Participant, start: DialogStart): void {
    this.dialog.set({
      participant: { id: participant.id, organization: participant.organization, status: participant.status },
      start,
      request: this.pendingRequest(),
    });
  }
}
