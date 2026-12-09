import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import {
  IdentityAttribute,
  MimeTypeResponse,
  MimeTypesService,
  OnboardingRequestResponse,
  OnboardingRequestsManagementService,
} from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { RUNTIME_CONFIG } from '../../core/runtime-config';
import { toProblem } from '../../core/problem';
import { NOTARY_LIST, hasFaultExecutions } from '../../core/domain';
import { RequestSummaryComponent } from '../../shared/request-summary';
import { DocumentsPanelComponent, NOTARY_REVISION_TEXT } from '../../shared/documents-panel';
import { CommentsPanelComponent } from '../../shared/comments-panel';
import { ModalComponent } from '../../shared/modal';
import { ACCESS_DENIED_TEXT, ACCESS_DENIED_TITLE } from '../public/access-denied';

export const NO_ATTRIBUTES_WARNING = 'The participant will be onboarded without identity attributes.';

export function notaryDeleteMessage(status: string | undefined, organization: string | undefined): string {
  if (status === 'APPROVED') {
    return `You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation ${organization ?? ''} will keep operating in the data space. Do you wish to proceed?`;
  }
  return `You are about to delete a rejected onboarding request for the organisation ${organization ?? ''}. Do you wish to proceed?`;
}

type Tab = 'recap' | 'documents' | 'attributes' | 'comments';
type Confirm = 'approve' | 'reject' | 'revision' | 'delete' | 'additional' | 'addAttribute' | null;

/**
 * NOTARY request detail (SIMPL-277, 278, 4649, 4652, 4655, 4697, 6283, 8226, 8228, 13256, 21599,
 * 24268, 31016, 31019; D7, D10, D13, D17).
 */
@Component({
  selector: 'app-notary-request-detail',
  imports: [
    FormsModule,
    RouterLink,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_SELECT,
    ...EUI_TEXTAREA,
    RequestSummaryComponent,
    DocumentsPanelComponent,
    CommentsPanelComponent,
    ModalComponent,
  ],
  template: `
    @if (denied()) {
      <section class="page-card" data-testid="access-denied">
        <h1>{{ deniedTitle }}</h1>
        <p>{{ deniedText }}</p>
        <a [routerLink]="listPath">Back to the onboarding requests</a>
      </section>
    } @else if (request(); as r) {
      <section class="page-card">
        <div class="toolbar"><a [routerLink]="listPath">&larr; Onboarding requests</a></div>
        <h1>Onboarding request: {{ r.organization }}</h1>
        <div class="toolbar" data-testid="notary-actions">
          <button euiButton euiPrimary type="button" [disabled]="!inReview() || busy()" (click)="confirm.set('approve')" data-testid="approve">Approve</button>
          <button euiButton euiDanger type="button" [disabled]="!inReview() || busy()" (click)="openReject()" data-testid="reject">Reject</button>
          <button euiButton euiSecondary type="button" [disabled]="!inReview() || busy()" (click)="confirm.set('revision')" data-testid="request-revision">Request Revision</button>
          <button euiButton euiSecondary type="button" [disabled]="!inReview() || busy()" (click)="openAdditional()" data-testid="request-document">Request additional document</button>
          <button euiButton euiDanger euiOutline type="button" [disabled]="!canDelete() || busy()" (click)="confirm.set('delete')" data-testid="delete-request">Delete</button>
        </div>
      </section>

      <nav class="tabs" role="tablist">
        @for (t of tabs; track t.id) {
          <button type="button" role="tab" [attr.aria-selected]="tab() === t.id" (click)="tab.set(t.id)" [attr.data-testid]="'tab-' + t.id">{{ t.label }}</button>
        }
      </nav>

      @switch (tab()) {
        @case ('recap') {
          <section class="page-card">
            <app-request-summary [request]="r" mode="notary" />
            <h2>Identity attributes</h2>
            @if (attributes().length === 0) {
              <p class="empty">No identity attributes are selected.</p>
            } @else {
              <ul data-testid="recap-attributes">
                @for (a of attributes(); track a.code) {
                  <li>{{ a.code }}</li>
                }
              </ul>
            }
          </section>
        }
        @case ('documents') {
          <section class="page-card">
            @if (showRetry()) {
              <div class="toolbar">
                <button euiButton euiWarning type="button" [disabled]="busy()" (click)="retry()" data-testid="retry-failed-rules">Retry Failed Rules</button>
              </div>
            }
            <app-documents-panel [request]="r" mode="notary" [eidasEnabled]="eidasEnabled" (changed)="reload()" />
          </section>
        }
        @case ('attributes') {
          <section class="page-card" data-testid="attributes-section">
            <h2>Identity attributes</h2>
            @if (draft().length === 0) {
              <p class="empty">No identity attributes are selected.</p>
            }
            <ul class="attr-list">
              @for (a of draft(); track a.code) {
                <li data-testid="attribute-item">
                  <span>{{ a.code }}</span>
                  @if (canEditAttributes()) {
                    <button type="button" class="link-danger" (click)="removeAttribute(a.code)" [attr.aria-label]="'Remove ' + a.code" data-testid="attribute-remove">&#128465;</button>
                  }
                </li>
              }
            </ul>
            @if (canEditAttributes()) {
              <div class="toolbar">
                <button euiButton euiSecondary type="button" (click)="openAddAttribute()" data-testid="attribute-add">Add Attribute</button>
                <button euiButton euiPrimary type="button" [disabled]="busy() || !attributesDirty()" (click)="saveAttributes()" data-testid="attribute-save">Save</button>
              </div>
            }
          </section>
        }
        @case ('comments') {
          <section class="page-card">
            <app-comments-panel
              [comments]="r.comments"
              [canAdd]="inReview()"
              disabledHint="Comments can be added only while the request is IN REVIEW."
              (add)="addComment($event)"
            />
          </section>
        }
      }

      <app-modal [open]="confirm() === 'approve'" title="Approve the onboarding request" testId="confirm-approve" (dismissed)="confirm.set(null)">
        <p>Do you want to approve the onboarding request of {{ r.organization }}?</p>
        @if (attributes().length === 0) {
          <p class="note" data-testid="no-attributes-warning">{{ noAttributesWarning }}</p>
        }
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiPrimary type="button" [disabled]="busy()" (click)="approve()" data-testid="confirm-ok">Approve</button>
        </div>
      </app-modal>

      <app-modal [open]="confirm() === 'reject'" title="Reject the onboarding request" testId="confirm-reject" (dismissed)="confirm.set(null)">
        <div class="field">
          <label for="rejection-cause">Rejection cause *</label>
          <textarea euiTextArea id="rejection-cause" rows="4" class="full" maxlength="255" [(ngModel)]="rejectionCause" data-testid="rejection-cause"></textarea>
          <span class="hint">At most 255 characters.</span>
        </div>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiDanger type="button" [disabled]="busy() || !rejectionCause.trim()" (click)="reject()" data-testid="confirm-ok">Reject</button>
        </div>
      </app-modal>

      <app-modal [open]="confirm() === 'revision'" title="Request a revision" testId="confirm-revision" (dismissed)="confirm.set(null)">
        <p>The request goes back to IN PROGRESS so that the applicant can change it. Do you want to continue?</p>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiPrimary type="button" [disabled]="busy()" (click)="requestRevision()" data-testid="confirm-ok">Request Revision</button>
        </div>
      </app-modal>

      <app-modal [open]="confirm() === 'delete'" title="Delete the onboarding request" testId="confirm-delete" (dismissed)="confirm.set(null)">
        <p data-testid="delete-message">{{ deleteMessage() }}</p>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiDanger type="button" [disabled]="busy()" (click)="remove()" data-testid="confirm-ok">Delete</button>
        </div>
      </app-modal>

      <app-modal [open]="confirm() === 'additional'" title="Request an additional document" testId="additional-document-modal" (dismissed)="confirm.set(null)">
        <p class="note" data-testid="revision-reminder">{{ revisionReminder }}</p>
        <div class="field">
          <label for="add-doc-desc">Description *</label>
          <input euiInputText id="add-doc-desc" class="full" maxlength="255" [(ngModel)]="additionalDescription" data-testid="additional-description" />
        </div>
        <div class="field">
          <label for="add-doc-mime">MIME type *</label>
          <select euiSelect id="add-doc-mime" class="full" [(ngModel)]="additionalMimeTypeId" data-testid="additional-mime-type">
            <option value="">Select a MIME type</option>
            @for (m of mimeTypes(); track m.id) {
              <option [value]="m.id">{{ m.value }}{{ m.description ? ' (' + m.description + ')' : '' }}</option>
            }
          </select>
        </div>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiPrimary type="button" [disabled]="busy() || !additionalDescription.trim() || !additionalMimeTypeId" (click)="requestDocument()" data-testid="confirm-ok">Request document</button>
        </div>
      </app-modal>

      <app-modal [open]="confirm() === 'addAttribute'" title="Add identity attribute" testId="add-attribute-modal" (dismissed)="confirm.set(null)">
        <div class="field">
          <label for="attr-code">Identity attribute code *</label>
          <input euiInputText id="attr-code" class="full" maxlength="255" [(ngModel)]="newAttributeCode" data-testid="attribute-code" />
        </div>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiPrimary type="button" [disabled]="!newAttributeCode.trim()" (click)="addAttribute()" data-testid="confirm-ok">Add</button>
        </div>
      </app-modal>
    } @else if (loading()) {
      <p class="note">Loading...</p>
    } @else {
      <section class="page-card">
        <p class="empty" data-testid="load-error">{{ loadError() }}</p>
        <a [routerLink]="listPath">Back to the onboarding requests</a>
      </section>
    }
  `,
  styles: [
    `
      .attr-list {
        list-style: none;
        padding: 0;
      }
      .attr-list li {
        display: flex;
        gap: 0.75rem;
        align-items: center;
        padding: 0.3rem 0;
        border-bottom: 1px solid #eee;
      }
      .link-danger {
        background: none;
        border: none;
        cursor: pointer;
        font-size: 1.1rem;
      }
    `,
  ],
})
export class NotaryRequestDetailPage implements OnInit {
  private readonly api = inject(OnboardingRequestsManagementService);
  private readonly mimeApi = inject(MimeTypesService);
  private readonly messages = inject(MessagesService);
  private readonly router = inject(Router);
  protected readonly eidasEnabled = inject(RUNTIME_CONFIG).eidasEnabled;

  readonly id = input<string>('');

  protected readonly tabs: { id: Tab; label: string }[] = [
    { id: 'recap', label: 'Recap' },
    { id: 'documents', label: 'Documents' },
    { id: 'attributes', label: 'Identity Attributes' },
    { id: 'comments', label: 'Comments' },
  ];
  protected readonly listPath = NOTARY_LIST;
  protected readonly deniedTitle = ACCESS_DENIED_TITLE;
  protected readonly deniedText = ACCESS_DENIED_TEXT;
  protected readonly noAttributesWarning = NO_ATTRIBUTES_WARNING;
  protected readonly revisionReminder = NOTARY_REVISION_TEXT;
  protected readonly tab = signal<Tab>('recap');
  protected readonly request = signal<OnboardingRequestResponse | null>(null);
  protected readonly attributes = signal<IdentityAttribute[]>([]);
  protected readonly draft = signal<IdentityAttribute[]>([]);
  protected readonly mimeTypes = signal<MimeTypeResponse[]>([]);
  protected readonly loading = signal(true);
  protected readonly denied = signal(false);
  protected readonly loadError = signal('');
  protected readonly busy = signal(false);
  protected readonly confirm = signal<Confirm>(null);
  protected rejectionCause = '';
  protected additionalDescription = '';
  protected additionalMimeTypeId = '';
  protected newAttributeCode = '';

  protected readonly status = computed(() => this.request()?.status?.value ?? '');
  protected readonly inReview = computed(() => this.status() === 'IN_REVIEW');
  protected readonly canDelete = computed(() => ['APPROVED', 'REJECTED'].includes(this.status()));
  protected readonly canEditAttributes = computed(() => ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW'].includes(this.status()));
  protected readonly showRetry = computed(() => this.inReview() && hasFaultExecutions(this.request()?.documents));
  protected readonly deleteMessage = computed(() => notaryDeleteMessage(this.status(), this.request()?.organization));
  protected readonly attributesDirty = computed(
    () => JSON.stringify(this.draft().map((a) => a.code)) !== JSON.stringify(this.attributes().map((a) => a.code)),
  );

  async ngOnInit(): Promise<void> {
    await this.reload();
  }

  async reload(): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.getOnboardingRequest(this.id()));
      this.request.set(r);
      this.setAttributes(r.identityAttributes ?? []);
      try {
        const attrs = await firstValueFrom(this.api.getOnboardingRequestIdentityAttributes(this.id()));
        if (Array.isArray(attrs)) this.setAttributes(attrs);
      } catch {
        /* the request's own identityAttributes stay */
      }
    } catch (e) {
      const p = toProblem(e);
      if (p.name === 'notFound' || p.name === 'forbidden') this.denied.set(true);
      else this.loadError.set(this.messages.problem(e));
    } finally {
      this.loading.set(false);
    }
  }

  private setAttributes(a: IdentityAttribute[]): void {
    this.attributes.set([...a]);
    this.draft.set([...a]);
  }

  private async run(action: () => Promise<OnboardingRequestResponse | null | void>, success: string): Promise<boolean> {
    this.busy.set(true);
    try {
      const r = await action();
      this.confirm.set(null);
      if (r && (r as OnboardingRequestResponse).id) {
        this.request.set(r as OnboardingRequestResponse);
      } else {
        await this.reload();
      }
      this.messages.success(success);
      return true;
    } catch (e) {
      this.confirm.set(null);
      this.messages.problem(e);
      return false;
    } finally {
      this.busy.set(false);
    }
  }

  approve(): void {
    void this.run(() => firstValueFrom(this.api.approve(this.id())), 'The onboarding request has been approved.');
  }

  openReject(): void {
    this.rejectionCause = '';
    this.confirm.set('reject');
  }

  reject(): void {
    const cause = this.rejectionCause.trim();
    void this.run(() => firstValueFrom(this.api.reject(this.id(), { rejectionCause: cause })), 'The onboarding request has been rejected.');
  }

  requestRevision(): void {
    void this.run(() => firstValueFrom(this.api.requestRevision(this.id())), 'A revision of the onboarding request has been requested.');
  }

  retry(): void {
    void this.run(async () => {
      await firstValueFrom(this.api.evaluateFaultRules(this.id()));
    }, 'The failed rules are being evaluated again.');
  }

  async openAdditional(): Promise<void> {
    this.additionalDescription = '';
    this.additionalMimeTypeId = '';
    this.confirm.set('additional');
    if (this.mimeTypes().length === 0) {
      try {
        const page = await firstValueFrom(this.mimeApi.getAllMimeTypes(0, 100));
        this.mimeTypes.set(page?.content ?? []);
      } catch (e) {
        this.messages.problem(e, 'The MIME types could not be loaded.');
      }
    }
  }

  requestDocument(): void {
    const body = { description: this.additionalDescription.trim(), mimeType: { id: this.additionalMimeTypeId } };
    void this.run(
      () => firstValueFrom(this.api.requestAdditionalDocument(this.id(), body)),
      'The additional document has been requested.',
    );
  }

  openAddAttribute(): void {
    this.newAttributeCode = '';
    this.confirm.set('addAttribute');
  }

  addAttribute(): void {
    const code = this.newAttributeCode.trim();
    if (code && !this.draft().some((a) => a.code === code)) this.draft.update((d) => [...d, { code }]);
    this.confirm.set(null);
  }

  removeAttribute(code: string): void {
    this.draft.update((d) => d.filter((a) => a.code !== code));
  }

  async saveAttributes(): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.updateOnboardingRequestIdentityAttributes(this.id(), this.draft()));
      this.attributes.set([...this.draft()]);
      this.messages.success('The identity attributes have been saved.');
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  async remove(): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.deleteOnboardingRequest(this.id()));
      this.confirm.set(null);
      // SIMPL-31019/AC5 (D2): redirect only after the deletion was confirmed and succeeded.
      await this.router.navigateByUrl(NOTARY_LIST);
      this.messages.success('The onboarding request has been deleted.');
    } catch (e) {
      this.confirm.set(null);
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  async addComment(ev: { text: string; done: (ok: boolean) => void }): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.addComment(this.id(), { content: ev.text }));
      if (r?.id) this.request.set(r);
      else await this.reload();
      ev.done(true);
      this.messages.success('The comment has been added.');
    } catch (e) {
      ev.done(false);
      this.messages.problem(e);
    }
  }
}
