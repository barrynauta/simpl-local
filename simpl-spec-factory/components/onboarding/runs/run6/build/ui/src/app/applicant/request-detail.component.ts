import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { APP_CONFIG } from '../core/config';
import {
  allMandatoryDocumentsUploaded,
  base64ToBlob,
  documentDescription,
  documentHasContent,
  DocumentLike,
  documentMime,
  documentName,
  EXECUTION_STATUS_LABELS,
  expirationDate,
  fileToBase64,
  hasMissingRequestedDocuments,
  isEidasDocument,
  isMandatory,
  isRequestedDocument,
  participantTypeLabel,
  RequestLike,
  saveBlob,
  statusValue,
} from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { EidasAttributesDialogComponent, EidasAttributeValue } from '../shared/eidas-attributes-dialog.component';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { ModalComponent } from '../shared/modal.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { CredentialsPanelComponent } from './credentials-panel.component';

export const NO_PERMISSION_TEXT = 'You do not have the permissions to see this page.';
export const UPLOAD_ERROR_TEXT = 'Error uploading file, try again';
export const UPLOAD_AFTER_REVIEW_TEXT = 'You will be able to upload this document only after the review has completed.';
export const EIDAS_ONLY_TEXT = 'Only users authenticated via eIDAS can upload this document.';
export const EIDAS_DISABLED_TEXT = 'The eIDAS login feature is disabled.';

export function deleteConfirmText(org: string): string {
  return `You are about to delete this onboarding request for the organisation ${org}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?`;
}

interface DocState {
  busy?: boolean;
  error?: UiError | null;
  message?: string;
}

interface CommentLike {
  id?: string;
  author?: string;
  content?: string;
  creationTimestamp?: string;
}

/** The applicant's onboarding request summary page (SIMPL-4637 and the stories it gathers). */
@Component({
  selector: 'app-request-detail',
  imports: [
    FormsModule,
    RouterLink,
    DatePipe,
    ErrorAlertComponent,
    MessageComponent,
    ModalComponent,
    StatusBadgeComponent,
    EidasAttributesDialogComponent,
    CredentialsPanelComponent,
    ...EUI_BUTTON,
    ...EUI_TEXTAREA,
  ],
  template: `
    <section class="app-page" aria-labelledby="detail-title">
      <p><a routerLink="/onboarding/application/onboarding-requests">Back to my onboarding requests</a></p>
      @if (notAllowed()) {
        <h1 id="detail-title">Onboarding request</h1>
        <div class="app-alert app-alert--error" role="alert"><p class="app-alert__message">{{ noPermissionText }}</p></div>
      } @else {
        @if (!req() && !loadError()) {
          <h1 id="detail-title">Onboarding request</h1>
          <p>Loading the onboarding request...</p>
        }
        @if (!req() && loadError()) {
          <h1 id="detail-title">Onboarding request</h1>
          <app-error-alert [error]="loadError()" />
        }
        @if (req(); as r) {
          <div class="app-page__header">
            <h1 id="detail-title">Onboarding request: {{ r['organization'] }}</h1>
            <app-status-badge [status]="r.status" [additionalDocuments]="missingDocs()" />
          </div>
          <app-message [text]="message()" />
          <app-error-alert [error]="actionError()" />

          <div class="app-actions">
            <button euiButton euiPrimary type="button" [disabled]="!canSubmit() || busy()" (click)="confirmSubmit.set(true)">Submit</button>
            <button euiButton euiDanger type="button" [disabled]="!canDelete() || busy()" (click)="confirmDelete.set(true)">Delete</button>
            <button euiButton euiSecondary euiOutline type="button" [disabled]="busy()" (click)="reload()">Refresh</button>
          </div>
          @if (status() === 'IN_PROGRESS' && !allUploaded()) {
            <p class="app-hint">All mandatory documents must be uploaded before the request can be submitted.</p>
          }

          <section class="app-card" aria-labelledby="summary-title">
            <h2 id="summary-title">Summary</h2>
            <dl class="app-dl">
              <dt>Organisation name</dt><dd>{{ r['organization'] }}</dd>
              <dt>Organisation contact email</dt><dd data-testid="contact-email">{{ r['contactEmail'] }}</dd>
              <dt>Participant type</dt><dd>{{ ptLabel() }}</dd>
              <dt>Status</dt><dd><app-status-badge [status]="r.status" /></dd>
              <dt>Request date</dt><dd>{{ $any(r['creationTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</dd>
              <dt>Last update date</dt><dd>{{ $any(r['updateTimestamp'] ?? r.lastStatusUpdateTimestamp) | date: 'dd/MM/yyyy HH:mm' }}</dd>
              @if (expiry(); as ex) {
                <dt>Expiration date</dt><dd data-testid="expiration-date">{{ ex | date: 'dd/MM/yyyy HH:mm' }}</dd>
              }
              @if (status() === 'APPROVED') {
                <dt>Approval date</dt><dd>{{ r.lastStatusUpdateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</dd>
              }
            </dl>
            @if (expiry()) {
              <p class="app-hint">Submit the request to the governance authority before the expiration date to start the review.</p>
            }
          </section>

          @if (status() === 'REJECTED') {
            <section class="app-card app-card--danger" aria-labelledby="rejection-title">
              <h2 id="rejection-title">Rejection cause</h2>
              <p class="app-pre" data-testid="rejection-cause">{{ r['rejectionCause'] }}</p>
              <p>Rejected on {{ r.lastStatusUpdateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</p>
            </section>
          }

          @if (instructions()) {
            <section class="app-card" aria-labelledby="instructions-title">
              <h2 id="instructions-title">Application instructions</h2>
              <p class="app-pre">{{ instructions() }}</p>
            </section>
          }

          @if (status() === 'APPROVED') {
            <app-credentials-panel [requestId]="id()" [participantId]="$any(r['participantId'])"
              [credentialId]="$any(r['credentialId'])" (credentialLinked)="onCredentialLinked($event)" />
          }

          <section class="app-card" aria-labelledby="documents-title">
            <h2 id="documents-title">Documents</h2>
            @if (documents().length === 0) {
              <p>No documents are required for this onboarding request.</p>
            }
            <ul class="app-doc-list">
              @for (d of documents(); track d.id) {
                <li class="app-doc" [attr.data-document-id]="d.id">
                  <h3 class="app-doc__name">
                    {{ name(d) }}
                    @if (mandatory(d)) { <span class="app-required-text">(mandatory)</span> }
                    @if (requested(d)) { <span class="app-tag">Requested by the governance authority</span> }
                  </h3>
                  @if (description(d)) { <p>{{ description(d) }}</p> }
                  <p class="app-doc__meta">
                    @if (eidas(d)) { Type: eIDAS document } @else { Expected MIME type: {{ mime(d) || 'any' }} }
                  </p>
                  @if (hasContent(d)) {
                    <p class="app-doc__status">Uploaded: {{ d.filename }} on {{ d.updateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</p>
                  } @else {
                    <p class="app-doc__status">Not uploaded</p>
                  }
                  @if (requested(d) && !hasContent(d) && status() === 'IN_REVIEW') {
                    <p class="app-alert app-alert--info" role="note">{{ uploadAfterReviewText }}</p>
                  }

                  @if (eidas(d)) {
                    @if (!eidasEnabled) {
                      <p class="app-note">{{ eidasDisabledText }}</p>
                    } @else if (!eidasUser) {
                      <p class="app-note">{{ eidasOnlyText }}</p>
                    }
                    <div class="app-actions">
                      <button euiButton euiPrimary type="button" [disabled]="!canRetrieveEidas() || docState(d).busy"
                        (click)="retrieveEidas(d)">Retrieve My eIDAS Data</button>
                      @if (hasContent(d)) {
                        <button euiButton euiSecondary type="button" (click)="viewEidas(d)">View My eIDAS Data</button>
                      }
                    </div>
                  } @else {
                    <div class="app-actions">
                      <label class="app-file" [for]="'upload-' + d.id">
                        <span>Upload {{ name(d) }}</span>
                        <input type="file" [id]="'upload-' + d.id" [attr.accept]="mime(d) || null"
                          [disabled]="!canEdit() || docState(d).busy" (change)="upload(d, $event)" />
                      </label>
                      @if (hasContent(d)) {
                        <button euiButton euiSecondary type="button" (click)="download(d)"
                          [attr.aria-label]="'Download ' + name(d)">Download</button>
                        <button euiButton euiDanger euiOutline type="button" [disabled]="!canEdit() || docState(d).busy"
                          (click)="removeContent(d)" [attr.aria-label]="'Delete file of ' + name(d)">Delete file</button>
                      }
                    </div>
                  }
                  <app-message [text]="docState(d).message ?? ''" />
                  <app-error-alert [error]="docState(d).error ?? null" [prefix]="eidas(d) ? '' : uploadErrorText" />

                  @if ((d.ruleExecutions ?? []).length > 0) {
                    <table class="app-table app-table--compact">
                      <caption>Validation rules of {{ name(d) }}</caption>
                      <thead><tr><th scope="col">Rule</th><th scope="col">Result</th><th scope="col">Remarks</th></tr></thead>
                      <tbody>
                        @for (e of d.ruleExecutions; track $index) {
                          <tr>
                            <td>{{ e.name }}</td>
                            <td [attr.data-execution-status]="e.status">{{ execLabel(e.status) }}</td>
                            <td>
                              @for (rm of e.remarks ?? []; track $index) { <span class="app-remark">{{ rm.message }}</span> }
                            </td>
                          </tr>
                        }
                      </tbody>
                    </table>
                  }
                </li>
              }
            </ul>
          </section>

          <section class="app-card app-comments-section">
            <h2 id="comments-title">Comments</h2>
            <form (ngSubmit)="addComment()">
              <div class="app-field">
                <label for="comment-text">Comment</label>
                <textarea euiTextArea id="comment-text" name="comment" rows="3" maxlength="5000" [disabled]="!canEdit()"
                  [(ngModel)]="commentText"></textarea>
              </div>
              <button euiButton euiPrimary type="submit" [disabled]="!canEdit() || !commentText.trim() || busy()">Send comment</button>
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
      }

      <app-modal [open]="confirmSubmit()" heading="Submit the onboarding request" (closed)="confirmSubmit.set(false)">
        <p>Do you want to submit this onboarding request to the governance authority for review?</p>
        <button modal-actions euiButton euiPrimary type="button" (click)="submit()">Confirm</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmSubmit.set(false)">Cancel</button>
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
export class RequestDetailComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  readonly id = input.required<string>();

  get noPermissionText() {

    return NO_PERMISSION_TEXT;

  }
  get uploadErrorText() {
    return UPLOAD_ERROR_TEXT;
  }
  get uploadAfterReviewText() {
    return UPLOAD_AFTER_REVIEW_TEXT;
  }
  get eidasOnlyText() {
    return EIDAS_ONLY_TEXT;
  }
  get eidasDisabledText() {
    return EIDAS_DISABLED_TEXT;
  }
  readonly eidasEnabled = inject(APP_CONFIG).eidasEnabled;
  readonly eidasUser = this.auth.isEidasUser();

  readonly req = signal<RequestLike | null>(null);
  readonly loadError = signal<UiError | null>(null);
  readonly notAllowed = signal(false);
  readonly busy = signal(false);
  readonly message = signal<string>((history.state?.message as string) ?? '');
  readonly actionError = signal<UiError | null>(null);
  readonly commentError = signal<UiError | null>(null);
  readonly confirmSubmit = signal(false);
  readonly confirmDelete = signal(false);
  readonly docStates = signal<Record<string, DocState>>({});
  readonly eidasOpen = signal(false);
  readonly eidasLoading = signal(false);
  readonly eidasError = signal<UiError | null>(null);
  readonly eidasAttributes = signal<EidasAttributeValue[]>([]);
  commentText = '';

  readonly status = computed(() => statusValue(this.req()));
  readonly documents = computed(() => this.req()?.documents ?? []);
  readonly missingDocs = computed(() => hasMissingRequestedDocuments(this.req()));
  readonly allUploaded = computed(() => allMandatoryDocumentsUploaded(this.req()));
  readonly canEdit = computed(() => this.status() === 'IN_PROGRESS');
  readonly canSubmit = computed(() => this.status() === 'IN_PROGRESS' && this.allUploaded());
  readonly canDelete = computed(() => ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW'].includes(this.status()));
  readonly canRetrieveEidas = computed(() => this.eidasEnabled && this.eidasUser && this.canEdit());
  readonly expiry = computed(() => expirationDate(this.req()));
  readonly ptLabel = computed(() =>
    participantTypeLabel(this.req()?.['participantType'] as { label?: string; value?: string }),
  );
  readonly instructions = computed(
    () => (this.req()?.['onboardingTemplate'] as { applicationInstructions?: string } | undefined)?.applicationInstructions ?? '',
  );
  readonly deleteText = computed(() => deleteConfirmText(String(this.req()?.['organization'] ?? '')));
  readonly comments = computed(() =>
    [...((this.req()?.['comments'] as CommentLike[] | undefined) ?? [])].sort((a, b) =>
      (b.creationTimestamp ?? '').localeCompare(a.creationTimestamp ?? ''),
    ),
  );

  ngOnInit(): void {
    void this.reload();
  }

  async reload(): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.applicant.requests.getOnboardingRequest(this.id()));
      this.req.set(r as unknown as RequestLike);
      this.loadError.set(null);
    } catch (e) {
      const err = toUiError(e);
      if (err.status === 404 || err.status === 403) {
        this.notAllowed.set(true);
      } else {
        this.loadError.set(err);
      }
    }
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

  docState(d: DocumentLike): DocState {
    return this.docStates()[d.id ?? ''] ?? {};
  }

  private setDoc(d: DocumentLike, s: DocState): void {
    this.docStates.update((all) => ({ ...all, [d.id ?? '']: s }));
  }

  async upload(d: DocumentLike, ev: Event): Promise<void> {
    const inputEl = ev.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    if (!file || !d.id) {
      return;
    }
    this.setDoc(d, { busy: true });
    try {
      const content = await fileToBase64(file);
      const res = await firstValueFrom(
        this.api.applicant.requests.uploadDocument(this.id(), { id: d.id, filename: file.name, content } as never),
      );
      if (res && (res as { id?: string }).id) {
        this.req.set(res as unknown as RequestLike);
      } else {
        await this.reload();
      }
      this.setDoc(d, { message: `The file ${file.name} has been uploaded.` });
    } catch (e) {
      this.setDoc(d, { error: toUiError(e) });
    } finally {
      inputEl.value = '';
    }
  }

  async removeContent(d: DocumentLike): Promise<void> {
    if (!d.id) {
      return;
    }
    this.setDoc(d, { busy: true });
    try {
      await firstValueFrom(this.api.applicant.requests.deleteDocument(this.id(), d.id));
      await this.reload();
      this.setDoc(d, { message: 'The file has been deleted.' });
    } catch (e) {
      this.setDoc(d, { error: toUiError(e) });
    }
  }

  async download(d: DocumentLike): Promise<void> {
    if (!d.id) {
      return;
    }
    try {
      const doc = (await firstValueFrom(
        this.api.applicant.requests.getDocument(this.id(), d.id),
      )) as unknown as DocumentLike & { content?: string };
      saveBlob(base64ToBlob(doc.content ?? '', documentMime(doc) || documentMime(d)), doc.filename || d.filename || 'document');
      this.setDoc(d, {});
    } catch (e) {
      this.setDoc(d, { error: toUiError(e) });
    }
  }

  async retrieveEidas(d: DocumentLike): Promise<void> {
    if (!d.id) {
      return;
    }
    this.setDoc(d, { busy: true });
    try {
      await firstValueFrom(this.api.applicant.requests.fetchEidasAttributes(this.id(), d.id));
      await this.reload();
      this.setDoc(d, { message: 'Your eIDAS data has been retrieved.' });
    } catch (e) {
      this.setDoc(d, { error: toUiError(e) });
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
      const attrs = await firstValueFrom(this.api.applicant.requests.getEidasDocumentAttributes(this.id(), d.id));
      this.eidasAttributes.set((attrs ?? []) as EidasAttributeValue[]);
    } catch (e) {
      this.eidasError.set(toUiError(e));
    } finally {
      this.eidasLoading.set(false);
    }
  }

  async submit(): Promise<void> {
    this.confirmSubmit.set(false);
    this.busy.set(true);
    this.actionError.set(null);
    this.message.set('');
    try {
      const r = await firstValueFrom(this.api.applicant.requests.submit(this.id()));
      if (r && (r as { id?: string }).id) {
        this.req.set(r as unknown as RequestLike);
      } else {
        await this.reload();
      }
      this.message.set('The onboarding request has been submitted for review.');
    } catch (e) {
      this.actionError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  async remove(): Promise<void> {
    this.confirmDelete.set(false);
    this.busy.set(true);
    this.actionError.set(null);
    try {
      await firstValueFrom(this.api.applicant.requests.deleteOnboardingRequest(this.id()));
      await this.router.navigate(['/onboarding/application/onboarding-requests'], {
        state: { message: 'The onboarding request has been deleted.' },
      });
    } catch (e) {
      this.actionError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  async addComment(): Promise<void> {
    const content = this.commentText.trim();
    if (!content) {
      return;
    }
    this.busy.set(true);
    this.commentError.set(null);
    try {
      const r = await firstValueFrom(this.api.applicant.requests.addComment(this.id(), { content }));
      if (r && (r as { id?: string }).id) {
        this.req.set(r as unknown as RequestLike);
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

  onCredentialLinked(credentialId: string): void {
    this.req.update((r) => (r ? { ...r, credentialId } : r));
  }
}
