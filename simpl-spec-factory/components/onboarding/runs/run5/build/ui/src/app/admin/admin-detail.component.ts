import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, type OnDestroy, type OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import { firstValueFrom } from 'rxjs';
import type { Document, ExpirationTimeframeTimeUnit, MimeType, OnboardingRequestResponse } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { STATUS_LABELS, hasFaultExecution, isRequestedDocument, markRetryStarted, statusLabel, statusValue } from '../core/request-rules';
import { AddAttributeDialogComponent, type AddAttributeData, type CatalogueAttribute } from '../shared/add-attribute-dialog.component';
import { CommentsComponent } from '../shared/comments.component';
import { EidasAttributesDialogComponent, type EidasDialogData } from '../shared/eidas-attributes-dialog.component';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { downloadBase64 } from '../shared/files';
import { DATE_TIME_FORMAT, DOCUMENT_TYPE_LABELS, UNIT_LABELS, yesNo } from '../shared/format';
import { IdentityAttributeCatalogueService } from '../shared/identity-attribute-catalogue.service';
import { ModalService } from '../shared/modal.service';
import { NoPermissionComponent } from '../shared/no-permission.component';
import { RuleExecutionsComponent } from '../shared/rule-executions.component';
import { AdditionalDocumentDialogComponent, type AdditionalDocumentData, type AdditionalDocumentResult, REQUEST_REVIEW_NOTE } from './additional-document-dialog.component';
import { ADMIN_DETAIL_BASE } from './admin-list.component';
import { RejectDialogComponent } from './reject-dialog.component';

export const ADMIN_TEXTS = {
  notUploaded: 'The applicant has not uploaded this document yet.',
  noAttributesWarning: 'This request has no identity attributes. The participant will be onboarded without identity attributes.',
  deleteRejected: (organisation: string): string =>
    `You are about to delete a rejected onboarding request for the organisation ${organisation}. Do you wish to proceed?`,
  deleteApproved: (organisation: string): string =>
    `You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation ${organisation} will keep operating in the data space. Do you wish to proceed?`,
} as const;

/** How often and how many times the page refreshes after "Retry Failed Rules" (REG-009). */
export const RETRY_POLL_INTERVAL_MS = 3000;
export const RETRY_POLL_COUNT = 5;

const FINAL = new Set(['APPROVED', 'REJECTED']);

/** NOTARY request page (SIMPL-277, 278, 4652, 4649, 4697, 6283, 8226, 8228, 13256, 21599, 24268, 31016, 31019). */
@Component({
  selector: 'app-admin-detail',
  imports: [
    DatePipe,
    FormsModule,
    EuiButtonComponent,
    EuiInputTextComponent,
    EuiSelectComponent,
    CommentsComponent,
    ErrorMessageComponent,
    FeedbackComponent,
    NoPermissionComponent,
    RuleExecutionsComponent,
  ],
  templateUrl: './admin-detail.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminDetailComponent implements OnInit, OnDestroy {
  readonly id = input.required<string>();

  protected readonly texts = ADMIN_TEXTS;
  protected readonly reviewNote = REQUEST_REVIEW_NOTE;
  protected readonly typeLabels = DOCUMENT_TYPE_LABELS;
  protected readonly unitLabels = UNIT_LABELS;
  protected readonly units: readonly ExpirationTimeframeTimeUnit[] = ['HOUR', 'DAY', 'YEAR'];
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
  protected readonly mimeTypes = signal<MimeType[]>([]);
  private readonly evaluatingLabel = signal<string>(STATUS_LABELS.EVALUATING);

  protected readonly attributes = signal<string[]>([]);
  protected readonly attributesDirty = signal(false);
  protected readonly attributesError = signal<ParsedProblem | null>(null);
  protected readonly attributesFeedback = signal<string | null>(null);
  protected readonly catalogue = signal<CatalogueAttribute[]>([]);
  protected readonly catalogueError = signal<ParsedProblem | null>(null);

  protected readonly timeframe = signal<number | null>(null);
  protected readonly timeframeUnit = signal<ExpirationTimeframeTimeUnit>('DAY');
  protected readonly timeframeError = signal<ParsedProblem | null>(null);
  protected readonly timeframeFeedback = signal<string | null>(null);

  protected readonly status = computed(() => statusValue(this.request() ?? undefined));
  protected readonly label = computed(() => statusLabel(this.request() ?? undefined));
  protected readonly inReview = computed(() => this.status() === 'IN_REVIEW');
  protected readonly isFinal = computed(() => FINAL.has(this.status() ?? ''));
  protected readonly showRetry = computed(() => hasFaultExecution(this.request() ?? undefined));
  protected readonly canDelete = computed(() => this.isFinal() && !this.busy());
  protected readonly catalogueNames = computed(() => new Map(this.catalogue().map((a) => [a.code, a.name])));
  protected readonly timeframeValid = computed(() => {
    const value = this.timeframe();
    return value !== null && Number.isInteger(value) && value >= 0 && value <= 1000;
  });

  private readonly comments = viewChild(CommentsComponent);
  private readonly api = inject(ApiService);
  private readonly modal = inject(ModalService);
  private readonly router = inject(Router);
  private readonly catalogueService = inject(IdentityAttributeCatalogueService);
  private pollHandle: ReturnType<typeof setTimeout> | undefined;

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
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
    if (this.request()) {
      void this.loadAttributes();
      void this.loadCatalogue();
      void this.loadMimeTypes();
      void this.loadStatusLabels();
    }
  }

  ngOnDestroy(): void {
    clearTimeout(this.pollHandle);
  }

  protected documentName(document: Document): string {
    if (document.type === 'EIDAS') {
      return document.documentTemplate?.name ?? 'eIDAS document';
    }
    return document.documentTemplate?.name ?? (isRequestedDocument(document) ? 'Additional document' : 'Document');
  }

  protected documentDescription(document: Document): string {
    return document.documentTemplate?.description ?? document.description ?? '';
  }

  protected isRequested(document: Document): boolean {
    return isRequestedDocument(document);
  }

  protected attributeName(code: string): string {
    return this.catalogueNames().get(code) ?? code;
  }

  protected async download(document: Document): Promise<void> {
    const request = this.request();
    if (!request || !document.id) {
      return;
    }
    this.setDocumentError(document.id, null);
    try {
      const full = await firstValueFrom(this.api.requests().getDocument(request.id, document.id));
      if (!full.content) {
        throw new Error('No content');
      }
      downloadBase64(full.content, full.filename ?? document.filename ?? 'document', full.mimeType?.value ?? document.mimeType?.value ?? '');
    } catch (error: unknown) {
      this.setDocumentError(document.id, parseProblem(error));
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
      title: 'eIDAS Data',
    });
  }

  protected async approve(): Promise<void> {
    const request = this.request();
    if (!request || !this.inReview()) {
      return;
    }
    const confirmed = await this.modal.confirm({
      title: 'Approve onboarding request',
      message: `Do you want to approve the onboarding request of ${request.organization}?`,
      confirmLabel: 'Approve',
      warning: this.attributes().length === 0 ? ADMIN_TEXTS.noAttributesWarning : undefined,
    });
    if (confirmed) {
      await this.runAction(async () => firstValueFrom(this.api.requests().approve(request.id)), 'The onboarding request has been approved.');
    }
  }

  protected async reject(): Promise<void> {
    const request = this.request();
    if (!request || !this.inReview()) {
      return;
    }
    const ref = this.modal.open<string>(RejectDialogComponent);
    const cause = await firstValueFrom(ref.closed);
    if (typeof cause === 'string' && cause.trim() !== '') {
      await this.runAction(
        async () => firstValueFrom(this.api.requests().reject(request.id, { rejectionCause: cause })),
        'The onboarding request has been rejected.',
      );
    }
  }

  protected async requestRevision(): Promise<void> {
    const request = this.request();
    if (!request || !this.inReview()) {
      return;
    }
    const confirmed = await this.modal.confirm({
      title: 'Request revision',
      message: 'Do you want to request a revision of this onboarding request? The request goes back to the applicant, who can update it and submit it again.',
      confirmLabel: 'Request Revision',
    });
    if (confirmed) {
      await this.runAction(async () => firstValueFrom(this.api.requests().requestRevision(request.id)), 'A revision of the onboarding request has been requested.');
    }
  }

  /** SIMPL-8226, REG-009: the request moves to EVALUATING, the failed rules show as running, then the page polls a few times. */
  protected async retryFailedRules(): Promise<void> {
    const request = this.request();
    if (!request || !this.showRetry()) {
      return;
    }
    this.busy.set(true);
    this.actionError.set(null);
    this.feedback.set(null);
    try {
      await firstValueFrom(this.api.requests().evaluateFaultRules(request.id));
      this.request.set(markRetryStarted(request, this.evaluatingLabel()));
      this.feedback.set('The failed rules are being evaluated again.');
      this.schedulePoll(RETRY_POLL_COUNT);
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
    const message =
      this.status() === 'APPROVED' ? ADMIN_TEXTS.deleteApproved(request.organization) : ADMIN_TEXTS.deleteRejected(request.organization);
    const confirmed = await this.modal.confirm({ title: 'Delete onboarding request', message, confirmLabel: 'Delete', danger: true });
    if (!confirmed) {
      return;
    }
    this.busy.set(true);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.api.requests().deleteOnboardingRequest(request.id));
      await this.router.navigateByUrl(ADMIN_DETAIL_BASE);
    } catch (error: unknown) {
      this.actionError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected async requestDocument(): Promise<void> {
    const request = this.request();
    if (!request || !this.inReview()) {
      return;
    }
    const ref = this.modal.open<AdditionalDocumentResult, AdditionalDocumentData>(AdditionalDocumentDialogComponent, {
      mimeTypes: this.mimeTypes(),
    });
    const result = await firstValueFrom(ref.closed);
    if (!result) {
      return;
    }
    await this.runAction(
      async () =>
        firstValueFrom(
          this.api.requests().requestAdditionalDocument(request.id, { description: result.description, mimeType: { id: result.mimeTypeId } }),
        ),
      `The additional document has been requested. ${REQUEST_REVIEW_NOTE}`,
    );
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

  protected async openAddAttribute(): Promise<void> {
    const assigned = new Set(this.attributes());
    const available = this.catalogue().filter((a) => !assigned.has(a.code));
    const ref = this.modal.open<string[], AddAttributeData>(AddAttributeDialogComponent, { available });
    const codes = await firstValueFrom(ref.closed);
    if (codes && codes.length > 0) {
      this.attributes.update((current) => [...current, ...codes.filter((c) => !current.includes(c))]);
      this.attributesDirty.set(true);
      this.attributesFeedback.set(null);
    }
  }

  protected removeAttribute(code: string): void {
    this.attributes.update((current) => current.filter((c) => c !== code));
    this.attributesDirty.set(true);
    this.attributesFeedback.set(null);
  }

  protected async saveAttributes(): Promise<void> {
    const request = this.request();
    if (!request) {
      return;
    }
    this.busy.set(true);
    this.attributesError.set(null);
    try {
      await firstValueFrom(this.api.requests().updateOnboardingRequestIdentityAttributes(request.id, this.attributes().map((code) => ({ code }))));
      this.attributesDirty.set(false);
      this.attributesFeedback.set('The identity attributes have been saved.');
      await this.loadAttributes();
    } catch (error: unknown) {
      this.attributesError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  protected setTimeframe(value: unknown): void {
    const parsed = typeof value === 'number' ? value : Number(value);
    this.timeframe.set(value === '' || value === null || Number.isNaN(parsed) ? null : parsed);
  }

  protected async saveTimeframe(): Promise<void> {
    const request = this.request();
    const value = this.timeframe();
    if (!request || value === null || !this.timeframeValid()) {
      return;
    }
    this.busy.set(true);
    this.timeframeError.set(null);
    this.timeframeFeedback.set(null);
    try {
      const updated = await firstValueFrom(
        this.api.requests().updateOnboardingRequest(request.id, { expirationTimeframe: value, expirationTimeframeTimeUnit: this.timeframeUnit() }),
      );
      await this.applyOrReload(updated);
      this.timeframeFeedback.set('The expiration timeframe has been updated.');
    } catch (error: unknown) {
      this.timeframeError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  private async runAction(action: () => Promise<unknown>, successText: string): Promise<void> {
    this.busy.set(true);
    this.actionError.set(null);
    this.feedback.set(null);
    try {
      const updated = await action();
      await this.applyOrReload(updated);
      this.feedback.set(`${successText} Status: ${this.label()}.`);
    } catch (error: unknown) {
      this.actionError.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  private schedulePoll(remaining: number): void {
    clearTimeout(this.pollHandle);
    if (remaining <= 0) {
      return;
    }
    this.pollHandle = setTimeout(() => {
      void this.reload()
        .catch(() => undefined)
        .then(() => {
          if (this.status() === 'EVALUATING') {
            this.schedulePoll(remaining - 1);
          }
        });
    }, RETRY_POLL_INTERVAL_MS);
  }

  private async reload(): Promise<void> {
    const request = await firstValueFrom(this.api.requests().getOnboardingRequest(this.id()));
    this.request.set(request);
    this.timeframe.set(request.expirationTimeframe ?? null);
    this.timeframeUnit.set(request.expirationTimeframeTimeUnit ?? 'DAY');
  }

  private async applyOrReload(updated: unknown): Promise<void> {
    if (updated !== null && typeof updated === 'object' && 'id' in updated && 'status' in updated) {
      const request = updated as OnboardingRequestResponse;
      this.request.set(request);
      this.timeframe.set(request.expirationTimeframe ?? null);
      this.timeframeUnit.set(request.expirationTimeframeTimeUnit ?? 'DAY');
      return;
    }
    await this.reload();
  }

  private async loadAttributes(): Promise<void> {
    const request = this.request();
    if (!request) {
      return;
    }
    try {
      const list = await firstValueFrom(this.api.requests().getOnboardingRequestIdentityAttributes(request.id));
      this.attributes.set((list ?? []).map((a) => a.code));
      this.attributesError.set(null);
    } catch (error: unknown) {
      this.attributes.set((request.identityAttributes ?? []).map((a) => a.code));
      this.attributesError.set(parseProblem(error));
    }
  }

  private async loadCatalogue(): Promise<void> {
    try {
      this.catalogue.set(await this.catalogueService.load());
    } catch (error: unknown) {
      this.catalogueError.set(parseProblem(error));
    }
  }

  private async loadMimeTypes(): Promise<void> {
    try {
      const page = await firstValueFrom(this.api.mimeTypes().getAllMimeTypes(0, 1000));
      this.mimeTypes.set(page?.content ?? []);
    } catch {
      this.mimeTypes.set([]);
    }
  }

  private async loadStatusLabels(): Promise<void> {
    try {
      const statuses = await firstValueFrom(this.api.statuses().getStatus());
      const evaluating = (statuses ?? []).find((s) => s.value === 'EVALUATING')?.label;
      if (evaluating) {
        this.evaluatingLabel.set(evaluating);
      }
    } catch {
      // The fixed label (D28) stays.
    }
  }

  private setDocumentError(documentId: string, error: ParsedProblem | null): void {
    this.documentErrors.update((all) => {
      const next = { ...all };
      if (error) {
        next[documentId] = error;
      } else {
        delete next[documentId];
      }
      return next;
    });
  }
}
