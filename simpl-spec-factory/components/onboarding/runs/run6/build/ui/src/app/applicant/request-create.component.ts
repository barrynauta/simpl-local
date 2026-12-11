import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { DOCUMENT_TYPE_LABELS, DocTemplateLike, participantTypeLabel } from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent } from '../shared/error-alert.component';

export const NOT_CONFIGURED_TEXT = 'The onboarding application has not been configured yet. Please try again later';
export const TEMPLATES_LOAD_FAILED_TEXT =
  'The onboarding procedures could not be loaded, so an onboarding request cannot be created at the moment.';
export const CONTACT_EMAIL_TOOLTIP =
  'This email will be used to contact your organisation once onboarded, and can differ from your own account email.';

interface TemplateOption {
  id: string;
  participantType?: { id?: string; label?: string; value?: string };
  documentTemplates?: DocTemplateLike[];
  applicationInstructions?: string;
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Creation form (SIMPL-23302, SIMPL-24286, SIMPL-31308, D14): organisation name, organisation contact
 * e-mail and the participant type of an existing onboarding procedure template. Name and e-mail of the
 * applicant come from the token. A failure loading the templates halts the creation (REG-012).
 */
@Component({
  selector: 'app-request-create',
  imports: [FormsModule, ErrorAlertComponent, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_SELECT],
  template: `
    <section class="app-page" aria-labelledby="create-title">
      <h1 id="create-title">New onboarding request</h1>
      @if (loading()) {
        <p>Loading the onboarding procedures...</p>
      }
      @if (loadError(); as le) {
        <div class="app-alert app-alert--error" role="alert">
          <p class="app-alert__prefix">{{ loadFailedText }}</p>
          <p class="app-alert__message">{{ le.message }}</p>
        </div>
      } @else if (!loading() && templates().length === 0) {
        <div class="app-alert app-alert--info" role="status">
          <p class="app-alert__message">{{ notConfiguredText }}</p>
        </div>
      } @else if (!loading()) {
        <form class="app-form" (ngSubmit)="submit()" novalidate>
          <div class="app-field">
            <label for="organization">Organisation name <span class="app-required" aria-hidden="true">*</span></label>
            <input euiInputText id="organization" name="organization" type="text" required maxlength="255"
              aria-required="true" [(ngModel)]="organization" autocomplete="organization" />
          </div>
          <div class="app-field">
            <label for="contactEmail">
              Organisation contact email <span class="app-required" aria-hidden="true">*</span>
            </label>
            <span class="app-tooltip">
              <button type="button" class="app-tooltip__trigger" aria-label="More information on the contact email"
                aria-describedby="contact-email-tooltip">?</button>
              <span id="contact-email-tooltip" role="tooltip" class="app-tooltip__text">{{ tooltip }}</span>
            </span>
            <input euiInputText id="contactEmail" name="contactEmail" type="email" required maxlength="255"
              aria-required="true" [attr.aria-invalid]="emailInvalid() ? 'true' : null" aria-describedby="contact-email-tooltip"
              [(ngModel)]="contactEmail" autocomplete="email" />
            @if (emailInvalid()) {
              <p class="app-field__error">Enter a valid e-mail address.</p>
            }
          </div>
          <div class="app-field">
            <label for="participantType">Participant type <span class="app-required" aria-hidden="true">*</span></label>
            <select euiSelect ariaLabel="Participant type" id="participantType" name="participantType" required aria-required="true"
              [(ngModel)]="templateId">
              <option [ngValue]="''" disabled>Select a participant type</option>
              @for (t of templates(); track t.id) {
                <option [ngValue]="t.id">{{ ptLabel(t) }}</option>
              }
            </select>
          </div>
          @if (selectedTemplate(); as t) {
            <section class="app-card" aria-labelledby="procedure-title">
              <h2 id="procedure-title">Onboarding procedure for {{ ptLabel(t) }}</h2>
              @if (t.applicationInstructions) {
                <h3>Application instructions</h3>
                <p class="app-pre">{{ t.applicationInstructions }}</p>
              }
              <h3>Documents to provide</h3>
              @if ((t.documentTemplates ?? []).length === 0) {
                <p>No documents are required.</p>
              } @else {
                <ul>
                  @for (d of t.documentTemplates; track $index) {
                    <li>
                      <strong>{{ d.name }}</strong>
                      @if (d.mandatory) { (mandatory) }
                      : {{ d.description }} [{{ docType(d) }}{{ d.mimeType?.value ? ', ' + d.mimeType?.value : '' }}]
                    </li>
                  }
                </ul>
              }
            </section>
          }
          <app-error-alert [error]="error()" />
          <div class="app-actions">
            <button euiButton euiPrimary type="submit" [disabled]="!valid() || busy()">Submit</button>
          </div>
        </form>
      }
    </section>
  `,
})
export class RequestCreateComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  get notConfiguredText() {
    return NOT_CONFIGURED_TEXT;
  }
  get loadFailedText() {
    return TEMPLATES_LOAD_FAILED_TEXT;
  }
  get tooltip() {
    return CONTACT_EMAIL_TOOLTIP;
  }

  readonly templates = signal<TemplateOption[]>([]);
  readonly loading = signal(true);
  readonly loadError = signal<UiError | null>(null);
  readonly error = signal<UiError | null>(null);
  readonly busy = signal(false);
  private readonly org = signal('');
  private readonly email = signal('');
  private readonly tpl = signal('');

  get organization(): string {
    return this.org();
  }
  set organization(v: string) {
    this.org.set(v ?? '');
  }
  get contactEmail(): string {
    return this.email();
  }
  set contactEmail(v: string) {
    this.email.set(v ?? '');
  }
  get templateId(): string {
    return this.tpl();
  }
  set templateId(v: string) {
    this.tpl.set(v ?? '');
  }

  readonly selectedTemplate = computed(() => this.templates().find((t) => t.id === this.tpl()) ?? null);
  readonly emailInvalid = computed(() => this.email().trim().length > 0 && !EMAIL_RE.test(this.email().trim()));
  readonly valid = computed(
    () =>
      this.org().trim().length > 0 &&
      this.org().trim().length <= 255 &&
      EMAIL_RE.test(this.email().trim()) &&
      !!this.selectedTemplate(),
  );

  async ngOnInit(): Promise<void> {
    try {
      const list = await firstValueFrom(this.api.applicant.templates.getOnboardingTemplates());
      this.templates.set(((list ?? []) as unknown as TemplateOption[]).filter((t) => !!t?.id));
    } catch (e) {
      this.loadError.set(toUiError(e));
    } finally {
      this.loading.set(false);
    }
  }

  ptLabel(t: TemplateOption): string {
    return participantTypeLabel(t.participantType);
  }

  docType(d: DocTemplateLike): string {
    return DOCUMENT_TYPE_LABELS[d.type ?? 'UPLOAD'] ?? d.type ?? '';
  }

  async submit(): Promise<void> {
    const t = this.selectedTemplate();
    if (!this.valid() || !t) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      const created = await firstValueFrom(
        this.api.applicantTier1.createOnboardingRequest({
          organization: this.org().trim(),
          contactEmail: this.email().trim(),
          onboardingProcedureTemplate: { id: t.id },
        } as never),
      );
      await this.router.navigate(['/onboarding/application/onboarding-requests', created.id], {
        state: { message: 'The onboarding request has been created.' },
      });
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }
}
