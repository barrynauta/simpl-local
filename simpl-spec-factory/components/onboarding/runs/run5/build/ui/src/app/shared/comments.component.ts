import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiTextareaComponent } from '@eui/components/eui-textarea';
import type { Comment } from '../../generated/onboarding-v1';
import { DATE_TIME_FORMAT } from './format';

/** Comments: plain textarea (D25), list newest first with author username and time (D77). */
@Component({
  selector: 'app-comments',
  imports: [FormsModule, DatePipe, EuiButtonComponent, EuiTextareaComponent],
  templateUrl: './comments.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CommentsComponent {
  readonly comments = input<readonly Comment[]>([]);
  readonly enabled = input(false);
  readonly busy = input(false);
  readonly disabledReason = input('');
  readonly send = output<string>();

  protected readonly draft = signal('');
  protected readonly dateFormat = DATE_TIME_FORMAT;
  protected readonly sorted = computed(() =>
    [...this.comments()].sort((a, b) => Date.parse(b.creationTimestamp ?? '') - Date.parse(a.creationTimestamp ?? '')),
  );
  protected readonly canSend = computed(() => this.enabled() && !this.busy() && this.draft().trim() !== '');

  /** Clears the text after the parent saved the comment. */
  clear(): void {
    this.draft.set('');
  }

  protected submit(): void {
    if (this.canSend()) {
      this.send.emit(this.draft());
    }
  }
}
