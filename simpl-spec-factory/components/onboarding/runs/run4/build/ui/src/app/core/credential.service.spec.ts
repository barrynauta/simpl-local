import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { vi } from 'vitest';
import { CredentialsService, ParticipantsService } from '../api/generated/identityprovider-tier1-v2';
import { OnboardingRequestsManagementService } from '../api/generated/onboarding-v1';
import { FileDownloadService } from './file-download.service';
import {
  CREDENTIAL_FILE_NAME,
  CredentialService,
  credentialBlockVisible,
  csrUploadDisabled,
  downloadVisible,
} from './credential.service';

describe('D78 display rules', () => {
  const approved = { id: 'r1', participantId: 'p1', status: { value: 'APPROVED' } };
  it('the credential block is shown only for APPROVED requests', () => {
    expect(credentialBlockVisible(approved)).toBe(true);
    expect(credentialBlockVisible({ ...approved, status: { value: 'IN_REVIEW' } })).toBe(false);
  });
  it('the download button is not displayed without a CSR', () => {
    expect(downloadVisible(approved, false)).toBe(false);
  });
  it('the download button is displayed once a CSR is uploaded', () => {
    expect(downloadVisible(approved, true)).toBe(true);
  });
  it('the download button stays for a linked credential (re-download)', () => {
    expect(downloadVisible({ ...approved, credentialId: 'c1' }, false)).toBe(true);
  });
  it('the download button is never shown for a request that is not APPROVED', () => {
    expect(downloadVisible({ ...approved, status: { value: 'REJECTED' } }, true)).toBe(false);
  });
  it('CSR upload is disabled once a credential is linked', () => {
    expect(csrUploadDisabled({ ...approved, credentialId: 'c1' })).toBe(true);
    expect(csrUploadDisabled(approved)).toBe(false);
  });
});

describe('CredentialService (D78)', () => {
  let credentials: { getCredential: ReturnType<typeof vi.fn>; createCredential: ReturnType<typeof vi.fn>; getParticipantCredentials: ReturnType<typeof vi.fn> };
  let requests: { updateOnboardingRequest: ReturnType<typeof vi.fn> };
  let files: { save: ReturnType<typeof vi.fn> };
  let service: CredentialService;

  beforeEach(() => {
    credentials = { getCredential: vi.fn(), createCredential: vi.fn(), getParticipantCredentials: vi.fn() };
    requests = { updateOnboardingRequest: vi.fn() };
    files = { save: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        { provide: CredentialsService, useValue: credentials },
        { provide: ParticipantsService, useValue: { updateParticipantCSR: vi.fn(() => of({})) } },
        { provide: OnboardingRequestsManagementService, useValue: requests },
        { provide: FileDownloadService, useValue: files },
      ],
    });
    service = TestBed.inject(CredentialService);
  });

  it('re-download uses GET /credentials/{id} and issues nothing new', async () => {
    credentials.getCredential.mockReturnValue(of({ credentialId: 'c1', content: 'PEM' }));
    const id = await service.downloadCredential({ id: 'r1', participantId: 'p1', credentialId: 'c1', status: { value: 'APPROVED' } });
    expect(id).toBe('c1');
    expect(credentials.getCredential).toHaveBeenCalledWith('c1');
    expect(credentials.createCredential).not.toHaveBeenCalled();
    expect(requests.updateOnboardingRequest).not.toHaveBeenCalled();
    expect(files.save).toHaveBeenCalledWith('PEM', CREDENTIAL_FILE_NAME, 'application/x-pem-file');
  });

  it('first download issues the credential, links it to the request, then saves it', async () => {
    credentials.createCredential.mockReturnValue(of({ credentialId: 'c9', content: 'PEM9' }));
    requests.updateOnboardingRequest.mockReturnValue(of({}));
    const id = await service.downloadCredential({ id: 'r1', participantId: 'p1', status: { value: 'APPROVED' } });
    expect(id).toBe('c9');
    expect(requests.updateOnboardingRequest).toHaveBeenCalledWith('r1', { credentialId: 'c9' });
    expect(files.save).toHaveBeenCalledTimes(1);
  });

  it('a failed re-download throws and downloads nothing', async () => {
    credentials.getCredential.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 503 })));
    await expect(service.downloadCredential({ id: 'r1', participantId: 'p1', credentialId: 'c1' })).rejects.toBeTruthy();
    expect(files.save).not.toHaveBeenCalled();
  });

  it('a failed issue throws and downloads nothing', async () => {
    credentials.createCredential.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    await expect(service.downloadCredential({ id: 'r1', participantId: 'p1' })).rejects.toBeTruthy();
    expect(files.save).not.toHaveBeenCalled();
  });

  it('a failed link to the request throws and downloads nothing', async () => {
    credentials.createCredential.mockReturnValue(of({ credentialId: 'c9', content: 'PEM9' }));
    requests.updateOnboardingRequest.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    await expect(service.downloadCredential({ id: 'r1', participantId: 'p1' })).rejects.toBeTruthy();
    expect(files.save).not.toHaveBeenCalled();
  });

  it('a credential without content downloads nothing', async () => {
    credentials.getCredential.mockReturnValue(of({ credentialId: 'c1' }));
    await expect(service.downloadCredential({ id: 'r1', participantId: 'p1', credentialId: 'c1' })).rejects.toBeTruthy();
    expect(files.save).not.toHaveBeenCalled();
  });

  it('CSR uploaded when the IdP reports an installed CSR', async () => {
    credentials.getParticipantCredentials.mockReturnValue(of({ installedCSR: { csr: 'x' } }));
    expect(await service.isCsrUploaded('p1')).toBe(true);
    credentials.getParticipantCredentials.mockReturnValue(of({ installedCSR: null }));
    expect(await service.isCsrUploaded('p1')).toBe(false);
  });
});
