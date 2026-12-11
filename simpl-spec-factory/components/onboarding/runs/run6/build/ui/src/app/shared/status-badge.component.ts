import { Component, computed, input } from '@angular/core';
import { EUI_BADGE } from '@eui/components/eui-badge';
import { ADDITIONAL_DOCUMENTS_BADGE, StatusLike, statusLabel } from '../core/domain';

const VARIANT: Record<string, string> = {
  IN_PROGRESS: 'info',
  EVALUATING: 'warning',
  IN_REVIEW: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger',
};

/** The status label as the API returns it (D28), plus the D75 badge next to it. */
@Component({
  selector: 'app-status-badge',
  imports: [...EUI_BADGE],
  template: `
    <span class="app-status" [attr.data-status]="status()?.value">
      <span euiBadge [euiVariant]="variant()" [ariaLabel]="label()" class="app-status__label">{{ label() }}</span>
      @if (additionalDocuments()) {
        <span euiBadge euiVariant="primary" [ariaLabel]="badgeText" class="app-status__extra">{{ badgeText }}</span>
      }
    </span>
  `,
})
export class StatusBadgeComponent {
  readonly status = input<StatusLike | null | undefined>(null);
  readonly additionalDocuments = input(false);
  get badgeText() {
    return ADDITIONAL_DOCUMENTS_BADGE;
  }
  readonly label = computed(() => statusLabel(this.status()));
  readonly variant = computed(() => VARIANT[this.status()?.value ?? ''] ?? 'secondary');
}
