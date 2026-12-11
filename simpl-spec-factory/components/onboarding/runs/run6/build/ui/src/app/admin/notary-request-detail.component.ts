import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import {
  base64ToBlob,
  documentDescription,
  documentHasContent,
  DocumentLike,
  documentMime,
  documentName,
  EXECUTION_STATUS_LABELS,
  hasFaultExecution,
  hasMissingRequestedDocuments,
  isEidasDocument,
  isMandatory,
  isRequestedDocument,
  participantTypeLabel,
  RequestLike,
  saveBlob,
  STATUS_LABELS,
  statusValue,
  TIME_UNIT_LABELS,
} from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { EidasAttributesDialogComponent, EidasAttributeValue } from '../shared/eidas-attributes-dialog.component';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { IdentityAttributesEditorComponent } from '../shared/identity-attributes-editor.component';
import { ModalComponent } from '../shared/modal.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { TabDef, tabId, tabPanelId, TabsComponent } from '../shared/tabs.component';

export const REQUEST_REVISION_HINT =
  'Make sure to click the "Request Revision" button to allow the applicant to upload this document.';
export const NOT_UPLOADED_HINT = 'The applicant has not uploaded the document yet.';
export const NO_ATTRIBUTES_WARNING = 'The participant will be onboarded without identity attributes.';

export function notaryDeleteText(status: string, org: string): string {
  if (status === 'REJECTED') {
    return `You are about to delete a rejected onboarding request for the organisation ${org}. Do you wish to proceed?`;
  }
  return `You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation ${org} will keep operating in the data space. Do you wish to proceed?`;
}

interface MimeOption {
  id: string;
  value: string;
  description?: string;
}

interface CommentLike {
  author?: string;
  content?: string;
  creationTimestamp?: string;
}

/** NOTARY detail page: review actions, documents, identity attributes, comments (D27). */
@Component({
  selector: 'app-notary-request-detail',
  imports: [
    FormsModule,
    RouterLink,
    DatePipe,
    ErrorAlertComponent,
    MessageComponent,
    ModalComponent,
    StatusBadgeComponent,
    TabsComponent,
    IdentityAttributesEditorComponent,
    EidasAttributesDialogComponent,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_SELECT,
    ...EUI_TEXTAREA,
  ],
  template: `
    <section class="app-page" aria-labelledby="notary-detail-title">
      <p><a routerLink="/onboarding/administration">Back to the onboarding requests</a></p>
      @if (!req()) {
        <h1 id="notary-detail-title">Onboarding request</h1>
        @if (loadError()) {
          <app-error-alert [error]="loadError()" />
        } @else {
          <p>Loading the onboarding request...</p>
        }
      }
      @if (req(); as r) {
        <div class="app-page__header">
          <h1 id="notary-detail-title">Onboarding request: {{ r['organization'] }}</h1>
          <app-status-badge [status]="r.status" [additionalDocuments]="missingDocs()" />
        </div>
        <app-message [text]="message()" />
        <app-error-alert [error]="actionError()" />

        <div class="app-actions" role="group" aria-label="Review actions">
          <button euiButton euiSuccess type="button" [disabled]="!inReview() || busy()" (click)="openApprove()">Approve</button>
          <button euiButton euiDanger type="button" [disabled]="!inReview() || busy()" (click)="openReject()">Reject</button>
          <button euiButton euiWarning type="button" [disabled]="!inReview() || busy()" (click)="confirmRevision.set(true)">Request Revision</button>
          @if (showRetry()) {
            <button euiButton euiSecondary type="button" [disabled]="busy()" (click)="retryFailedRules()">Retry Failed Rules</button>
          }
          <button euiButton euiSecondary type="button" [disabled]="!inReview() || busy()" (click)="openRequestDocument()">Request additional document</button>
          <button euiButton euiDanger euiOutline type="button" [disabled]="!canDelete() || busy()" (click)="confirmDelete.set(true)">Delete</button>
          <button euiButton euiSecondary euiOutline type="button" [disabled]="busy()" (click)="reload()">Refresh</button>
        </div>

        <section class="app-card" aria-labelledby="request-info-title">
          <h2 id="request-info-title">Request details</h2>
          <dl class="app-dl">
            <dt>Organisation name</dt><dd>{{ r['organization'] }}</dd>
            <dt>Requester email</dt><dd>{{ applicant()?.email }}</dd>
            <dt>Applicant</dt><dd>{{ applicantName() }}</dd>
            <dt>Organisation contact email</dt><dd data-testid="contact-email">{{ r['contactEmail'] }}</dd>
            <dt>Participant type</dt><dd>{{ ptLabel() }}</dd>
            <dt>Status</dt><dd><app-status-badge [status]="r.status" /></dd>
            <dt>Request date</dt><dd>{{ $any(r['creationTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</dd>
            <dt>Last update date</dt><dd>{{ $any(r['updateTimestamp'] ?? r.lastStatusUpdateTimestamp) | date: 'dd/MM/yyyy HH:mm' }}</dd>
            @if (r['credentialId']) {
              <dt>Credential id</dt><dd>{{ r['credentialId'] }}</dd>
            }
          </dl>
          @if (status() === 'REJECTED') {
            <h3>Rejection cause</h3>
            <p class="app-pre" data-testid="rejection-cause">{{ r['rejectionCause'] }}</p>
            <p>Rejected on {{ r.lastStatusUpdateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</p>
          }
          <form class="app-inline-form" (ngSubmit)="saveTimeframe()">
            <div class="app-field">
              <label for="exp-timeframe">Expiration timeframe</label>
              <input euiInputText id="exp-timeframe" name="timeframe" type="number" min="0" max="1000" [(ngModel)]="timeframe" />
            </div>
            <div class="app-field">
              <label for="exp-unit">Time unit</label>
              <select euiSelect ariaLabel="Time unit" id="exp-unit" name="unit" [(ngModel)]="timeUnit">
                @for (u of units; track u) { <option [ngValue]="u">{{ unitLabels[u] }}</option> }
              </select>
            </div>
            <button euiButton euiSecondary type="submit" [disabled]="busy()">Save expiration timeframe</button>
          </form>
        </section>

        <app-tabs [tabs]="tabs" prefix="request" label="Onboarding request sections" [(selected)]="tab" />

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('recap')" [attr.aria-labelledby]="tabIdOf('recap')"
          [hidden]="tab() !== 'recap'" tabindex="0">
          <h2>Recap</h2>
          <h3>Identity attributes</h3>
          @if (attributeCodes().length === 0) {
            <p>No identity attributes are assigned to this onboarding request.</p>
          } @else {
            <ul>
              @for (c of attributeCodes(); track c) { <li>{{ c }}</li> }
            </ul>
          }
          <h3>Documents</h3>
          <ul>
            @for (d of documents(); track d.id) {
              <li>{{ name(d) }}: {{ hasContent(d) ? 'uploaded (' + d.filename + ')' : 'not uploaded' }}</li>
            } @empty {
              <li>No documents.</li>
            }
          </ul>
        </div>

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('documents')" [attr.aria-labelledby]="tabIdOf('documents')"
          [hidden]="tab() !== 'documents'" tabindex="0">
          <h2>Documents</h2>
          <ul class="app-doc-list">
            @for (d of documents(); track d.id) {
              <li class="app-doc" [attr.data-document-id]="d.id">
                <h3 class="app-doc__name">
                  {{ name(d) }}
                  @if (mandatory(d)) { <span class="app-required-text">(mandatory)</span> }
                  @if (requested(d)) { <span class="app-tag">Additional document</span> }
                </h3>
                @if (description(d)) { <p>{{ description(d) }}</p> }
                <p class="app-doc__meta">@if (eidas(d)) { Type: eIDAS document } @else { MIME type: {{ mime(d) }} }</p>
                @if (hasContent(d)) {
                  <p>Uploaded: {{ d.filename }} on {{ d.updateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</p>
                  <div class="app-actions">
                    @if (eidas(d)) {
                      <button euiButton euiSecondary type="button" (click)="viewEidas(d)">View eIDAS Data</button>
                    } @else {
                      <button euiButton euiSecondary type="button" (click)="download(d)" [attr.aria-label]="'Download ' + name(d)">Download</button>
                    }
                  </div>
                } @else if (requested(d)) {
                  <p class="app-alert app-alert--info" role="note">{{ inReview() ? revisionHint : notUploadedHint }}</p>
                } @else {
                  <p>{{ notUploadedHint }}</p>
                }
                @if ((d.ruleExecutions ?? []).length > 0) {
                  <table class="app-table app-table--compact">
                    <caption>Validation rules of {{ name(d) }}</caption>
                    <thead><tr><th scope="col">Rule</th><th scope="col">Result</th><th scope="col">Remarks</th></tr></thead>
                    <tbody>
                      @for (e of d.ruleExecutions; track $index) {
                        <tr>
                          <td>{{ e.name }}</td>
                          <td [attr.data-execution-status]="e.status">{{ execLabel(e.status) }}</td>
                          <td>@for (rm of e.remarks ?? []; track $index) { <span class="app-remark">{{ rm.message }}</span> }</td>
                        </tr>
                      }
                    </tbody>
                  </table>
                }
              </li>
            } @empty {
              <li>No documents.</li>
            }
          </ul>
          <app-error-alert [error]="docError()" />
        </div>

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('attributes')" [attr.aria-labelledby]="tabIdOf('attributes')"
          [hidden]="tab() !== 'attributes'" tabindex="0">
          <h2>Identity Attributes</h2>
          <app-identity-attributes-editor mode="direct" [codes]="attributeCodes()" [editable]="!isFinal()"
            emptyText="No identity attributes are assigned to this onboarding request." [saveFn]="saveAttributes" />
        </div>

        <section class="app-card app-comments-section">
          <h2 id="comments-title">Comments</h2>
          <form (ngSubmit)="addComment()">
            <div class="app-field">
              <label for="comment-text">Comment</label>
              <textarea euiTextArea id="comment-text" name="comment" rows="3" maxlength="5000" [disabled]="!inReview()"
                [(ngModel)]="commentText"></textarea>
            </div>
            <button euiButton euiPrimary type="submit" [disabled]="!inReview() || !commentText.trim() || busy()">Send comment</button>
          </form>
          <app-error-alert [error]="commentError()" />
          <ul class="app-comments">
            @for (c of comments(); track $index) {
              <li class="app-comment">
                <p class="app-comment__meta"><span class="app-comment__author">{{ c.author }}</span> -
                  <time>{{ c.creationTimestamp | date: 'dd/MM/yyyy HH:mm:ss' }}</time></p>
                <p class="app-pre app-comment__content">{{ c.content }}</p>
              </li>
            } @empty {
              <li>No comments yet.</li>
            }
          </ul>
        </section>
      }

      <app-modal [open]="confirmApprove()" heading="Approve the onboarding request" (closed)="confirmApprove.set(false)">
        <p>Do you want to approve this onboarding request?</p>
        @if (attributeCodes().length === 0) {
          <p class="app-alert app-alert--warning" role="alert">{{ noAttributesWarning }}</p>
        }
        <button modal-actions euiButton euiSuccess type="button" (click)="approve()">Approve</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmApprove.set(false)">Cancel</button>
      </app-modal>

      <app-modal [open]="confirmReject()" heading="Reject the onboarding request" (closed)="confirmReject.set(false)">
        <div class="app-field">
          <label for="rejection-cause">Rejection cause</label>
          <textarea euiTextArea id="rejection-cause" name="rejectionCause" rows="4" maxlength="255" required aria-required="true"
            [(ngModel)]="rejectionCause"></textarea>
        </div>
        <button modal-actions euiButton euiDanger type="button" [disabled]="!rejectionCause.trim()" (click)="reject()">Reject</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmReject.set(false)">Cancel</button>
      </app-modal>

      <app-modal [open]="confirmRevision()" heading="Request a revision" (closed)="confirmRevision.set(false)">
        <p>Do you want to send the onboarding request back to the applicant for revision? Its status becomes IN PROGRESS.</p>
        <button modal-actions euiButton euiWarning type="button" (click)="requestRevision()">Request Revision</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmRevision.set(false)">Cancel</button>
      </app-modal>

      <app-modal [open]="docDialog()" heading="Request an additional document" (closed)="docDialog.set(false)">
        <p class="app-alert app-alert--info" role="note">{{ revisionHint }}</p>
        <div class="app-field">
          <label for="additional-description">Document description</label>
          <textarea euiTextArea id="additional-description" name="additionalDescription" rows="3" required aria-required="true"
            [(ngModel)]="additionalDescription"></textarea>
        </div>
        <div class="app-field">
          <label for="additional-mime">MIME type</label>
          <select euiSelect ariaLabel="MIME type" id="additional-mime" name="additionalMime" required aria-required="true" [(ngModel)]="additionalMimeId">
            <option [ngValue]="''" disabled>Select a MIME type</option>
            @for (m of mimeTypes(); track m.id) { <option [ngValue]="m.id">{{ m.value }}</option> }
          </select>
        </div>
        <app-error-alert [error]="mimeError()" prefix="The MIME types could not be loaded." />
        <button modal-actions euiButton euiPrimary type="button" [disabled]="!additionalDescription.trim() || !additionalMimeId"
          (click)="requestDocument()">Request document</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="docDialog.set(false)">Cancel</button>
      </app-modal>

      <app-modal [open]="confirmDelete()" heading="Delete the onboarding request" (closed)="confirmDelete.set(false)">
        <p>{{ deleteText() }}</p>
        <button modal-actions euiButton euiDanger type="button" (click)="remove()">Confirm</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmDelete.set(false)">Cancel</button>
      </app-modal>

      <app-eidas-attributes-dialog [open]="eidasOpen()" [loading]="eidasLoading()" [error]="eidasError()"
        [attributes]="eidasAttributes()" (closed)="eidasOpen.set(false)" />
    </section>
  `,
})
export class NotaryRequestDetailComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly id = input.required<string>();

  get revisionHint() {

    return REQUEST_REVISION_HINT;

  }
  get notUploadedHint() {
    return NOT_UPLOADED_HINT;
  }
  get noAttributesWarning() {
    return NO_ATTRIBUTES_WARNING;
  }
  readonly units = ['HOUR', 'DAY', 'YEAR'];
  get unitLabels() {
    return TIME_UNIT_LABELS;
  }
  readonly tabs: TabDef[] = [
    { id: 'recap', label: 'Recap' },
    { id: 'documents', label: 'Documents' },
    { id: 'attributes', label: 'Identity Attributes' },
  ];
  readonly tab = signal('recap');

  readonly req = signal<RequestLike | null>(null);
  readonly loadError = signal<UiError | null>(null);
  readonly busy = signal(false);
  readonly message = signal('');
  readonly actionError = signal<UiError | null>(null);
  readonly commentError = signal<UiError | null>(null);
  readonly docError = signal<UiError | null>(null);
  readonly confirmApprove = signal(false);
  readonly confirmReject = signal(false);
  readonly confirmRevision = signal(false);
  readonly confirmDelete = signal(false);
  readonly docDialog = signal(false);
  readonly mimeTypes = signal<MimeOption[]>([]);
  readonly mimeError = signal<UiError | null>(null);
  readonly attributeCodes = signal<string[]>([]);
  readonly eidasOpen = signal(false);
  readonly eidasLoading = signal(false);
  readonly eidasError = signal<UiError | null>(null);
  readonly eidasAttributes = signal<EidasAttributeValue[]>([]);
  private statusLabels: Record<string, string> = {};
  commentText = '';
  rejectionCause = '';
  additionalDescription = '';
  additionalMimeId = '';
  timeframe: number | null = null;
  timeUnit = 'DAY';

  readonly status = computed(() => statusValue(this.req()));
  readonly inReview = computed(() => this.status() === 'IN_REVIEW');
  readonly isFinal = computed(() => ['APPROVED', 'REJECTED'].includes(this.status()));
  readonly canDelete = computed(() => this.isFinal());
  readonly showRetry = computed(() => this.inReview() && hasFaultExecution(this.req()));
  readonly documents = computed(() => this.req()?.documents ?? []);
  readonly missingDocs = computed(() => hasMissingRequestedDocuments(this.req()));
  readonly applicant = computed(
    () => this.req()?.['applicant'] as { username?: string; firstName?: string; lastName?: string; email?: string } | undefined,
  );
  readonly applicantName = computed(() => {
    const a = this.applicant();
    if (!a) {
      return '';
    }
    const full = [a.firstName, a.lastName].filter(Boolean).join(' ');
    return full ? `${full} (${a.username ?? ''})` : (a.username ?? '');
  });
  readonly ptLabel = computed(() =>
    participantTypeLabel(this.req()?.['participantType'] as { label?: string; value?: string }),
  );
  readonly deleteText = computed(() => notaryDeleteText(this.status(), String(this.req()?.['organization'] ?? '')));
  readonly comments = computed(() =>
    [...((this.req()?.['comments'] as CommentLike[] | undefined) ?? [])].sort((a, b) =>
      (b.creationTimestamp ?? '').localeCompare(a.creationTimestamp ?? ''),
    ),
  );

  readonly saveAttributes = async (codes: string[]): Promise<void> => {
    await firstValueFrom(
      this.api.management.requests.updateOnboardingRequestIdentityAttributes(this.id(), codes.map((code) => ({ code }))),
    );
    this.attributeCodes.set(codes);
  };

  ngOnInit(): void {
    void this.loadStatusLabels();
    void this.reload();
  }

  tabIdOf(id: string): string {
    return tabId('request', id);
  }

  panelId(id: string): string {
    return tabPanelId('request', id);
  }

  name = documentName;
  description = documentDescription;
  mime = documentMime;
  mandatory = isMandatory;
  requested = isRequestedDocument;
  hasContent = documentHasContent;
  eidas = isEidasDocument;

  execLabel(s?: string): string {
    return EXECUTION_STATUS_LABELS[s ?? ''] ?? s ?? '';
  }

  private async loadStatusLabels(): Promise<void> {
    try {
      const list = (await firstValueFrom(this.api.management.statuses.getStatus())) as
        | { value?: string; label?: string }[]
        | null;
      for (const s of list ?? []) {
        if (s.value && s.label) {
          this.statusLabels[s.value] = s.label;
        }
      }
    } catch {
      // Fixed labels stay.
    }
  }

  private setRequest(r: RequestLike): void {
    this.req.set(r);
    const codes = ((r['identityAttributes'] as { code?: string }[] | undefined) ?? [])
      .map((a) => a.code ?? '')
      .filter(Boolean);
    this.attributeCodes.set(codes);
    this.timeframe = typeof r.expirationTimeframe === 'number' ? r.expirationTimeframe : null;
    this.timeUnit = r.expirationTimeframeTimeUnit ?? 'DAY';
  }

  async reload(): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.management.requests.getOnboardingRequest(this.id()));
      this.setRequest(r as unknown as RequestLike);
      this.loadError.set(null);
    } catch (e) {
      this.loadError.set(toUiError(e));
    }
  }

  private async act(fn: () => Promise<unknown>, success: string): Promise<boolean> {
    this.busy.set(true);
    this.actionError.set(null);
    this.message.set('');
    try {
      const res = await fn();
      if (res && typeof res === 'object' && (res as { id?: string }).id) {
        this.setRequest(res as RequestLike);
      } else {
        await this.reload();
      }
      this.message.set(success);
      return true;
    } catch (e) {
      this.actionError.set(toUiError(e));
      return false;
    } finally {
      this.busy.set(false);
    }
  }

  openApprove(): void {
    this.confirmApprove.set(true);
  }

  async approve(): Promise<void> {
    this.confirmApprove.set(false);
    await this.act(
      () => firstValueFrom(this.api.management.requests.approve(this.id())),
      'The onboarding request has been approved.',
    );
  }

  openReject(): void {
    this.rejectionCause = '';
    this.confirmReject.set(true);
  }

  async reject(): Promise<void> {
    const cause = this.rejectionCause.trim();
    if (!cause) {
      return;
    }
    this.confirmReject.set(false);
    await this.act(
      () => firstValueFrom(this.api.management.requests.reject(this.id(), { rejectionCause: cause })),
      'The onboarding request has been rejected.',
    );
  }

  async requestRevision(): Promise<void> {
    this.confirmRevision.set(false);
    await this.act(
      () => firstValueFrom(this.api.management.requests.requestRevision(this.id())),
      'A revision of the onboarding request has been requested. Its status is now IN PROGRESS.',
    );
  }

  /**
   * REG-009: after the 204 the request is shown as EVALUATING with the failed rules running at once,
   * without waiting for the evaluation (use Refresh to see its outcome).
   */
  async retryFailedRules(): Promise<void> {
    this.busy.set(true);
    this.actionError.set(null);
    this.message.set('');
    try {
      await firstValueFrom(this.api.management.requests.evaluateFaultRules(this.id()));
      this.req.update((r) => {
        if (!r) {
          return r;
        }
        return {
          ...r,
          status: { ...(r.status ?? {}), value: 'EVALUATING', label: this.statusLabels['EVALUATING'] ?? 'EVALUATING' },
          documents: (r.documents ?? []).map((d) => ({
            ...d,
            ruleExecutions: (d.ruleExecutions ?? []).map((e) =>
              e.status === 'FAULT' ? { ...e, status: 'IN_PROGRESS' } : e,
            ),
          })),
        };
      });
      this.message.set('The failed rules are running again. The request is being evaluated.');
    } catch (e) {
      this.actionError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  async openRequestDocument(): Promise<void> {
    this.additionalDescription = '';
    this.additionalMimeId = '';
    this.docDialog.set(true);
    if (this.mimeTypes().length === 0) {
      try {
        const res = await firstValueFrom(this.api.management.mimeTypes.getAllMimeTypes(0, 100));
        this.mimeTypes.set(((res?.content ?? []) as MimeOption[]).filter((m) => !!m.id));
        this.mimeError.set(null);
      } catch (e) {
        this.mimeError.set(toUiError(e));
      }
    }
  }

  async requestDocument(): Promise<void> {
    const description = this.additionalDescription.trim();
    const mimeId = this.additionalMimeId;
    if (!description || !mimeId) {
      return;
    }
    this.docDialog.set(false);
    const ok = await this.act(
      () =>
        firstValueFrom(
          this.api.management.requests.requestAdditionalDocument(this.id(), {
            description,
            mimeType: { id: mimeId },
          } as never),
        ),
      'The additional document has been requested. ' + REQUEST_REVISION_HINT,
    );
    if (ok) {
      this.tab.set('documents');
    }
  }

  async saveTimeframe(): Promise<void> {
    if (this.timeframe === null || this.timeframe === undefined || `${this.timeframe}` === '') {
      return;
    }
    await this.act(
      () =>
        firstValueFrom(
          this.api.management.requests.updateOnboardingRequest(this.id(), {
            expirationTimeframe: Number(this.timeframe),
            expirationTimeframeTimeUnit: this.timeUnit as never,
          }),
        ),
      'The expiration timeframe has been saved.',
    );
  }

  async addComment(): Promise<void> {
    const content = this.commentText.trim();
    if (!content) {
      return;
    }
    this.busy.set(true);
    this.commentError.set(null);
    try {
      const r = await firstValueFrom(this.api.management.requests.addComment(this.id(), { content }));
      if (r && (r as { id?: string }).id) {
        this.setRequest(r as unknown as RequestLike);
      } else {
        await this.reload();
      }
      this.commentText = '';
    } catch (e) {
      this.commentError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  async download(d: DocumentLike): Promise<void> {
    if (!d.id) {
      return;
    }
    this.docError.set(null);
    try {
      const doc = (await firstValueFrom(
        this.api.management.requests.getDocument(this.id(), d.id),
      )) as unknown as DocumentLike & { content?: string };
      saveBlob(base64ToBlob(doc.content ?? '', documentMime(doc) || documentMime(d)), doc.filename || d.filename || 'document');
    } catch (e) {
      this.docError.set(toUiError(e));
    }
  }

  async viewEidas(d: DocumentLike): Promise<void> {
    if (!d.id) {
      return;
    }
    this.eidasOpen.set(true);
    this.eidasLoading.set(true);
    this.eidasError.set(null);
    this.eidasAttributes.set([]);
    try {
      const attrs = await firstValueFrom(this.api.management.requests.getEidasDocumentAttributes(this.id(), d.id));
      this.eidasAttributes.set((attrs ?? []) as EidasAttributeValue[]);
    } catch (e) {
      this.eidasError.set(toUiError(e));
    } finally {
      this.eidasLoading.set(false);
    }
  }

  async remove(): Promise<void> {
    this.confirmDelete.set(false);
    this.busy.set(true);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.api.management.requests.deleteOnboardingRequest(this.id()));
      await this.router.navigate(['/onboarding/administration'], {
        state: { message: 'The onboarding request has been deleted.' },
      });
    } catch (e) {
      this.actionError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }
}
