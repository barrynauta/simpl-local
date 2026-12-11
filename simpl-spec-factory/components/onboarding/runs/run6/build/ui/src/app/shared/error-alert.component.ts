import { Component, input } from '@angular/core';
import { UiError } from '../core/problem';

/** Shows an API or UI error: the problem detail, else its title, else the default text of its type. */
@Component({
  selector: 'app-error-alert',
  template: `
    @if (error(); as e) {
      <div class="app-alert app-alert--error" role="alert" [attr.data-problem-type]="e.typeKey">
        @if (prefix()) {
          <p class="app-alert__prefix">{{ prefix() }}</p>
        }
        <p class="app-alert__message">{{ e.message }}</p>
        @if (e.traceId) {
          <p class="app-alert__trace">Reference: {{ e.traceId }}</p>
        }
      </div>
    }
  `,
})
export class ErrorAlertComponent {
  readonly error = input<UiError | null>(null);
  readonly prefix = input<string>('');
}

/** A success or information message, announced politely. */
@Component({
  selector: 'app-message',
  template: `
    @if (text()) {
      <div class="app-alert" [class.app-alert--success]="kind() === 'success'" [class.app-alert--info]="kind() === 'info'"
        [class.app-alert--warning]="kind() === 'warning'" role="status">
        <p class="app-alert__message">{{ text() }}</p>
      </div>
    }
  `,
})
export class MessageComponent {
  readonly text = input<string | null>('');
  readonly kind = input<'success' | 'info' | 'warning'>('success');
}
