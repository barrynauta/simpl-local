import { Component, inject, input } from '@angular/core';
import { ParticipantStatus } from '../core/models';
import { TextsService } from '../core/texts.service';

/** Life-cycle status as a badge whose text carries the meaning (P7). Offboarding is never shown as final. */
@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `
    <span class="badge" [class]="'badge badge-' + status().toLowerCase()">{{
      texts.t('participants.status.' + status())
    }}</span>
    @if (status() === 'OFFBOARDING' && showNote()) {
    <span class="badge-note">{{ texts.t('participants.status.OFFBOARDING.note') }}</span>
    }
  `,
})
export class StatusBadgeComponent {
  readonly texts = inject(TextsService);
  readonly status = input.required<ParticipantStatus>();
  readonly showNote = input(true);
}
