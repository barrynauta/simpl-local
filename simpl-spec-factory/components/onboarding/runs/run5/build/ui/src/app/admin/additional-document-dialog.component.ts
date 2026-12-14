import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import type { MimeType } from '../../generated/onboarding-v1';

export const REQUEST_REVIEW_NOTE = 'Make sure to click the "Request review" button to allow the applicant to upload this document.';

export interface AdditionalDocumentData {
  readonly mimeTypes: readonly MimeType[];
}

export interface AdditionalDocumentResult {
  readonly description: string;
  readonly mimeTypeId: string;
}

/** SIMPL-4649, SIMPL-13256 AC1: request an additional document (description and mime type, both required). */
@Component({
  selector: 'app-additional-document-dialog',
  imports: [FormsModule, EuiButtonComponent, EuiInputTextComponent, EuiSelectComponent],
  templateUrl: './additional-document-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdditionalDocumentDialogComponent {
  protected readonly data = inject<AdditionalDocumentData>(DIALOG_DATA);
  protected readonly note = REQUEST_REVIEW_NOTE;
  protected readonly description = signal('');
  protected readonly mimeTypeId = signal('');
  protected readonly valid = computed(() => this.description().trim() !== '' && this.mimeTypeId() !== '');
  private readonly ref = inject<DialogRef<AdditionalDocumentResult>>(DialogRef);

  protected confirm(): void {
    if (this.valid()) {
      this.ref.close({ description: this.description().trim(), mimeTypeId: this.mimeTypeId() });
    }
  }

  protected cancel(): void {
    this.ref.close();
  }
}
