import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import { firstValueFrom } from 'rxjs';
import type { OnboardingTemplateResponse } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { ErrorMessageComponent } from '../shared/error-message.component';

export const NOT_CONFIGURED_TEXT = 'The onboarding application has not been configured yet. Please try again later';
export const CONTACT_EMAIL_TOOLTIP =
  'This email will be used to contact your organisation once onboarded, and can differ from your own account email.';
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/u;

/** SIMPL-24286, SIMPL-31308, SIMPL-22684 AC7 to AC9, SIMPL-23302: create a request from a template. */
@Component({
  selector: 'app-create-request',
  imports: [FormsModule, EuiButtonComponent, EuiInputTextComponent, EuiSelectComponent, ErrorMessageComponent],
  templateUrl: './create-request.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CreateRequestComponent implements OnInit {
  protected readonly notConfiguredText = NOT_CONFIGURED_TEXT;
  protected readonly tooltip = CONTACT_EMAIL_TOOLTIP;
  protected readonly loading = signal(true);
  protected readonly loadError = signal<ParsedProblem | null>(null);
  protected readonly submitError = signal<ParsedProblem | null>(null);
  protected readonly templates = signal<OnboardingTemplateResponse[]>([]);
  protected readonly organization = signal('');
  protected readonly contactEmail = signal('');
  protected readonly templateId = signal('');
  protected readonly submitting = signal(false);
  protected readonly tooltipVisible = signal(false);
  protected readonly emailTouched = signal(false);
  protected readonly emailValid = computed(() => EMAIL_PATTERN.test(this.contactEmail().trim()));
  protected readonly valid = computed(
    () => this.organization().trim() !== '' && this.emailValid() && this.templateId() !== '' && this.contactEmail().length <= 255,
  );
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    try {
      const templates = await firstValueFrom(this.api.templates().getOnboardingTemplates());
      this.templates.set((templates ?? []).filter((t) => t.id !== undefined));
    } catch (error: unknown) {
      this.loadError.set(parseProblem(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected async submit(): Promise<void> {
    if (!this.valid() || this.submitting()) {
      return;
    }
    const template = this.templates().find((t) => t.id === this.templateId());
    if (!template?.id) {
      return;
    }
    this.submitting.set(true);
    this.submitError.set(null);
    try {
      const created = await firstValueFrom(
        this.api.requestsTier1().createOnboardingRequest({
          organization: this.organization().trim(),
          contactEmail: this.contactEmail().trim(),
          onboardingProcedureTemplate: { id: template.id },
          participantType: { id: template.participantType.id },
        }),
      );
      await this.router.navigate(['/onboarding/application/onboarding-requests', created.id]);
    } catch (error: unknown) {
      this.submitError.set(parseProblem(error));
    } finally {
      this.submitting.set(false);
    }
  }
}
