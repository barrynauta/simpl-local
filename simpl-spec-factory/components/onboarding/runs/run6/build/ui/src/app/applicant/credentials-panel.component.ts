import { Component, inject, input, OnInit, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { CredentialService, InstalledCsr } from '../core/credential.service';
import { fileToText } from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';

export const CSR_SUCCESS = 'The CSR has been successfully processed.';
export const CSR_ERROR_PREFIX = 'The CSR is invalid or could not be uploaded.';
export const CSR_LOCKED = 'The credential is already installed: a new Certificate Signing Request (CSR) cannot be uploaded.';
export const DOWNLOAD_SUCCESS = 'The credential has been downloaded (certificate.pem).';
export const DOWNLOAD_ERROR_PREFIX = 'The credential could not be downloaded.';
export const NO_CSR_TEXT = 'Upload a Certificate Signing Request (CSR) to be able to download the credentials.';

/**
 * D78 credential block of an APPROVED request: CSR upload (disabled once a credentialId is linked),
 * "Download Credentials" shown only when the Identity Provider reports an installed CSR.
 */
@Component({
  selector: 'app-credentials-panel',
  imports: [FormsModule, ErrorAlertComponent, MessageComponent, ...EUI_BUTTON, ...EUI_TEXTAREA],
  template: `
    <section class="app-card" aria-labelledby="credentials-title">
      <h2 id="credentials-title">Credentials</h2>
      <h3>Certificate Signing Request (CSR)</h3>
      @if (locked()) {
        <app-message kind="info" [text]="lockedText" />
      }
      <div class="app-field">
        <label for="csr-file">CSR file</label>
        <input id="csr-file" type="file" accept=".csr,.pem,.txt,.req" [disabled]="locked() || uploading()"
          (change)="onFile($event)" />
      </div>
      <div class="app-field">
        <label for="csr-text">CSR in PEM format (RFC 5967)</label>
        <textarea euiTextArea id="csr-text" name="csr" rows="6" [disabled]="locked() || uploading()"
          [(ngModel)]="csrText"></textarea>
      </div>
      <button euiButton euiPrimary type="button" [disabled]="locked() || uploading() || !csrText.trim()" (click)="upload()">
        Upload CSR
      </button>
      <app-message [text]="csrMessage()" />
      <app-error-alert [error]="csrError()" [prefix]="csrErrorPrefix" />

      @if (installedCsr(); as c) {
        <h3>Uploaded CSR</h3>
        <dl class="app-dl">
          @if (c.commonName) { <dt>Common name</dt><dd>{{ c.commonName }}</dd> }
          @if (c.organization) { <dt>Organisation</dt><dd>{{ c.organization }}</dd> }
          @if (c.organizationalUnit) { <dt>Organisational unit</dt><dd>{{ c.organizationalUnit }}</dd> }
          @if (c.country) { <dt>Country</dt><dd>{{ c.country }}</dd> }
        </dl>
      }

      <h3>Credential</h3>
      @if (checking()) {
        <p>Checking the uploaded CSR...</p>
      }
      <app-error-alert [error]="csrStateError()" prefix="The CSR status could not be read from the Identity Provider." />
      @if (installedCsr()) {
        <button euiButton euiPrimary type="button" [disabled]="downloading()" (click)="download()">Download Credentials</button>
      } @else if (!checking() && !csrStateError()) {
        <p>{{ noCsrText }}</p>
      }
      <app-message [text]="downloadMessage()" />
      <app-error-alert [error]="downloadError()" [prefix]="downloadErrorPrefix" />
    </section>
  `,
})
export class CredentialsPanelComponent implements OnInit {
  private readonly credentials = inject(CredentialService);
  readonly requestId = input.required<string>();
  readonly participantId = input<string | null | undefined>(null);
  readonly credentialId = input<string | null | undefined>(null);
  readonly credentialLinked = output<string>();

  get lockedText() {

    return CSR_LOCKED;

  }
  get noCsrText() {
    return NO_CSR_TEXT;
  }
  get csrErrorPrefix() {
    return CSR_ERROR_PREFIX;
  }
  get downloadErrorPrefix() {
    return DOWNLOAD_ERROR_PREFIX;
  }

  csrText = '';
  readonly installedCsr = signal<InstalledCsr | null>(null);
  readonly checking = signal(false);
  readonly csrStateError = signal<UiError | null>(null);
  readonly uploading = signal(false);
  readonly csrMessage = signal('');
  readonly csrError = signal<UiError | null>(null);
  readonly downloading = signal(false);
  readonly downloadMessage = signal('');
  readonly downloadError = signal<UiError | null>(null);
  private readonly linkedId = signal<string>('');

  locked(): boolean {
    return !!(this.linkedId() || this.credentialId());
  }

  ngOnInit(): void {
    void this.refreshCsr();
  }

  async refreshCsr(): Promise<void> {
    const pid = this.participantId();
    if (!pid) {
      return;
    }
    this.checking.set(true);
    this.csrStateError.set(null);
    try {
      this.installedCsr.set(await this.credentials.installedCsr(pid));
    } catch (e) {
      this.csrStateError.set(toUiError(e));
    } finally {
      this.checking.set(false);
    }
  }

  async onFile(ev: Event): Promise<void> {
    const file = (ev.target as HTMLInputElement).files?.[0];
    if (file) {
      this.csrText = await fileToText(file);
    }
  }

  async upload(): Promise<void> {
    const pid = this.participantId();
    if (!pid || this.locked()) {
      return;
    }
    this.uploading.set(true);
    this.csrMessage.set('');
    this.csrError.set(null);
    try {
      const res = await this.credentials.uploadCsr(pid, this.csrText.trim());
      this.csrMessage.set(CSR_SUCCESS);
      if (res && (res.csr || res.commonName)) {
        this.installedCsr.set(res);
      } else {
        await this.refreshCsr();
      }
    } catch (e) {
      this.csrError.set(toUiError(e));
    } finally {
      this.uploading.set(false);
    }
  }

  async download(): Promise<void> {
    const pid = this.participantId();
    if (!pid) {
      return;
    }
    this.downloading.set(true);
    this.downloadMessage.set('');
    this.downloadError.set(null);
    try {
      const id = await this.credentials.downloadCredential({
        id: this.requestId(),
        participantId: pid,
        credentialId: this.linkedId() || this.credentialId(),
      });
      const wasLinked = !!(this.linkedId() || this.credentialId());
      this.linkedId.set(id);
      this.downloadMessage.set(DOWNLOAD_SUCCESS);
      if (!wasLinked) {
        this.credentialLinked.emit(id);
      }
    } catch (e) {
      this.downloadError.set(toUiError(e));
    } finally {
      this.downloading.set(false);
    }
  }
}
