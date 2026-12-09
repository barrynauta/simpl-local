import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { OnboardingRequestResponse, OnboardingRequestsManagementService } from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { AuthService } from '../../core/auth.service';
import { RUNTIME_CONFIG } from '../../core/runtime-config';
import { TemplateLookupService } from '../../core/template-lookup.service';
import { toProblem } from '../../core/problem';
import { APPLICANT_LIST, missingMandatoryDocuments } from '../../core/domain';
import { credentialBlockVisible } from '../../core/credential.service';
import { RequestSummaryComponent } from '../../shared/request-summary';
import { DocumentsPanelComponent } from '../../shared/documents-panel';
import { CommentsPanelComponent } from '../../shared/comments-panel';
import { CredentialsPanelComponent } from '../../shared/credentials-panel';
import { ModalComponent } from '../../shared/modal';
import { ACCESS_DENIED_TEXT, ACCESS_DENIED_TITLE } from '../public/access-denied';

export const SUBMITTED_TEXT = 'The onboarding request has been submitted for review.';
export const DELETED_TEXT = 'The onboarding request has been deleted.';

export function applicantDeleteMessage(organization: string | undefined): string {
  return `You are about to delete this onboarding request for the organisation ${organization ?? ''}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?`;
}

/**
 * Applicant request detail (SIMPL-263/264/266, 4650, 4653, 4690, 4699, 6284, 13257, 18329,
 * 20243, 22676/AC5, 31018, 31476; D9, D10, D13, D25, D75, D78).
 */
@Component({
  selector: 'app-applicant-request-detail',
  imports: [
    RouterLink,
    ...EUI_BUTTON,
    RequestSummaryComponent,
    DocumentsPanelComponent,
    CommentsPanelComponent,
    CredentialsPanelComponent,
    ModalComponent,
  ],
  template: `
    @if (denied()) {
      <section class="page-card" data-testid="access-denied">
        <h1>{{ deniedTitle }}</h1>
        <p>{{ deniedText }}</p>
        <a [routerLink]="listPath">Back to my onboarding requests</a>
      </section>
    } @else if (request(); as r) {
      <section class="page-card">
        <div class="toolbar">
          <a [routerLink]="listPath">&larr; My onboarding requests</a>
        </div>
        <h1>Onboarding request: {{ r.organization }}</h1>
        <app-request-summary [request]="r" mode="applicant" [templateDocIds]="templateDocIds()" />
        <div class="toolbar">
          <button euiButton euiPrimary type="button" [disabled]="!canSubmit()" (click)="confirm.set('submit')" data-testid="submit-request">
            Submit
          </button>
          <button euiButton euiDanger type="button" [disabled]="!canDelete()" (click)="confirm.set('delete')" data-testid="delete-request">
            Delete
          </button>
        </div>
        @if (r.status?.value === 'IN_PROGRESS' && missingDocs()) {
          <p class="note" data-testid="submit-hint">Upload every mandatory document to submit the request.</p>
        }
      </section>

      @if (showCredentials()) {
        <section class="page-card" data-testid="credentials-section">
          <app-credentials-panel [request]="r" (linked)="reload()" />
        </section>
      }

      <section class="page-card">
        <app-documents-panel
          [request]="r"
          mode="applicant"
          [eidasEnabled]="eidasEnabled"
          [eidasLogin]="auth.isEidasLogin()"
          [templateDocIds]="templateDocIds()"
          (changed)="onChanged($event)"
        />
      </section>

      <section class="page-card">
        <app-comments-panel
          [comments]="r.comments"
          [canAdd]="r.status?.value === 'IN_PROGRESS'"
          disabledHint="Comments can be added only while the request is IN PROGRESS."
          (add)="addComment($event)"
        />
      </section>

      <app-modal [open]="confirm() === 'submit'" title="Submit the onboarding request" testId="confirm-submit" (dismissed)="confirm.set(null)">
        <p>Do you want to submit this onboarding request to the governance authority for review?</p>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiPrimary type="button" [disabled]="busy()" (click)="submit()" data-testid="confirm-ok">Submit</button>
        </div>
      </app-modal>
      <app-modal [open]="confirm() === 'delete'" title="Delete the onboarding request" testId="confirm-delete" (dismissed)="confirm.set(null)">
        <p data-testid="delete-message">{{ deleteMessage() }}</p>
        <div class="toolbar toolbar--end">
          <button euiButton euiSecondary type="button" (click)="confirm.set(null)" data-testid="confirm-cancel">Cancel</button>
          <button euiButton euiDanger type="button" [disabled]="busy()" (click)="remove()" data-testid="confirm-ok">Delete</button>
        </div>
      </app-modal>
    } @else if (loading()) {
      <p class="note">Loading...</p>
    } @else {
      <section class="page-card">
        <p class="empty" data-testid="load-error">{{ loadError() }}</p>
        <a [routerLink]="listPath">Back to my onboarding requests</a>
      </section>
    }
  `,
})
export class ApplicantRequestDetailPage implements OnInit {
  private readonly api = inject(OnboardingRequestsManagementService);
  private readonly messages = inject(MessagesService);
  private readonly router = inject(Router);
  private readonly templates = inject(TemplateLookupService);
  protected readonly auth = inject(AuthService);
  protected readonly eidasEnabled = inject(RUNTIME_CONFIG).eidasEnabled;

  readonly id = input<string>('');

  protected readonly listPath = APPLICANT_LIST;
  protected readonly deniedTitle = ACCESS_DENIED_TITLE;
  protected readonly deniedText = ACCESS_DENIED_TEXT;
  protected readonly request = signal<OnboardingRequestResponse | null>(null);
  protected readonly loading = signal(true);
  protected readonly denied = signal(false);
  protected readonly loadError = signal('');
  protected readonly busy = signal(false);
  protected readonly confirm = signal<'submit' | 'delete' | null>(null);
  protected readonly templateDocIds = signal<ReadonlySet<string> | undefined>(undefined);

  protected readonly status = computed(() => this.request()?.status?.value ?? '');
  protected readonly missingDocs = computed(() => missingMandatoryDocuments(this.request()?.documents));
  protected readonly canSubmit = computed(() => this.status() === 'IN_PROGRESS' && !this.missingDocs() && !this.busy());
  protected readonly canDelete = computed(() => ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW'].includes(this.status()) && !this.busy());
  protected readonly showCredentials = computed(() => credentialBlockVisible(this.request()));
  protected readonly deleteMessage = computed(() => applicantDeleteMessage(this.request()?.organization));

  async ngOnInit(): Promise<void> {
    await this.reload();
  }

  async reload(): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.getOnboardingRequest(this.id()));
      this.request.set(r);
      this.templateDocIds.set(await this.templates.docIdsFor(r.participantType?.value));
    } catch (e) {
      const p = toProblem(e);
      if (p.name === 'notFound' || p.name === 'forbidden') {
        // SIMPL-22676/AC5: a request that is not the applicant's own or does not exist.
        this.denied.set(true);
      } else {
        this.loadError.set(this.messages.problem(e));
      }
    } finally {
      this.loading.set(false);
    }
  }

  onChanged(updated: OnboardingRequestResponse | null): void {
    if (updated && updated.id) this.request.set(updated);
    else void this.reload();
  }

  async submit(): Promise<void> {
    this.busy.set(true);
    try {
      const r = await firstValueFrom(this.api.submit(this.id()));
      this.confirm.set(null);
      if (r?.id) this.request.set(r);
      else await this.reload();
      this.messages.success(SUBMITTED_TEXT);
    } catch (e) {
      this.confirm.set(null);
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
      // SIMPL-31018/AC4: redirect to the list after the deletion succeeded.
      await this.router.navigateByUrl(APPLICANT_LIST);
      this.messages.success(DELETED_TEXT);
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
