import { Component, OnChanges, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import {
  CredentialRequestLike,
  CredentialService,
  csrUploadDisabled,
  downloadVisible,
} from '../core/credential.service';
import { MessagesService } from '../core/messages.service';

export const CSR_UPLOADED_TEXT = 'The Certificate Signing Request has been successfully processed.';
export const CSR_ERROR_PREFIX = 'The Certificate Signing Request could not be processed.';
export const CSR_INSTALLED_TEXT = 'The credential is already installed: a new Certificate Signing Request cannot be uploaded.';
export const DOWNLOAD_OK_TEXT = 'The credential has been downloaded.';
export const DOWNLOAD_ERROR_PREFIX = 'The credential could not be downloaded.';

/** CSR upload and credential download on an APPROVED request (D78; SIMPL-17944, 22408, 15726). */
@Component({
  selector: 'app-credentials-panel',
  imports: [FormsModule, ...EUI_BUTTON, ...EUI_TEXTAREA],
  template: `
    <h2>Participant credentials</h2>
    <div class="field">
      <label for="csr-input">Certificate Signing Request (PEM, RFC 5967)</label>
      <textarea
        euiTextArea
        id="csr-input"
        name="csr"
        rows="6"
        class="full"
        [(ngModel)]="csr"
        [disabled]="uploadDisabled() || busy()"
        placeholder="-----BEGIN CERTIFICATE REQUEST-----"
        data-testid="csr-input"
      ></textarea>
      <input
        type="file"
        accept=".csr,.pem,.txt,application/pkcs10,application/x-pem-file"
        [disabled]="uploadDisabled() || busy()"
        (change)="onFile($event)"
        data-testid="csr-file"
      />
      @if (uploadDisabled()) {
        <span class="hint" data-testid="csr-installed">{{ installedText }}</span>
      }
    </div>
    <div class="toolbar">
      <button
        euiButton
        euiPrimary
        type="button"
        [disabled]="uploadDisabled() || busy() || !csr.trim()"
        (click)="upload()"
        data-testid="csr-upload"
      >
        Upload CSR
      </button>
      @if (showDownload()) {
        <button euiButton euiSecondary type="button" [disabled]="busy()" (click)="download()" data-testid="download-credentials">
          Download Credentials
        </button>
      }
    </div>
  `,
})
export class CredentialsPanelComponent implements OnChanges {
  private readonly service = inject(CredentialService);
  private readonly messages = inject(MessagesService);

  readonly request = input<CredentialRequestLike | null>(null);
  readonly linked = output<string>();

  protected csr = '';
  protected readonly busy = signal(false);
  protected readonly csrUploaded = signal(false);
  protected readonly installedText = CSR_INSTALLED_TEXT;
  protected readonly uploadDisabled = computed(() => csrUploadDisabled(this.request()));
  protected readonly showDownload = computed(() => downloadVisible(this.request(), this.csrUploaded()));
  private loadedFor: string | undefined;

  async ngOnChanges(): Promise<void> {
    const pid = this.request()?.participantId;
    if (!pid || pid === this.loadedFor) return;
    this.loadedFor = pid;
    try {
      this.csrUploaded.set(await this.service.isCsrUploaded(pid));
    } catch (e) {
      this.csrUploaded.set(false);
      this.messages.problem(e, 'The credential status could not be loaded.');
    }
  }

  async onFile(e: Event): Promise<void> {
    const file = (e.target as HTMLInputElement).files?.[0];
    if (file) this.csr = await file.text();
  }

  async upload(): Promise<void> {
    const pid = this.request()?.participantId;
    if (!pid || this.uploadDisabled()) return;
    this.busy.set(true);
    try {
      await this.service.uploadCsr(pid, this.csr.trim());
      this.csrUploaded.set(true);
      this.messages.success(CSR_UPLOADED_TEXT);
    } catch (e) {
      this.messages.problem(e, CSR_ERROR_PREFIX);
    } finally {
      this.busy.set(false);
    }
  }

  async download(): Promise<void> {
    const r = this.request();
    if (!r) return;
    this.busy.set(true);
    try {
      const id = await this.service.downloadCredential(r);
      this.messages.success(DOWNLOAD_OK_TEXT);
      if (id !== r.credentialId) this.linked.emit(id);
    } catch (e) {
      this.messages.problem(e, DOWNLOAD_ERROR_PREFIX);
    } finally {
      this.busy.set(false);
    }
  }
}
