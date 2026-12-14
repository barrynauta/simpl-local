import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { EuiBadgeComponent } from '@eui/components/eui-badge';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { firstValueFrom } from 'rxjs';
import type { Document, OnboardingRequestResponse } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import {
  BADGE_ADDITIONAL_DOCUMENTS,
  expirationDate,
  hasMissingRequestedDocument,
  isRequestedDocument,
  missingMandatoryDocuments,
  statusLabel,
  statusValue,
} from '../core/request-rules';
import { CommentsComponent } from '../shared/comments.component';
import { EidasAttributesDialogComponent, type EidasDialogData } from '../shared/eidas-attributes-dialog.component';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { downloadBase64, readFileAsBase64 } from '../shared/files';
import { DATE_TIME_FORMAT, DOCUMENT_TYPE_LABELS, yesNo } from '../shared/format';
import { ModalService } from '../shared/modal.service';
import { NoPermissionComponent } from '../shared/no-permission.component';
import { RuleExecutionsComponent } from '../shared/rule-executions.component';
import { CredentialBlockComponent } from './credential-block.component';

export const APPLICANT_TEXTS = {
  uploadAfterReview: 'This document can be uploaded only after the review has completed.',
  eidasOnly: 'Only users authenticated via eIDAS can upload this document.',
  mustSubmit: 'The request must be submitted to start the review.',
  submitted: 'The onboarding request has been submitted.',
  deleteMessage: (organisation: string): string =>
    `You are about to delete this onboarding request for the organisation ${organisation}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?`,
} as const;

const DELETABLE = new Set(['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW']);

/** The applicant's request page (SIMPL-4637, 6284, 31018, 20243, 13257, 4653, 4690, 31476, D78). */
@Component({
  selector: 'app-applicant-detail',
  imports: [
    DatePipe,
    EuiBadgeComponent,
    EuiButtonComponent,
    CommentsComponent,
    CredentialBlockComponent,
    ErrorMessageComponent,
    FeedbackComponent,
    NoPermissionComponent,
    RuleExecutionsComponent,
  ],
  templateUrl: './applicant-detail.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ApplicantDetailComponent implements OnInit {
  readonly id = input.required<string>();

  protected readonly texts = APPLICANT_TEXTS;
  protected readonly badgeText = BADGE_ADDITIONAL_DOCUMENTS;
  protected readonly typeLabels = DOCUMENT_TYPE_LABELS;
  protected readonly dateFormat = DATE_TIME_FORMAT;
  protected readonly yesNo = yesNo;
  protected readonly request = signal<OnboardingRequestResponse | null>(null);
  protected readonly loading = signal(true);
  protected readonly notPermitted = signal(false);
  protected readonly loadError = signal<ParsedProblem | null>(null);
  protected readonly actionError = signal<ParsedProblem | null>(null);
  protected readonly feedback = signal<string | null>(null);
  protected readonly busy = signal(false);
  protected readonly commentBusy = signal(false);
  protected readonly commentError = signal<ParsedProblem | null>(null);
  protected readonly documentErrors = signal<Readonly<Partial<Record<string, ParsedProblem>>>>({});
  protected readonly documentFeedback = signal<Readonly<Partial<Record<string, string>>>>({});
  protected readonly eidasSession = signal<boolean | null>(null);

  protected readonly status = computed(() => statusValue(this.request() ?? undefined));
  protected readonly label = computed(() => statusLabel(this.request() ?? undefined));
  protected readonly inProgress = computed(() => this.status() === 'IN_PROGRESS');
  protected readonly showBadge = computed(() => hasMissingRequestedDocument(this.request() ?? undefined));
  protected readonly missingMandatory = computed(() => missingMandatoryDocuments(this.request() ?? undefined));
  protected readonly canSubmit = computed(() => this.inProgress() && this.missingMandatory().length === 0 && !this.busy());
  protected readonly canDelete = computed(() => DELETABLE.has(this.status() ?? '') && !this.busy());
  protected readonly expiresAt = computed(() => {
    const r = this.request();
    return r && this.inProgress() ? expirationDate(r) : null;
  });
  protected readonly sortedDocuments = computed(() => this.request()?.documents ?? []);
  protected readonly showCredentials = computed(() => this.status() === 'APPROVED' && Boolean(this.request()?.participantId));

  private readonly comments = viewChild(CommentsComponent);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly modal = inject(ModalService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    await this.load();
  }

  protected documentName(document: Document): string {
    if (document.type === 'EIDAS') {
      return document.documentTemplate?.name ?? DOCUMENT_TYPE_LABELS['EIDAS'] ?? 'eIDAS document';
    }
    return document.documentTemplate?.name ?? (isRequestedDocument(document) ? 'Additional document' : 'Document');
  }

  protected documentDescription(document: Document): string {
    return document.documentTemplate?.description ?? document.description ?? '';
  }

  protected isRequested(document: Document): boolean {
    return isRequestedDocument(document);
  }

  /** REG-013: a requested slot while IN_REVIEW cannot be uploaded yet. */
  protected waitsForReview(document: Document): boolean {
    return isRequestedDocument(document) && this.status() === 'IN_REVIEW';
  }

  protected uploadAllowed(document: Document): boolean {
    return this.inProgress() && document.type !== 'EIDAS' && !this.busy();
  }

  protected async upload(document: Document, event: Event): Promise<void> {
    const inputElement = event.target as HTMLInputElement;
    const file = inputElement.files?.[0];
    const request = this.request();
    if (!file || !request || !document.id) {
      return;
    }
    this.setDocumentMessage(document.id, null, null);
    this.busy.set(true);
    try {
      const content = await readFileAsBase64(file);
      const updated = await firstValueFrom(
        this.api.requests().uploadDocument(request.id, { id: document.id, filename: file.name, content }),
      );
      await this.applyOrReload(updated);
      this.setDocumentMessage(document.id, null, `The file ${file.name} has been uploaded.`);
    } catch (error: unknown) {
      this.setDocumentMessage(document.id, parseProblem(error), null);
    } finally {
      inputElement.value = '';
      this.busy.set(false);
    }
  }

  protected async download(document: Document): Promise<void> {
    const request = this.request();
    if (!request || !document.id) {
      return;
    }
    this.setDocumentMessage(document.id, null, null);
    try {
      const full = await firstValueFrom(this.api.requests().getDocument(request.id, document.id));
      if (!full.content) {
        throw new Error('No content');
      }
      downloadBase64(full.content, full.filename ?? document.filename ?? 'document', full.mimeType?.value ?? document.mimeType?.value ?? '');
    } catch (error: unknown) {
      this.setDocumentMessage(document.id, parseProblem(error), null);
    }
  }

  protected async deleteContent(document: Document): Promise<void> {
    const request = this.request();
    if (!request || !document.id) {
      return;
    }
    this.setDocumentMessage(document.id, null, null);
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.requests().deleteDocument(request.id, document.id));
      await this.reload();
      this.setDocumentMessage(document.id, null, 'The file has been removed.');
    } catch (error: unknown) {
      this.setDocumentMessage(document.id, parseProblem(error), null);
    } finally {
      this.busy.set(false);
    }
  }

  protected async retrieveEidas(document: Document): Promise<void> {
    const request = this.request();
    if (!request || !document.id) {
      return;
    }
    this.setDocumentMessage(document.id, null, null);
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.requests().fetchEidasAttributes(request.id, document.id));
      await this.reload();
      this.setDocumentMessage(document.id, null, 'Your eIDAS data has been retrieved.');
    } catch (error: unknown) {
      this.setDocumentMessage(document.id, parseProblem(error), null);
    } finally {
      this.busy.set(false);
    }
  }

  protected viewEidas(document: Document): void {
    const request = this.request();
    if (!request || !document.id) {
      return;
    }
    this.modal.open<void, EidasDialogData>(EidasAttributesDialogComponent, {
      requestId: request.id,
      documentId: document.id,
      title: 'My eIDAS Data',
    });
  }

  protected async addComment(content: string): Promise<void> {
    const request = this.request();
    if (!request) {
      return;
    }
    this.commentBusy.set(true);
    this.commentError.set(null);
    try {
      const updated = await firstValueFrom(this.api.requests().addComment(request.id, { content }));
      await this.applyOrReload(updated);
      this.comments()?.clear();
    } catch (error: unknown) {
      this.commentError.set(parseProblem(error));
    } finally {
      this.commentBusy.set(false);
    }
  }

  protected async submit(): Promise<void> {
    const request = this.request();
    if (!request || !this.canSubmit()) {
      return;
    }
    const confirmed = await this.modal.confirm({
      title: 'Submit onboarding request',
      message: 'Do you want to submit this onboarding request for review? After submission you cannot change it until the review is completed.',
      confirmLabel: 'Submit',
    });
    if (!confirmed) {
      return;
    }
    this.busy.set(true);
    this.actionError.set(null);
    this.feedback.set(null);
    try {
      const updated = await firstValueFrom(this.api.requests().submit(request.id));
      await this.applyOrReload(updated);
      this.feedback.set(`${APPLICANT_TEXTS.submitted} New status: ${this.label()}.`);
    } catch (error: unknown) {
      this.actionError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected async remove(): Promise<void> {
    const request = this.request();
    if (!request || !this.canDelete()) {
      return;
    }
    const confirmed = await this.modal.confirm({
      title: 'Delete onboarding request',
      message: APPLICANT_TEXTS.deleteMessage(request.organization),
      confirmLabel: 'Delete',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    this.busy.set(true);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.api.requests().deleteOnboardingRequest(request.id));
      await this.router.navigateByUrl('/onboarding/application/onboarding-requests');
    } catch (error: unknown) {
      this.actionError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected onRequestChange(updated: OnboardingRequestResponse): void {
    this.request.set(updated);
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    try {
      await this.reload();
    } catch (error: unknown) {
      const problem = parseProblem(error);
      if (problem.status === 404 || problem.status === 403) {
        this.notPermitted.set(true);
      } else {
        this.loadError.set(problem);
      }
    } finally {
      this.loading.set(false);
    }
    await this.checkEidasSession();
  }

  private async reload(): Promise<void> {
    const request = await firstValueFrom(this.api.requests().getOnboardingRequest(this.id()));
    this.request.set(request);
  }

  private async applyOrReload(updated: unknown): Promise<void> {
    if (updated !== null && typeof updated === 'object' && 'id' in updated && 'status' in updated) {
      this.request.set(updated as OnboardingRequestResponse);
      return;
    }
    await this.reload();
  }

  /** SIMPL-20243 AC5: the session type comes from GET /tier1/v2/user, the idp claim is the fallback. */
  private async checkEidasSession(): Promise<void> {
    const hasEidasDocument = (this.request()?.documents ?? []).some((d) => d.type === 'EIDAS');
    if (!hasEidasDocument) {
      return;
    }
    try {
      const user = await firstValueFrom(this.api.userSession().getUserSessionData());
      this.eidasSession.set(user?.authProvider === 'EIDAS');
    } catch {
      this.eidasSession.set(this.auth.session()?.idp === 'eidas');
    }
  }

  private setDocumentMessage(documentId: string, error: ParsedProblem | null, message: string | null): void {
    this.documentErrors.update((all) => {
      const next = { ...all };
      if (error) {
        next[documentId] = error;
      } else {
        delete next[documentId];
      }
      return next;
    });
    this.documentFeedback.update((all) => {
      const next = { ...all };
      if (message) {
        next[documentId] = message;
      } else {
        delete next[documentId];
      }
      return next;
    });
  }
}
