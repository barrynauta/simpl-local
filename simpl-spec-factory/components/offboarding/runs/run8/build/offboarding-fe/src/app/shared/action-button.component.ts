import { Component, computed, input, output, signal } from '@angular/core';

let nextId = 0;

/**
 * A row or page action. When it cannot be used it stays focusable with aria-disabled and shows its
 * reason in a tooltip on hover and on keyboard focus (P2, D129, WCAG 1.4.13). The tooltip exists only while it is
 * open, so the same reason is never in the page several times (one tooltip per disabled action).
 */
@Component({
  selector: 'app-action-button',
  standalone: true,
  template: `
    <span class="action" (mouseenter)="hover.set(true)" (mouseleave)="hover.set(false); dismissed.set(false)">
      <button
        type="button"
        [id]="buttonId()"
        [class]="'btn ' + (variant() === 'danger' ? 'btn-danger' : 'btn-secondary')"
        [attr.aria-label]="ariaLabel() || null"
        [attr.aria-disabled]="disabledReason() ? 'true' : null"
        [attr.aria-describedby]="open() ? tipId : null"
        [attr.data-action]="actionKey()"
        (focus)="focused.set(true)"
        (blur)="focused.set(false); dismissed.set(false)"
        (keydown.escape)="onEscape($event)"
        (click)="onClick()"
      >
        {{ label() }}
      </button>
      @if (open()) {
        <span role="tooltip" class="tooltip tooltip-open" [id]="tipId">{{ disabledReason() }}</span>
      }
    </span>
  `,
})
export class ActionButtonComponent {
  readonly label = input.required<string>();
  readonly ariaLabel = input<string>('');
  readonly disabledReason = input<string>('');
  readonly variant = input<'secondary' | 'danger'>('secondary');
  readonly actionKey = input<string>('');
  readonly buttonId = input<string>('');
  readonly action = output<void>();

  readonly tipId = `action-reason-${++nextId}`;
  readonly hover = signal(false);
  readonly focused = signal(false);
  readonly dismissed = signal(false);
  readonly tapped = signal(false);
  readonly open = computed(
    () => !!this.disabledReason() && !this.dismissed() && (this.hover() || this.focused() || this.tapped()),
  );

  onClick(): void {
    if (this.disabledReason()) {
      this.tapped.set(!this.tapped());
      this.dismissed.set(false);
      return;
    }
    this.action.emit();
  }

  onEscape(event: Event): void {
    if (this.open()) {
      event.stopPropagation();
      this.dismissed.set(true);
      this.tapped.set(false);
    }
  }
}
