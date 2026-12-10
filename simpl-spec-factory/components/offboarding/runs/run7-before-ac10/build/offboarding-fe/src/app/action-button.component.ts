import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

let nextId = 0;

/**
 * A button that stays focusable when it cannot be used (P2): aria-disabled, the reason as a visible tooltip
 * linked by aria-describedby, open on hover and on keyboard focus, closed with Escape without moving focus (WCAG 1.4.13).
 */
@Component({
  selector: 'offb-action-button',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'action',
    '(mouseenter)': "enter('hover')",
    '(mouseleave)': "leave('hover')",
    '(keydown.escape)': 'dismiss()',
  },
  template: `
    <button
      type="button"
      class="btn"
      [class.btn-primary]="kind() === 'primary'"
      [class.btn-danger]="kind() === 'danger'"
      [class.btn-disabled]="!!reason()"
      [attr.aria-disabled]="reason() ? 'true' : null"
      [attr.aria-describedby]="reason() ? tipId : null"
      [attr.aria-label]="ariaLabel() || null"
      (click)="onClick($event)"
      (focus)="enter('focus')"
      (blur)="leave('focus')"
    >
      {{ label() }}
    </button>
    @if (reason()) {
    <span class="tip" role="tooltip" [id]="tipId" [hidden]="!visible()">{{ reason() }}</span>
    }
  `,
})
export class ActionButtonComponent {
  readonly label = input.required<string>();
  /** accessible name that contains the visible label (WCAG 2.5.3); empty means the label itself */
  readonly ariaLabel = input<string | null>(null);
  /** the reason it cannot be used; empty means it can */
  readonly reason = input<string | null | undefined>(null);
  readonly kind = input<'default' | 'primary' | 'danger'>('default');
  readonly pressed = output<void>();

  readonly tipId = `offb-tip-${nextId++}`;
  private readonly hovered = signal(false);
  private readonly focused = signal(false);
  private readonly tapped = signal(false);
  private readonly dismissed = signal(false);
  readonly visible = computed(() => !this.dismissed() && (this.hovered() || this.focused() || this.tapped()));

  enter(kind: 'hover' | 'focus'): void {
    this.dismissed.set(false);
    (kind === 'hover' ? this.hovered : this.focused).set(true);
  }

  leave(kind: 'hover' | 'focus'): void {
    (kind === 'hover' ? this.hovered : this.focused).set(false);
    this.tapped.set(false);
  }

  dismiss(): void {
    this.dismissed.set(true);
  }

  onClick(event: Event): void {
    if (this.reason()) {
      event.preventDefault();
      this.dismissed.set(false);
      this.tapped.set(true);
      return;
    }
    this.pressed.emit();
  }
}
