import { Component, computed, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { EUI_BADGE } from '@eui/components/eui-badge';
import { OnboardingRequestResponse } from '../api/generated/onboarding-v1';
import {
  ADDITIONAL_DOCS_BADGE,
  TIME_UNIT_LABELS,
  expirationDate,
  participantTypeLabel,
  showAdditionalDocsBadge,
  statusLabel,
} from '../core/domain';

/**
 * Read-only summary of a request (SIMPL-263/264/266, 277, 4637, 4699, 18329, 24268, 31016,
 * 31476; D34, D35, D75). Application instructions and the rejection cause are plain text.
 */
@Component({
  selector: 'app-request-summary',
  imports: [DatePipe, ...EUI_BADGE],
  template: `
    @if (request(); as r) {
      <dl class="props" data-testid="request-summary">
        <dt>Status</dt>
        <dd>
          <div class="status-row">
            <span euiBadge [euiInfo]="true" data-testid="detail-status">{{ status() }}</span>
            @if (mode() === 'applicant' && badge()) {
              <span class="app-badge app-badge--warning" role="status" data-testid="additional-docs-badge">{{ badgeText }}</span>
            }
          </div>
        </dd>
        <dt>Organisation name</dt>
        <dd data-testid="detail-organization">{{ r.organization }}</dd>
        <dt>Organisation contact email</dt>
        <dd data-testid="detail-contact-email">{{ r.contactEmail }}</dd>
        @if (mode() === 'notary') {
          <dt>Requester email</dt>
          <dd data-testid="detail-applicant-email">{{ r.applicant?.email }}</dd>
          <dt>Applicant</dt>
          <dd data-testid="detail-applicant">
            {{ r.applicant?.firstName }} {{ r.applicant?.lastName }}
            @if (r.applicant?.username) {
              ({{ r.applicant?.username }})
            }
          </dd>
        }
        <dt>Participant type</dt>
        <dd data-testid="detail-participant-type">{{ participantType() }}</dd>
        <dt>Request date</dt>
        <dd data-testid="detail-request-date">{{ r.creationTimestamp | date: 'dd/MM/yyyy HH:mm' }}</dd>
        <dt>Last update date</dt>
        <dd data-testid="detail-last-update">{{ (r.lastStatusUpdateTimestamp || r.updateTimestamp) | date: 'dd/MM/yyyy HH:mm' }}</dd>
        <dt>Expiration timeframe</dt>
        <dd>{{ r.expirationTimeframe }} {{ unitLabel() }}</dd>
        @if (r.status?.value === 'IN_PROGRESS' && expiry()) {
          <dt>Expiration date</dt>
          <dd data-testid="detail-expiration">
            {{ expiry() | date: 'dd/MM/yyyy HH:mm' }}
            @if (mode() === 'applicant') {
              <span class="note">: submit the request to the governance authority before this date to start the review.</span>
            }
          </dd>
        }
        @if (r.status?.value === 'REJECTED') {
          <dt>Rejection cause</dt>
          <dd>
            <span class="plain-text" data-testid="detail-rejection-cause">{{ r.rejectionCause }}</span>
            <span class="note"> (rejected on {{ (r.lastStatusUpdateTimestamp || r.updateTimestamp) | date: 'dd/MM/yyyy HH:mm' }})</span>
          </dd>
        }
        @if (r.status?.value === 'APPROVED') {
          <dt>Approved on</dt>
          <dd>{{ (r.lastStatusUpdateTimestamp || r.updateTimestamp) | date: 'dd/MM/yyyy HH:mm' }}</dd>
        }
      </dl>
      @if (r.onboardingTemplate?.applicationInstructions) {
        <h2>Application instructions</h2>
        <div class="plain-text" data-testid="application-instructions">{{ r.onboardingTemplate?.applicationInstructions }}</div>
      }
    }
  `,
})
export class RequestSummaryComponent {
  readonly request = input<OnboardingRequestResponse | null>(null);
  readonly mode = input<'applicant' | 'notary'>('applicant');
  readonly templateDocIds = input<ReadonlySet<string> | undefined>(undefined);

  protected get badgeText(): string {
    return ADDITIONAL_DOCS_BADGE;
  }
  protected readonly status = computed(() => statusLabel(this.request()?.status));
  protected readonly participantType = computed(() => participantTypeLabel(this.request()?.participantType));
  protected readonly unitLabel = computed(() => TIME_UNIT_LABELS[this.request()?.expirationTimeframeTimeUnit ?? ''] ?? '');
  protected readonly badge = computed(() => showAdditionalDocsBadge(this.request()?.documents, this.templateDocIds()));
  protected readonly expiry = computed(() => {
    const r = this.request();
    return expirationDate(r?.lastStatusUpdateTimestamp ?? r?.creationTimestamp, r?.expirationTimeframe, r?.expirationTimeframeTimeUnit);
  });
}
