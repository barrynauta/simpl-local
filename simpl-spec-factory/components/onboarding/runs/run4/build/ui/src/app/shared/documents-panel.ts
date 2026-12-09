import { Component, computed, inject, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_BADGE } from '@eui/components/eui-badge';
import {
  Document,
  EidasAttributeWithValue,
  OnboardingRequestResponse,
  OnboardingRequestsManagementService,
} from '../api/generated/onboarding-v1';
import { MessagesService } from '../core/messages.service';
import { FileDownloadService } from '../core/file-download.service';
import { base64ToBytes, bytesToBase64, docHasContent, isRequestedByNotary } from '../core/domain';
import { ModalComponent } from './modal';

export const UPLOAD_ERROR_TEXT = 'Error uploading file, try again';
export const EIDAS_ONLY_TEXT = 'Only users authenticated via eIDAS can upload this document.';
export const EIDAS_DISABLED_TEXT = 'The eIDAS login is not enabled in this deployment.';
export const APPLICANT_WAIT_TEXT = 'You will be able to upload this document only after the review has completed.';
export const NOTARY_REVISION_TEXT =
  'Make sure to click the "Request Revision" button to allow the applicant to upload this document.';
export const NOTARY_NOT_UPLOADED_TEXT = 'The applicant has not uploaded this document yet.';

/** Documents of a request (SIMPL-4650, 4652, 4653, 13256, 13257, 20243, 21599; D10, D11). */
@Component({
  selector: 'app-documents-panel',
  imports: [DatePipe, ...EUI_BUTTON, ...EUI_BADGE, ModalComponent],
  template: `
    <h2>Documents</h2>
    @if (docs().length === 0) {
      <p class="empty">No documents are attached to this request.</p>
    }
    @for (d of docs(); track d.id) {
      <div class="doc-item" data-testid="document-item" [attr.data-document-id]="d.id">
        <div class="status-row">
          <strong data-testid="document-name">{{ docName(d) }}</strong>
          @if (d.mandatory) {
            <span euiBadge euiDanger euiSizeS>Mandatory</span>
          }
          @if (d.type === 'EIDAS') {
            <span euiBadge euiInfo euiSizeS>eIDAS</span>
          }
          @if (hasContent(d)) {
            <span euiBadge euiSuccess euiSizeS data-testid="document-uploaded">Uploaded</span>
          }
        </div>
        @if (docDescription(d); as desc) {
          <div class="plain-text" data-testid="document-description">{{ desc }}</div>
        }
        <div class="note">
          Expected MIME type: {{ mime(d) || 'any' }}
          @if (hasContent(d) && d.filename) {
            , file: <span data-testid="document-filename">{{ d.filename }}</span>, uploaded {{ d.updateTimestamp | date: 'dd/MM/yyyy HH:mm' }}
          }
        </div>

        @if (d.ruleExecutions?.length) {
          <ul class="note" data-testid="rule-executions">
            @for (e of d.ruleExecutions; track $index) {
              <li>
                {{ e.name }}: <span data-testid="rule-execution-status">{{ e.status }}</span>
                @for (rm of e.remarks ?? []; track $index) {
                  <span class="plain-text"> ({{ rm.message }})</span>
                }
              </li>
            }
          </ul>
        }

        @for (msg of notes(d); track msg) {
          <p class="note" data-testid="document-note">{{ msg }}</p>
        }

        <div class="toolbar">
          @if (hasContent(d) && d.type !== 'EIDAS') {
            <button euiButton euiSecondary euiSizeS type="button" (click)="download(d)" data-testid="document-download">Download</button>
          }
          @if (mode() === 'applicant' && canUpload(d)) {
            <label class="upload-label">
              <span class="note">Upload file</span>
              <input
                type="file"
                [attr.accept]="mime(d) || null"
                [disabled]="busy()"
                (change)="upload(d, $event)"
                data-testid="document-upload"
              />
            </label>
          }
          @if (mode() === 'applicant' && canUpload(d) && hasContent(d)) {
            <button euiButton euiDanger euiSizeS type="button" [disabled]="busy()" (click)="removeContent(d)" data-testid="document-delete">
              Delete file
            </button>
          }
          @if (mode() === 'applicant' && d.type === 'EIDAS' && canFetchEidas()) {
            <button euiButton euiPrimary euiSizeS type="button" [disabled]="busy()" (click)="fetchEidas(d)" data-testid="eidas-retrieve">
              Retrieve My eIDAS Data
            </button>
          }
          @if (d.type === 'EIDAS' && hasContent(d)) {
            <button euiButton euiSecondary euiSizeS type="button" [disabled]="busy()" (click)="viewEidas(d)" data-testid="eidas-view">
              {{ mode() === 'applicant' ? 'View My eIDAS Data' : 'View eIDAS Data' }}
            </button>
          }
        </div>
      </div>
    }

    <app-modal [open]="eidasOpen()" title="eIDAS attributes" testId="eidas-modal" (dismissed)="eidasOpen.set(false)">
      @if (eidasAttrs().length === 0) {
        <p class="empty">No eIDAS attributes are available.</p>
      } @else {
        <dl class="props">
          @for (a of eidasAttrs(); track $index) {
            <dt>{{ a.humanReadableName || a.friendlyName || a.uri }}</dt>
            <dd class="plain-text" data-testid="eidas-attribute-value">{{ a.value }}</dd>
          }
        </dl>
      }
      <div class="toolbar toolbar--end">
        <button euiButton euiPrimary type="button" (click)="eidasOpen.set(false)">Close</button>
      </div>
    </app-modal>
  `,
  styles: [
    `
      .upload-label {
        display: inline-flex;
        flex-direction: column;
        gap: 0.2rem;
      }
    `,
  ],
})
export class DocumentsPanelComponent {
  private readonly api = inject(OnboardingRequestsManagementService);
  private readonly messages = inject(MessagesService);
  private readonly files = inject(FileDownloadService);

  readonly request = input<OnboardingRequestResponse | null>(null);
  readonly mode = input<'applicant' | 'notary'>('applicant');
  readonly eidasEnabled = input(false);
  readonly eidasLogin = input(false);
  readonly templateDocIds = input<ReadonlySet<string> | undefined>(undefined);
  readonly changed = output<OnboardingRequestResponse | null>();

  protected readonly busy = signal(false);
  protected readonly eidasOpen = signal(false);
  protected readonly eidasAttrs = signal<EidasAttributeWithValue[]>([]);
  protected readonly docs = computed(() => this.request()?.documents ?? []);
  private readonly statusValue = computed(() => this.request()?.status?.value ?? '');

  hasContent(d: Document): boolean {
    return docHasContent(d);
  }

  docName(d: Document): string {
    return d.documentTemplate?.name || d.description || d.documentTemplate?.description || 'Additional document';
  }

  docDescription(d: Document): string {
    const name = this.docName(d);
    const desc = d.description || d.documentTemplate?.description || '';
    return desc && desc !== name ? desc : '';
  }

  mime(d: Document): string {
    return d.mimeType?.value || d.documentTemplate?.mimeType?.value || '';
  }

  canUpload(d: Document): boolean {
    return this.statusValue() === 'IN_PROGRESS' && d.type !== 'EIDAS';
  }

  canFetchEidas(): boolean {
    return this.eidasEnabled() && this.eidasLogin() && this.statusValue() === 'IN_PROGRESS';
  }

  notes(d: Document): string[] {
    const out: string[] = [];
    const status = this.statusValue();
    const requested = isRequestedByNotary(d, this.templateDocIds());
    if (this.mode() === 'applicant') {
      if (d.type === 'EIDAS' && !this.eidasEnabled()) out.push(EIDAS_DISABLED_TEXT);
      else if (d.type === 'EIDAS' && !this.eidasLogin()) out.push(EIDAS_ONLY_TEXT);
      if (requested && !this.hasContent(d) && status === 'IN_REVIEW') out.push(APPLICANT_WAIT_TEXT);
    } else if (requested && !this.hasContent(d)) {
      out.push(status === 'IN_REVIEW' ? NOTARY_REVISION_TEXT : NOTARY_NOT_UPLOADED_TEXT);
    }
    return out;
  }

  async download(d: Document): Promise<void> {
    const r = this.request();
    if (!r?.id || !d.id) return;
    try {
      const full = await firstValueFrom(this.api.getDocument(r.id, d.id));
      const bytes = base64ToBytes(full?.content ?? '');
      this.files.save(bytes as BlobPart, full?.filename || d.filename || 'document', this.mime(full ?? d));
    } catch (e) {
      this.messages.problem(e, 'The document could not be downloaded.');
    }
  }

  async upload(d: Document, e: Event): Promise<void> {
    const inputEl = e.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    const r = this.request();
    if (!file || !r?.id || !d.id) return;
    // The file picker offers only the expected MIME type (accept attribute, SIMPL-4650/AC3);
    // the backend checks the content against the type.
    this.busy.set(true);
    try {
      const content = bytesToBase64(new Uint8Array(await file.arrayBuffer()));
      const updated = await firstValueFrom(this.api.uploadDocument(r.id, { id: d.id, filename: file.name, content }));
      this.messages.success(`The document ${file.name} has been uploaded.`);
      this.changed.emit(updated ?? null);
    } catch (err) {
      this.messages.problem(err, `${UPLOAD_ERROR_TEXT}.`);
    } finally {
      inputEl.value = '';
      this.busy.set(false);
    }
  }

  async removeContent(d: Document): Promise<void> {
    const r = this.request();
    if (!r?.id || !d.id) return;
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.deleteDocument(r.id, d.id));
      this.messages.success('The file has been deleted.');
      this.changed.emit(null);
    } catch (err) {
      this.messages.problem(err);
    } finally {
      this.busy.set(false);
    }
  }

  async fetchEidas(d: Document): Promise<void> {
    const r = this.request();
    if (!r?.id || !d.id) return;
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.fetchEidasAttributes(r.id, d.id));
      this.messages.success('Your eIDAS data has been retrieved.');
      this.changed.emit(null);
    } catch (err) {
      this.messages.problem(err);
    } finally {
      this.busy.set(false);
    }
  }

  async viewEidas(d: Document): Promise<void> {
    const r = this.request();
    if (!r?.id || !d.id) return;
    this.busy.set(true);
    try {
      const attrs = await firstValueFrom(this.api.getEidasDocumentAttributes(r.id, d.id));
      this.eidasAttrs.set(attrs ?? []);
      this.eidasOpen.set(true);
    } catch (err) {
      this.messages.problem(err);
    } finally {
      this.busy.set(false);
    }
  }
}
