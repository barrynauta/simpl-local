import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { ChangeDetectionStrategy, Component, type OnInit, inject, signal } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { firstValueFrom } from 'rxjs';
import type { EidasAttributeWithValue } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { ErrorMessageComponent } from './error-message.component';

export interface EidasDialogData {
  readonly requestId: string;
  readonly documentId: string;
  readonly title: string;
}

/** Lists the eIDAS attributes of a document, as text (D25). */
@Component({
  selector: 'app-eidas-attributes-dialog',
  imports: [EuiButtonComponent, ErrorMessageComponent],
  templateUrl: './eidas-attributes-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EidasAttributesDialogComponent implements OnInit {
  protected readonly data = inject<EidasDialogData>(DIALOG_DATA);
  protected readonly loading = signal(true);
  protected readonly attributes = signal<EidasAttributeWithValue[]>([]);
  protected readonly error = signal<ParsedProblem | null>(null);
  private readonly ref = inject(DialogRef);
  private readonly api = inject(ApiService);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    try {
      const list = await firstValueFrom(this.api.requests().getEidasDocumentAttributes(this.data.requestId, this.data.documentId));
      this.attributes.set(list ?? []);
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected attributeName(attribute: EidasAttributeWithValue): string {
    return attribute.humanReadableName ?? attribute.friendlyName ?? attribute.uri ?? '';
  }

  protected close(): void {
    this.ref.close();
  }
}
