import { Component, computed, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { newestFirst } from '../core/domain';

export interface CommentLike {
  id?: string;
  author?: string;
  content?: string;
  creationTimestamp?: string;
}

/**
 * Comments (SIMPL-4655, SIMPL-4690, D25, D77): plain text in a textarea (no rich text editor),
 * shown with interpolation (never as HTML), newest first, with author (username) and timestamp.
 */
@Component({
  selector: 'app-comments-panel',
  imports: [DatePipe, FormsModule, ...EUI_BUTTON, ...EUI_TEXTAREA],
  template: `
    <h2>Comments</h2>
    <form (ngSubmit)="submit()" data-testid="comment-form">
      <div class="field">
        <label for="new-comment">New comment</label>
        <textarea
          euiTextArea
          id="new-comment"
          name="comment"
          rows="3"
          class="full"
          maxlength="5000"
          [(ngModel)]="text"
          [disabled]="!canAdd() || busy()"
          data-testid="comment-input"
        ></textarea>
        @if (!canAdd()) {
          <span class="hint" data-testid="comment-disabled-hint">{{ disabledHint() }}</span>
        }
      </div>
      <button euiButton euiPrimary type="submit" [disabled]="!canAdd() || busy() || !text.trim()" data-testid="comment-submit">
        Add comment
      </button>
    </form>
    @if (sorted().length === 0) {
      <p class="empty">No comments yet.</p>
    }
    <div data-testid="comment-list">
      @for (c of sorted(); track c.id ?? $index) {
        <div class="comment-item" data-testid="comment-item">
          <div class="comment-item__meta">
            <span data-testid="comment-author">{{ c.author }}</span>, {{ c.creationTimestamp | date: 'dd/MM/yyyy HH:mm:ss' }}
          </div>
          <div class="plain-text" data-testid="comment-content">{{ c.content }}</div>
        </div>
      }
    </div>
  `,
})
export class CommentsPanelComponent {
  readonly comments = input<CommentLike[] | undefined>([]);
  readonly canAdd = input(false);
  readonly disabledHint = input('Comments can be added only while the request allows it.');
  readonly busy = signal(false);
  readonly add = output<{ text: string; done: (ok: boolean) => void }>();

  protected text = '';
  protected readonly sorted = computed(() => newestFirst(this.comments()));

  submit(): void {
    const t = this.text;
    if (!t.trim() || !this.canAdd()) return;
    this.busy.set(true);
    this.add.emit({
      text: t,
      done: (ok) => {
        this.busy.set(false);
        if (ok) this.text = '';
      },
    });
  }
}
