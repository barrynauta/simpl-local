import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, input, signal } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { firstValueFrom } from 'rxjs';
import type { EidasAttribute, OnboardingTemplateResponse, OnboardingValidationRule, UpdateValidationRulesRequest, ValidationRuleType } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { RULE_TYPE_LABELS } from '../shared/format';
import { ModalService } from '../shared/modal.service';
import { RuleFormComponent } from './rule-form.component';
import { RuleViewComponent } from './rule-view.component';
import { type RuleDraft, TEMPLATE_TEXTS, newRuleDraft, ruleBody, ruleDraft, ruleValid } from './template-model';

/** Rules tab of a template: list, editor mode, bulk save (SIMPL-7923, 10511, 8500, 20250, 24262, D52). */
@Component({
  selector: 'app-rules-tab',
  imports: [EuiButtonComponent, ErrorMessageComponent, FeedbackComponent, RuleFormComponent, RuleViewComponent],
  templateUrl: './rules-tab.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RulesTabComponent implements OnInit {
  readonly template = input.required<OnboardingTemplateResponse>();
  readonly eidasEnabled = input(false);
  readonly eidasAttributes = input<readonly EidasAttribute[]>([]);
  readonly idPrefix = input('rules');

  protected readonly texts = TEMPLATE_TEXTS;
  protected readonly loading = signal(true);
  protected readonly rules = signal<OnboardingValidationRule[]>([]);
  protected readonly editing = signal(false);
  protected readonly drafts = signal<RuleDraft[]>([]);
  protected readonly version = signal(0);
  protected readonly menuOpen = signal(false);
  protected readonly busy = signal(false);
  protected readonly error = signal<ParsedProblem | null>(null);
  protected readonly feedback = signal<string | null>(null);

  protected readonly documents = computed(() => (this.template().documentTemplates ?? []).filter((d) => d.id));
  protected readonly hasDocuments = computed(() => this.documents().length > 0);
  protected readonly hasEidasDocument = computed(() => this.documents().some((d) => d.type === 'EIDAS'));
  protected readonly allValid = computed(() => {
    this.version();
    return this.drafts().every((d) => ruleValid(d));
  });
  protected readonly menuId = computed(() => `${this.idPrefix()}-add-menu`);

  private readonly api = inject(ApiService);
  private readonly modal = inject(ModalService);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    await this.loadRules();
  }

  protected startEdit(): void {
    this.drafts.set(this.rules().map((r) => ruleDraft(r)));
    this.error.set(null);
    this.feedback.set(null);
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
    this.menuOpen.set(false);
    this.error.set(null);
  }

  protected touch(): void {
    this.version.update((v) => v + 1);
    this.drafts.update((list) => [...list]);
  }

  protected addRule(type: ValidationRuleType): void {
    if (type === 'EIDAS' && !this.hasEidasDocument()) {
      return;
    }
    this.menuOpen.set(false);
    const defaultDocument = type === 'EIDAS' ? (this.documents().find((d) => d.type === 'EIDAS')?.id ?? '') : '';
    this.drafts.update((list) => [...list, newRuleDraft(type, defaultDocument)]);
    this.touch();
  }

  /** SIMPL-24262: deleting a rule asks for confirmation; a saved rule is deleted at once, requests keep their snapshot. */
  protected async removeRule(draft: RuleDraft): Promise<void> {
    const confirmed = await this.modal.confirm({
      title: 'Delete rule',
      message: `Do you want to delete the rule ${draft.name || RULE_TYPE_LABELS[draft.ruleType] || ''}? Onboarding requests that already used it keep their own copy.`,
      confirmLabel: 'Delete',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    if (draft.id) {
      this.busy.set(true);
      this.error.set(null);
      try {
        await firstValueFrom(this.api.rules().deleteValidationRule(this.template().id, draft.id));
        this.rules.update((list) => list.filter((r) => r.id !== draft.id));
      } catch (error: unknown) {
        this.error.set(parseProblem(error));
        return;
      } finally {
        this.busy.set(false);
      }
    }
    this.drafts.update((list) => list.filter((d) => d.key !== draft.key));
    this.touch();
  }

  protected async save(): Promise<void> {
    if (!this.allValid()) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.feedback.set(null);
    try {
      const body = { content: this.drafts().map((d) => ruleBody(d)) } as unknown as UpdateValidationRulesRequest;
      await firstValueFrom(this.api.rules().updateValidationRules(this.template().id, body));
      this.editing.set(false);
      this.feedback.set('The rules have been saved.');
      await this.loadRules();
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  private async loadRules(): Promise<void> {
    this.loading.set(true);
    try {
      const response = await firstValueFrom(this.api.rules().getValidationRules(this.template().id));
      this.rules.set(response?.content ?? []);
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.loading.set(false);
    }
  }
}
