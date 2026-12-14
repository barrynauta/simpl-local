import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** A success or information message, announced politely to screen readers. */
@Component({
  selector: 'app-feedback',
  templateUrl: './feedback.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FeedbackComponent {
  readonly message = input<string | null>(null);
  readonly kind = input<'success' | 'info' | 'warning'>('success');
}
