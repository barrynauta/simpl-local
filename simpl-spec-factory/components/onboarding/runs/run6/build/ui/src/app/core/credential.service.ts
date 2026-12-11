import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { localError } from './problem';
import { saveBlob } from './domain';

export const CERTIFICATE_FILENAME = 'certificate.pem';
export const CREDENTIAL_REASON = 'Credential downloaded by the applicant from the onboarding request page';

export interface InstalledCsr {
  commonName?: string;
  organization?: string;
  organizationalUnit?: string;
  country?: string;
  csr?: string;
}

/**
 * CSR upload and credential download of an approved request (decision D78, SIMPL-22408, SIMPL-17944).
 * Identity Provider calls go through the identity prefix with the applicant token.
 */
@Injectable({ providedIn: 'root' })
export class CredentialService {
  private readonly api = inject(ApiService);

  /** The CSR installed for the participant (field installedCSR of getParticipantCredentials), or null. */
  async installedCsr(participantId: string): Promise<InstalledCsr | null> {
    const page = await firstValueFrom(this.api.identityCredentials.getParticipantCredentials(participantId));
    const csr = (page as { installedCSR?: InstalledCsr } | null)?.installedCSR;
    return csr && (csr.csr || csr.commonName) ? csr : null;
  }

  async uploadCsr(participantId: string, csr: string): Promise<InstalledCsr> {
    return (await firstValueFrom(
      this.api.identityParticipants.updateParticipantCSR(participantId, { csr }),
    )) as InstalledCsr;
  }

  /**
   * Downloads certificate.pem. Without a linked credential: issue one (POST /participants/{id}/credentials),
   * store its id on the request (PATCH /v1/onboardingRequests/{id}), then download. With a linked credential:
   * GET /credentials/{credentialId}, no new credential. Returns the credential id. Throws on any failure,
   * before any file is saved.
   */
  async downloadCredential(req: {
    id: string;
    participantId: string;
    credentialId?: string | null;
  }): Promise<string> {
    let credentialId = req.credentialId ?? '';
    let content: string | undefined;
    if (credentialId) {
      const cred = await firstValueFrom(this.api.identityCredentials.getCredential(credentialId));
      content = cred?.content;
    } else {
      const issued = await firstValueFrom(
        this.api.identityCredentials.createCredential(req.participantId, { reason: CREDENTIAL_REASON }),
      );
      credentialId = issued?.credentialId ?? '';
      if (!credentialId) {
        throw { uiError: localError('The Identity Provider did not return a credential.') };
      }
      await firstValueFrom(
        this.api.applicant.requests.updateOnboardingRequest(req.id, { credentialId }),
      );
      content = issued.content;
      if (!content) {
        const cred = await firstValueFrom(this.api.identityCredentials.getCredential(credentialId));
        content = cred?.content;
      }
    }
    if (!content) {
      throw { uiError: localError('The credential has no content to download.') };
    }
    saveBlob(new Blob([content], { type: 'application/x-pem-file' }), CERTIFICATE_FILENAME);
    return credentialId;
  }
}
