import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiTextareaComponent } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import type { OnboardingRequestResponse } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { credentialButtonState, csrUploadEnabled } from '../core/request-rules';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { downloadText, readFileAsText } from '../shared/files';

export const CREDENTIAL_TEXTS = {
  csrSuccess: 'The CSR has been successfully processed.',
  csrInvalid: 'The CSR is invalid.',
  alreadyInstalled: 'The credential is already installed. A new CSR cannot be uploaded.',
  downloadSuccess: 'The credentials have been downloaded.',
  reason: 'Onboarding credential download',
  fileName: 'certificate.pem',
} as const;

/** D78: CSR upload and credential download on an APPROVED request (SIMPL-22408, 17944, 15726). */
@Component({
  selector: 'app-credential-block',
  imports: [FormsModule, EuiButtonComponent, EuiTextareaComponent, ErrorMessageComponent, FeedbackComponent],
  templateUrl: './credential-block.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CredentialBlockComponent implements OnInit {
  readonly request = input.required<OnboardingRequestResponse>();
  readonly requestChange = output<OnboardingRequestResponse>();

  protected readonly texts = CREDENTIAL_TEXTS;
  protected readonly csr = signal('');
  protected readonly csrUploaded = signal(false);
  protected readonly checking = signal(true);
  protected readonly busy = signal(false);
  protected readonly csrError = signal<ParsedProblem | null>(null);
  protected readonly csrFeedback = signal<string | null>(null);
  protected readonly downloadError = signal<ParsedProblem | null>(null);
  protected readonly downloadFeedback = signal<string | null>(null);
  protected readonly statusError = signal<ParsedProblem | null>(null);
  protected readonly uploadEnabled = computed(() => csrUploadEnabled(this.request().credentialId));
  protected readonly button = computed(() =>
    credentialButtonState({ csrUploaded: this.csrUploaded(), credentialId: this.request().credentialId, busy: this.busy() }),
  );
  private readonly api = inject(ApiService);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    await this.refreshCsrState();
  }

  protected async onCsrFile(event: Event): Promise<void> {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      this.csr.set(await readFileAsText(file));
    }
  }

  protected async uploadCsr(): Promise<void> {
    const participantId = this.request().participantId;
    if (!participantId || this.csr().trim() === '' || !this.uploadEnabled()) {
      return;
    }
    this.busy.set(true);
    this.csrError.set(null);
    this.csrFeedback.set(null);
    try {
      await firstValueFrom(this.api.idpParticipants().updateParticipantCSR(participantId, { csr: this.csr().trim() }));
      this.csrFeedback.set(CREDENTIAL_TEXTS.csrSuccess);
      this.csrUploaded.set(true);
      await this.refreshCsrState();
    } catch (error: unknown) {
      const problem = parseProblem(error);
      this.csrError.set(
        problem.status === 400
          ? { ...problem, message: problem.detail ? `${CREDENTIAL_TEXTS.csrInvalid} ${problem.detail}` : CREDENTIAL_TEXTS.csrInvalid }
          : problem,
      );
    } finally {
      this.busy.set(false);
    }
  }

  protected async downloadCredentials(): Promise<void> {
    const current = this.request();
    const participantId = current.participantId;
    if (!participantId || !this.button().enabled) {
      return;
    }
    this.busy.set(true);
    this.downloadError.set(null);
    this.downloadFeedback.set(null);
    try {
      let content: string;
      if (current.credentialId) {
        const credential = await firstValueFrom(this.api.idpCredentials().getCredential(current.credentialId));
        content = credential.content;
      } else {
        const credential = await firstValueFrom(
          this.api.idpCredentials().createCredential(participantId, { reason: CREDENTIAL_TEXTS.reason }),
        );
        const updated = await firstValueFrom(
          this.api.requests().updateOnboardingRequest(current.id, { credentialId: credential.credentialId }),
        );
        content = credential.content;
        this.requestChange.emit(updated?.id ? updated : { ...current, credentialId: credential.credentialId });
      }
      if (typeof content !== 'string' || content === '') {
        throw new Error('Empty credential');
      }
      downloadText(content, CREDENTIAL_TEXTS.fileName, 'application/x-pem-file');
      this.downloadFeedback.set(CREDENTIAL_TEXTS.downloadSuccess);
    } catch (error: unknown) {
      this.downloadError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  private async refreshCsrState(): Promise<void> {
    const participantId = this.request().participantId;
    if (!participantId) {
      this.checking.set(false);
      return;
    }
    this.checking.set(true);
    try {
      const credentials = await firstValueFrom(this.api.idpCredentials().getParticipantCredentials(participantId));
      this.csrUploaded.set(credentials?.installedCSR !== undefined && credentials.installedCSR !== null);
      this.statusError.set(null);
    } catch (error: unknown) {
      this.statusError.set(parseProblem(error));
    } finally {
      this.checking.set(false);
    }
  }
}
