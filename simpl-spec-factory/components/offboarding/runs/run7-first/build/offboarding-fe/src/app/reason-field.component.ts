import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

export const REASON_MIN = 20;
export const REASON_MAX = 2000;

/** The reason rule of the API (OffboardingCreate): 20 to 2000 characters and not only spaces (m28). */
export function isReasonValid(value: string): boolean {
  return value.length >= REASON_MIN && value.length <= REASON_MAX && /\S/.test(value);
}

/** The required reason field with its help and its error, linked to the field with aria-describedby (OFFB-18 AC9). */
@Component({
  selector: 'offb-reason-field',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="field">
      <label [for]="id()">{{ label() }}</label>
      <p class="help" [id]="id() + '-help'">{{ help() }}</p>
      <textarea
        [id]="id()"
        rows="4"
        [attr.maxlength]="max"
        required
        aria-required="true"
        [attr.aria-invalid]="showError() ? 'true' : null"
        [attr.aria-describedby]="showError() ? id() + '-help ' + id() + '-error' : id() + '-help'"
        [value]="value()"
        (input)="onInput($event)"
        (blur)="touched.set(true)"
      ></textarea>
      @if (showError()) {
      <p class="field-error" [id]="id() + '-error'">{{ error() }}</p>
      }
    </div>
  `,
})
export class ReasonFieldComponent {
  readonly id = input('reason');
  readonly label = input.required<string>();
  readonly help = input.required<string>();
  readonly error = input.required<string>();
  readonly value = input('');
  readonly valueChange = output<string>();
  readonly max = REASON_MAX;
  readonly touched = signal(false);
  readonly showError = computed(() => this.touched() && !isReasonValid(this.value()));

  onInput(event: Event): void {
    this.valueChange.emit((event.target as HTMLTextAreaElement).value);
  }
}
