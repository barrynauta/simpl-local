import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';

/**
 * A button that, when disabled, stays focusable (aria-disabled) and shows its reason
 * visibly on hover and on keyboard focus (P2). Escape dismisses the reason without moving focus.
 * The visible label is part of the accessible name (WCAG 2.5.3): aria-label starts with it.
 */
@Component({
  selector: 'offb-action',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span
      class="act"
      (keydown.escape)="dismissed.set(true)"
      (mouseenter)="dismissed.set(false)"
      (focusin)="dismissed.set(false)"
    >
      <button
        type="button"
        class="btn"
        [class.btn-danger]="danger()"
        [id]="testId()"
        [attr.data-testid]="testId()"
        [attr.aria-label]="ariaLabel() || null"
        [attr.aria-disabled]="disabled() ? 'true' : null"
        [attr.aria-describedby]="disabled() && reason() ? testId() + '-reason' : null"
        (click)="onClick($event)"
      >
        {{ label() }}
      </button>
      @if (disabled() && reason()) {
      <span role="tooltip" class="tip" [id]="testId() + '-reason'" [class.dismissed]="dismissed()">{{ reason() }}</span>
      }
    </span>
  `,
})
export class ActionButtonComponent {
  readonly testId = input.required<string>();
  readonly label = input.required<string>();
  readonly ariaLabel = input<string>('');
  readonly disabled = input(false);
  readonly reason = input<string>('');
  readonly danger = input(false);
  readonly pressed = output<void>();
  protected readonly dismissed = signal(false);

  protected onClick(ev: Event): void {
    if (this.disabled()) {
      ev.preventDefault();
      this.dismissed.set(false);
      return;
    }
    this.pressed.emit();
  }
}
