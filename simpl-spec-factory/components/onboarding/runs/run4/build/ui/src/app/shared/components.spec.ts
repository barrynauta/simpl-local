import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { vi } from 'vitest';
import { CommentsPanelComponent } from './comments-panel';
import { RequestSummaryComponent } from './request-summary';
import { CredentialsPanelComponent, DOWNLOAD_ERROR_PREFIX } from './credentials-panel';
import { CredentialService } from '../core/credential.service';
import { MessagesService } from '../core/messages.service';
import { FileDownloadService } from '../core/file-download.service';
import { ADDITIONAL_DOCS_BADGE } from '../core/domain';

const HOSTILE = '<b>bold</b><img src=x onerror="alert(1)"><script>alert(2)</script>';

async function settle(fixture: { whenStable(): Promise<unknown>; detectChanges(): void }): Promise<void> {
  fixture.detectChanges();
  await fixture.whenStable();
  fixture.detectChanges();
}

describe('plain-text rendering (D25)', () => {
  it('comments are shown as text, never as HTML', async () => {
    const fixture = TestBed.createComponent(CommentsPanelComponent);
    fixture.componentRef.setInput('comments', [{ id: '1', author: 'alice', content: HOSTILE, creationTimestamp: '2026-01-01T10:00:00Z' }]);
    await settle(fixture);
    const el: HTMLElement = fixture.nativeElement;
    const content = el.querySelector('[data-testid="comment-content"]')!;
    expect(content.textContent).toBe(HOSTILE);
    expect(content.querySelector('b, img, script')).toBeNull();
  });

  it('comments are listed newest first', async () => {
    const fixture = TestBed.createComponent(CommentsPanelComponent);
    fixture.componentRef.setInput('comments', [
      { id: '1', author: 'a', content: 'old', creationTimestamp: '2026-01-01T10:00:00Z' },
      { id: '2', author: 'b', content: 'new', creationTimestamp: '2026-03-01T10:00:00Z' },
    ]);
    await settle(fixture);
    const items = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('[data-testid="comment-content"]'));
    expect(items.map((i) => i.textContent)).toEqual(['new', 'old']);
  });

  it('application instructions and rejection cause are shown as text', async () => {
    const fixture = TestBed.createComponent(RequestSummaryComponent);
    fixture.componentRef.setInput('request', {
      id: 'r1',
      organization: 'ACME',
      status: { value: 'REJECTED' },
      rejectionCause: HOSTILE,
      onboardingTemplate: { applicationInstructions: HOSTILE },
      documents: [],
    });
    await settle(fixture);
    const el: HTMLElement = fixture.nativeElement;
    const instr = el.querySelector('[data-testid="application-instructions"]')!;
    expect(instr.textContent).toBe(HOSTILE);
    expect(instr.querySelector('b, img, script')).toBeNull();
    const cause = el.querySelector('[data-testid="detail-rejection-cause"]');
    expect(cause?.textContent?.trim()).toBe(HOSTILE);
    expect(cause?.querySelector('b, img, script')).toBeNull();
  });
});

describe('badge in the request summary (D75)', () => {
  it('shows the badge next to the unchanged status', async () => {
    const fixture = TestBed.createComponent(RequestSummaryComponent);
    fixture.componentRef.setInput('request', {
      id: 'r1',
      status: { value: 'IN_PROGRESS' },
      documents: [{ id: 'd', mandatory: true, hasContent: false }],
    });
    await settle(fixture);
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('[data-testid="detail-status"]')?.textContent?.trim()).toBe('IN PROGRESS');
    expect(el.querySelector('[data-testid="additional-docs-badge"]')?.textContent?.trim()).toBe(ADDITIONAL_DOCS_BADGE);
  });

  it('no badge when the requested document is uploaded', async () => {
    const fixture = TestBed.createComponent(RequestSummaryComponent);
    fixture.componentRef.setInput('request', {
      id: 'r1',
      status: { value: 'IN_PROGRESS' },
      documents: [{ id: 'd', mandatory: true, hasContent: true }],
    });
    await settle(fixture);
    expect((fixture.nativeElement as HTMLElement).querySelector('[data-testid="additional-docs-badge"]')).toBeNull();
  });
});

describe('credentials panel (D78)', () => {
  let service: { isCsrUploaded: ReturnType<typeof vi.fn>; uploadCsr: ReturnType<typeof vi.fn>; downloadCredential: ReturnType<typeof vi.fn> };
  let files: { save: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    service = { isCsrUploaded: vi.fn(), uploadCsr: vi.fn(), downloadCredential: vi.fn() };
    files = { save: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        { provide: CredentialService, useValue: service },
        { provide: FileDownloadService, useValue: files },
      ],
    });
  });

  async function panel(request: object) {
    const fixture = TestBed.createComponent(CredentialsPanelComponent);
    fixture.componentRef.setInput('request', request);
    fixture.detectChanges();
    await fixture.componentInstance.ngOnChanges();
    await settle(fixture);
    return fixture;
  }

  it('the download button is not displayed without a CSR', async () => {
    service.isCsrUploaded.mockResolvedValue(false);
    const f = await panel({ id: 'r1', participantId: 'p1', status: { value: 'APPROVED' } });
    expect((f.nativeElement as HTMLElement).querySelector('[data-testid="download-credentials"]')).toBeNull();
  });

  it('the download button is displayed when a CSR is installed', async () => {
    service.isCsrUploaded.mockResolvedValue(true);
    const f = await panel({ id: 'r1', participantId: 'p1', status: { value: 'APPROVED' } });
    expect((f.nativeElement as HTMLElement).querySelector('[data-testid="download-credentials"]')).not.toBeNull();
  });

  it('a failed download shows an error and saves no file', async () => {
    service.isCsrUploaded.mockResolvedValue(true);
    service.downloadCredential.mockRejectedValue(new HttpErrorResponse({ status: 503 }));
    const f = await panel({ id: 'r1', participantId: 'p1', credentialId: 'c1', status: { value: 'APPROVED' } });
    const btn = (f.nativeElement as HTMLElement).querySelector('[data-testid="download-credentials"]') as HTMLButtonElement;
    btn.click();
    await settle(f);
    await new Promise((r) => setTimeout(r, 0));
    const msgs = TestBed.inject(MessagesService).messages();
    expect(msgs.some((m) => m.kind === 'danger' && m.text.startsWith(DOWNLOAD_ERROR_PREFIX))).toBe(true);
    expect(files.save).not.toHaveBeenCalled();
  });
});
