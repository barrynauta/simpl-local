import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CredentialsService, ParticipantsService } from '../api/generated/identityprovider-tier1-v2';
import { OnboardingRequestsManagementService } from '../api/generated/onboarding-v1';
import { FileDownloadService } from './file-download.service';

export const CREDENTIAL_FILE_NAME = 'certificate.pem';
export const CREDENTIAL_REASON = 'Credential requested by the applicant from the onboarding portal after approval';

export interface CredentialRequestLike {
  id?: string;
  participantId?: string;
  credentialId?: string;
  status?: { value?: string };
}

/** D78 display rules, pure. */
export function credentialBlockVisible(r: CredentialRequestLike | null | undefined): boolean {
  return r?.status?.value === 'APPROVED';
}

/** CSR upload is disabled once a credential is linked to the request (upstream reading of 'installed', SIMPL-15726). */
export function csrUploadDisabled(r: CredentialRequestLike | null | undefined): boolean {
  return !!r?.credentialId;
}

/** The download button is not displayed until a CSR is uploaded (SIMPL-22408/AC5). */
export function downloadVisible(r: CredentialRequestLike | null | undefined, csrUploaded: boolean): boolean {
  return credentialBlockVisible(r) && (csrUploaded || !!r?.credentialId);
}

/**
 * The credential feature of D78: CSR upload to the Identity Provider and download of the
 * participant credential, issued once and linked to the onboarding request, then downloaded
 * again with GET /credentials/{credentialId} without issuing a new one (SIMPL-22408).
 */
@Injectable({ providedIn: 'root' })
export class CredentialService {
  private readonly participants = inject(ParticipantsService);
  private readonly credentials = inject(CredentialsService);
  private readonly requests = inject(OnboardingRequestsManagementService);
  private readonly files = inject(FileDownloadService);

  /** True when the Identity Provider reports an installed CSR for the participant. */
  async isCsrUploaded(participantId: string): Promise<boolean> {
    const page = await firstValueFrom(this.credentials.getParticipantCredentials(participantId));
    const csr = page?.installedCSR as { csr?: string } | null | undefined;
    return !!csr && (typeof csr !== 'object' || Object.keys(csr).length > 0);
  }

  async uploadCsr(participantId: string, csr: string): Promise<void> {
    await firstValueFrom(this.participants.updateParticipantCSR(participantId, { csr }));
  }

  /**
   * Downloads certificate.pem. Without a linked credential: POST createCredential, then PATCH the
   * request with the credentialId, then save the file. With a linked credential: GET it and save
   * it; nothing new is issued. Any failure throws before a file is saved. Returns the credential id.
   */
  async downloadCredential(request: CredentialRequestLike): Promise<string> {
    if (!request.participantId) throw new Error('The request has no participant.');
    let credentialId = request.credentialId;
    let content: string | undefined;
    if (credentialId) {
      const cred = await firstValueFrom(this.credentials.getCredential(credentialId));
      content = cred?.content;
    } else {
      const created = await firstValueFrom(
        this.credentials.createCredential(request.participantId, { reason: CREDENTIAL_REASON }),
      );
      credentialId = created?.credentialId;
      content = created?.content;
      if (!credentialId) throw new Error('The Identity Provider returned no credential.');
      await firstValueFrom(this.requests.updateOnboardingRequest(request.id ?? '', { credentialId }));
    }
    if (!content) throw new Error('The credential has no content.');
    this.files.save(content, CREDENTIAL_FILE_NAME, 'application/x-pem-file');
    return credentialId;
  }
}
