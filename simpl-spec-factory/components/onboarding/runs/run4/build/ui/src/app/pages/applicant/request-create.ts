import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { OnboardingTemplateResponse, OnboardingTemplatesService } from '../../api/generated/onboarding-v1';
import { OnboardingRequestsManagementService as TierOneRequestsService } from '../../api/generated/onboarding-tier1-v2';
import { MessagesService } from '../../core/messages.service';
import { APPLICANT_LIST, participantTypeLabel } from '../../core/domain';

export const NOT_CONFIGURED_TEXT = 'The onboarding application has not been configured yet. Please try again later';
export const CONTACT_EMAIL_TOOLTIP =
  'This email will be used to contact your organisation once onboarded, and can differ from your own account email.';
export const CREATED_TEXT = 'The onboarding request has been successfully created.';

/**
 * Create an onboarding request (SIMPL-22684/AC7 to AC9, 23302, 24271, 24286, 31308; D14, D9).
 * Fields: organisation name (never prefilled), organisation contact email, participant type
 * taken from the onboarding procedure templates. The request is created by template id
 * (POST tier1/v2/onboardingRequests); submitting is a separate step on the detail page.
 */
@Component({
  selector: 'app-applicant-request-create',
  imports: [ReactiveFormsModule, RouterLink, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_SELECT],
  template: `
    <section class="page-card">
      <h1>Create an onboarding request</h1>
      @if (loading()) {
        <p class="note">Loading...</p>
      } @else if (loadFailed()) {
        <p class="empty" data-testid="templates-error">{{ loadFailed() }}</p>
      } @else if (templates().length === 0) {
        <p class="empty" data-testid="not-configured">{{ notConfigured }}</p>
      } @else {
        <form [formGroup]="form" (ngSubmit)="create()" data-testid="create-form" novalidate>
          <div class="field">
            <label for="organization">Organisation name *</label>
            <input euiInputText id="organization" formControlName="organization" maxlength="255" data-testid="organization" />
            @if (form.controls.organization.touched && form.controls.organization.invalid) {
              <span class="error">The organisation name is required (at most 255 characters).</span>
            }
          </div>
          <div class="field">
            <label for="contactEmail" [title]="tooltip">
              Organization contact email *
              <span class="hint" aria-hidden="true" data-testid="contact-email-tooltip" [title]="tooltip">(i)</span>
            </label>
            <input euiInputText id="contactEmail" type="email" formControlName="contactEmail" maxlength="255" data-testid="contact-email" [attr.aria-description]="tooltip" />
            <span class="hint">{{ tooltip }}</span>
            @if (form.controls.contactEmail.touched && form.controls.contactEmail.invalid) {
              <span class="error">Enter a valid e-mail address.</span>
            }
          </div>
          <div class="field">
            <label for="template">Participant type *</label>
            <select euiSelect id="template" formControlName="templateId" data-testid="participant-type">
              <option value="">Select a participant type</option>
              @for (t of templates(); track t.id) {
                <option [value]="t.id">{{ label(t) }}</option>
              }
            </select>
          </div>
          <div class="toolbar">
            <button euiButton euiPrimary type="submit" [disabled]="form.invalid || busy()" data-testid="create-submit">Submit</button>
            <a euiButton euiSecondary [routerLink]="listPath">Cancel</a>
          </div>
        </form>
      }
    </section>
  `,
})
export class ApplicantRequestCreatePage implements OnInit {
  private readonly templatesApi = inject(OnboardingTemplatesService);
  private readonly requestsApi = inject(TierOneRequestsService);
  private readonly messages = inject(MessagesService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly notConfigured = NOT_CONFIGURED_TEXT;
  protected readonly tooltip = CONTACT_EMAIL_TOOLTIP;
  protected readonly listPath = APPLICANT_LIST;
  protected readonly templates = signal<OnboardingTemplateResponse[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadFailed = signal('');
  protected readonly busy = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    organization: ['', [Validators.required, Validators.maxLength(255), Validators.pattern(/.*\S.*/)]],
    contactEmail: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    templateId: ['', Validators.required],
  });

  async ngOnInit(): Promise<void> {
    try {
      const list = await firstValueFrom(this.templatesApi.getOnboardingTemplates());
      this.templates.set((list ?? []).filter((t) => !!t.id));
    } catch (e) {
      this.loadFailed.set(this.messages.problem(e));
    } finally {
      this.loading.set(false);
    }
  }

  label(t: OnboardingTemplateResponse): string {
    return participantTypeLabel(t.participantType);
  }

  async create(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const template = this.templates().find((t) => t.id === v.templateId);
    this.busy.set(true);
    try {
      const created = await firstValueFrom(
        this.requestsApi.createOnboardingRequest({
          organization: v.organization.trim(),
          contactEmail: v.contactEmail.trim(),
          // D14 settled: the template id is preferred; the participant type id is sent along for older backends.
          onboardingProcedureTemplate: { id: v.templateId } as never,
          participantType: template?.participantType?.id ? { id: template.participantType.id } : undefined,
        }),
      );
      await this.router.navigate(['/onboarding/application/onboarding-requests', created.id]);
      this.messages.success(CREATED_TEXT);
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }
}
