import { DialogRef } from '@angular/cdk/dialog';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiTextareaComponent } from '@eui/components/eui-textarea';

export const REJECTION_CAUSE_MAX = 255;

/** SIMPL-4697: reject with a required rejection cause (1 to 255 characters, D7). */
@Component({
  selector: 'app-reject-dialog',
  imports: [FormsModule, EuiButtonComponent, EuiTextareaComponent],
  templateUrl: './reject-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RejectDialogComponent {
  protected readonly max = REJECTION_CAUSE_MAX;
  protected readonly cause = signal('');
  protected readonly touched = signal(false);
  protected readonly valid = computed(() => this.cause().trim() !== '' && this.cause().length <= REJECTION_CAUSE_MAX);
  private readonly ref = inject<DialogRef<string>>(DialogRef);

  protected confirm(): void {
    this.touched.set(true);
    if (this.valid()) {
      this.ref.close(this.cause());
    }
  }

  protected cancel(): void {
    this.ref.close();
  }
}
