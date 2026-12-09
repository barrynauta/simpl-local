import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import {
  EidasAttribute,
  EIDASAttributesService,
  MimeTypeResponse,
  MimeTypesService,
  OnboardingTemplateResponse,
  OnboardingTemplatesService,
  OnboardingValidationRule,
  OnboardingValidationRulesService,
  ParticipantType,
  ParticipantTypesService,
  UpdateOnboardingTemplateRequest,
} from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { RUNTIME_CONFIG } from '../../core/runtime-config';
import { RULE_TYPE_LABELS, TEMPLATES_PAGE, participantTypeLabel } from '../../core/domain';
import { ModalComponent } from '../../shared/modal';
import { EditableRule, RuleType, fromApi, newRule, ruleErrors, toApi, usedDocumentTemplateIds } from './rule-model';
import { DocOption, EidasAttrOption, RuleEditorComponent } from './rule-editor';

export const INSTRUCTIONS_WARNING =
  'Make sure the application instructions info accurately explains the required documents and rules defined in this section.';
export const DOC_LINKED_TEXT = 'The document cannot be deleted because it is linked to one or more validation rules.';
export const ONE_EIDAS_DOC_TEXT = 'Only one eIDAS document is allowed for each onboarding procedure template';
export const EIDAS_RULE_NEEDS_DOC_TEXT = 'Please create an eIDAS document template to enable eIDAS rules';
export const NO_RULES_TEXT = 'No rules have been created';
export const NO_DOCS_FOR_RULES_TEXT = 'No rules can be created if there are no documents.';
export const EIDAS_DOC_NAME = 'eIDAS Document';
export const EIDAS_DOC_DESCRIPTION = 'eIDAS Document. Upload your eID identity';

interface EditableDoc {
  id?: string;
  name: string;
  description: string;
  mandatory: boolean;
  type: 'UPLOAD' | 'EIDAS';
  mimeTypeId: string;
}

type Section = 'details' | 'documents' | 'attributes' | 'rules';

/**
 * Create or edit an onboarding procedure template (SIMPL-4747, 8227, 8887, 9746, 18234, 18911,
 * 20516, 20517; rules: SIMPL-7923, 8500, 10511, 20250, 24262; D12, D21, D25, D52).
 */
@Component({
  selector: 'app-template-detail',
  imports: [FormsModule, RouterLink, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_SELECT, ...EUI_TEXTAREA, ModalComponent, RuleEditorComponent],
  templateUrl: './template-detail.html',
  styles: [
    `
      .doc-grid {
        display: grid;
        grid-template-columns: 1.2fr 2fr 1.2fr 0.8fr 0.6fr auto;
        gap: 0.5rem;
        align-items: end;
      }
      .rule-summary {
        cursor: pointer;
      }
      .children-preview {
        margin-left: 1.25rem;
        border-left: 3px solid #dde3ec;
        padding-left: 0.75rem;
      }
    `,
  ],
})
export class TemplateDetailPage implements OnInit {
  private readonly templatesApi = inject(OnboardingTemplatesService);
  private readonly typesApi = inject(ParticipantTypesService);
  private readonly mimeApi = inject(MimeTypesService);
  private readonly rulesApi = inject(OnboardingValidationRulesService);
  private readonly eidasApi = inject(EIDASAttributesService);
  private readonly messages = inject(MessagesService);
  private readonly router = inject(Router);
  protected readonly eidasEnabled = inject(RUNTIME_CONFIG).eidasEnabled;

  /** Route parameter (absent on /new). */
  readonly id = input<string | undefined>(undefined);
  /** Query parameter on /new. */
  readonly participantType = input<string | undefined>(undefined);

  protected readonly listPath = TEMPLATES_PAGE;
  protected readonly instructionsWarning = INSTRUCTIONS_WARNING;
  protected readonly oneEidasDoc = ONE_EIDAS_DOC_TEXT;
  protected readonly eidasRuleNeedsDoc = EIDAS_RULE_NEEDS_DOC_TEXT;
  protected readonly noRulesText = NO_RULES_TEXT;
  protected readonly noDocsForRules = NO_DOCS_FOR_RULES_TEXT;
  protected readonly ruleTypeLabels = RULE_TYPE_LABELS;

  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly section = signal<Section>('details');
  protected readonly template = signal<OnboardingTemplateResponse | null>(null);
  protected readonly types = signal<ParticipantType[]>([]);
  protected readonly mimeTypes = signal<MimeTypeResponse[]>([]);
  protected readonly eidasAttrs = signal<EidasAttribute[]>([]);
  protected readonly rules = signal<OnboardingValidationRule[]>([]);
  protected readonly isNew = computed(() => !this.id() || this.id() === 'new');

  // Details form
  protected participantTypeId = '';
  protected expirationTimeframe: number | null = 30;
  protected expirationUnit: 'HOUR' | 'DAY' | 'YEAR' | '' = 'DAY';
  protected instructions = '';
  protected docs: EditableDoc[] = [];
  protected docMessage = '';
  protected addDocMenu = false;

  // Identity attributes
  protected attrEdit = false;
  protected attrDraft: string[] = [];
  protected attrSaved: string[] = [];
  protected newAttr = '';
  protected attrModal = false;

  // Rules
  protected rulesEdit = false;
  protected ruleDrafts: EditableRule[] = [];
  protected addRuleMenu = false;
  protected ruleToRemove: number | null = null;
  protected expandedRule = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      const [types, mimes] = await Promise.all([
        firstValueFrom(this.typesApi.getParticipantTypes()).catch(() => [] as ParticipantType[]),
        firstValueFrom(this.mimeApi.getAllMimeTypes(0, 100)).then((p) => p?.content ?? []).catch(() => [] as MimeTypeResponse[]),
      ]);
      this.types.set(types ?? []);
      this.mimeTypes.set(mimes);
      if (this.isNew()) {
        this.participantTypeId = this.participantType() ?? '';
      } else {
        await this.loadTemplate();
        await this.loadRules();
      }
      if (this.eidasEnabled) {
        this.eidasApi.getEidasAttributes().subscribe({ next: (a) => this.eidasAttrs.set(a ?? []), error: () => undefined });
      }
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.loading.set(false);
    }
  }

  private async loadTemplate(): Promise<void> {
    const t = await firstValueFrom(this.templatesApi.getOnboardingTemplate(this.id() ?? ''));
    if (!t) {
      this.messages.error('The onboarding procedure template was not found.');
      return;
    }
    this.template.set(t);
    this.participantTypeId = t.participantType?.id ?? '';
    this.expirationTimeframe = t.expirationTimeframe ?? null;
    this.expirationUnit = (t.expirationTimeframeTimeUnit ?? '') as 'HOUR' | 'DAY' | 'YEAR' | '';
    this.instructions = t.applicationInstructions ?? '';
    this.docs = (t.documentTemplates ?? []).map((d) => ({
      id: d.id,
      name: d.name ?? '',
      description: d.description ?? '',
      mandatory: !!d.mandatory,
      type: (d.type as 'UPLOAD' | 'EIDAS') ?? 'UPLOAD',
      mimeTypeId: d.mimeType?.id ?? '',
    }));
    this.attrSaved = (t.identityAttributes ?? []).map((a) => a.code);
    try {
      const attrs = await firstValueFrom(this.templatesApi.getOnboardingProcedureTemplateIdentityAttributes(t.id));
      if (Array.isArray(attrs)) this.attrSaved = attrs.map((a) => a.code);
    } catch {
      /* keep the template's own list */
    }
    this.attrDraft = [...this.attrSaved];
  }

  private async loadRules(): Promise<void> {
    try {
      const res = await firstValueFrom(this.rulesApi.getValidationRules(this.id() ?? ''));
      this.rules.set(res?.content ?? []);
    } catch (e) {
      this.messages.problem(e, 'The validation rules could not be loaded.');
    }
  }

  // ---------- details and documents ----------

  ptLabel(id: string): string {
    const pt = this.types().find((t) => t.id === id) ?? this.template()?.participantType;
    return participantTypeLabel(pt) || id;
  }

  hasEidasDoc(): boolean {
    return this.docs.some((d) => d.type === 'EIDAS');
  }

  addDoc(type: 'UPLOAD' | 'EIDAS'): void {
    this.addDocMenu = false;
    if (type === 'EIDAS') {
      if (this.hasEidasDoc()) return;
      const json = this.mimeTypes().find((m) => m.value === 'application/json');
      this.docs.push({ name: EIDAS_DOC_NAME, description: EIDAS_DOC_DESCRIPTION, mandatory: false, type: 'EIDAS', mimeTypeId: json?.id ?? '' });
    } else {
      this.docs.push({ name: '', description: '', mandatory: false, type: 'UPLOAD', mimeTypeId: '' });
    }
  }

  removeDoc(i: number): void {
    const d = this.docs[i];
    if (d.id && usedDocumentTemplateIds(this.rules() as never[]).has(d.id)) {
      this.docMessage = DOC_LINKED_TEXT;
      this.messages.error(DOC_LINKED_TEXT);
      return;
    }
    this.docMessage = '';
    this.docs.splice(i, 1);
  }

  docNameValid(n: string): boolean {
    return /^[a-zA-Z0-9 _\-.@+,=]{1,50}$/.test(n);
  }

  detailsValid(): boolean {
    const tf = this.expirationTimeframe;
    return (
      !!this.participantTypeId &&
      tf !== null &&
      Number.isInteger(Number(tf)) &&
      Number(tf) >= 0 &&
      Number(tf) <= 1000 &&
      !!this.expirationUnit &&
      this.instructions.length <= 2000 &&
      this.docs.every((d) => this.docNameValid(d.name) && !!d.description.trim() && !!d.mimeTypeId)
    );
  }

  private body(): UpdateOnboardingTemplateRequest {
    const pt = this.types().find((t) => t.id === this.participantTypeId) ?? this.template()?.participantType;
    return {
      participantType: { id: this.participantTypeId, value: pt?.value, label: pt?.label },
      expirationTimeframe: Number(this.expirationTimeframe),
      expirationTimeframeTimeUnit: this.expirationUnit as 'HOUR' | 'DAY' | 'YEAR',
      applicationInstructions: this.instructions,
      identityAttributes: this.attrSaved.map((code) => ({ code })),
      documentTemplates: this.docs.map((d) => ({
        ...(d.id ? { id: d.id } : {}),
        name: d.name,
        description: d.description,
        mandatory: d.mandatory,
        type: d.type,
        mimeType: { id: d.mimeTypeId },
      })),
    } as UpdateOnboardingTemplateRequest;
  }

  async save(): Promise<void> {
    if (!this.detailsValid()) return;
    this.busy.set(true);
    try {
      if (this.isNew()) {
        const created = await firstValueFrom(this.templatesApi.createOnboardingTemplate(this.body()));
        await this.router.navigate([TEMPLATES_PAGE, created.id]);
        this.messages.success('The onboarding procedure template has been created.');
      } else {
        const updated = await firstValueFrom(this.templatesApi.updateOnboardingTemplate(this.id() ?? '', this.body()));
        if (updated) {
          this.template.set(updated);
          await this.loadTemplate();
        }
        this.messages.success('The onboarding procedure template has been saved.');
      }
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  // ---------- identity attributes (SIMPL-8227) ----------

  startAttrEdit(): void {
    this.attrDraft = [...this.attrSaved];
    this.attrEdit = true;
  }

  addAttr(): void {
    const c = this.newAttr.trim();
    if (c && !this.attrDraft.includes(c)) this.attrDraft.push(c);
    this.newAttr = '';
    this.attrModal = false;
  }

  removeAttr(code: string): void {
    this.attrDraft = this.attrDraft.filter((c) => c !== code);
  }

  async saveAttrs(): Promise<void> {
    const t = this.template();
    if (!t?.id) return;
    this.busy.set(true);
    try {
      await firstValueFrom(this.templatesApi.updateOnboardingProcedureTemplateIdentityAttributes(t.id, this.attrDraft.map((code) => ({ code }))));
      this.attrSaved = [...this.attrDraft];
      this.attrEdit = false;
      this.messages.success('The identity attributes have been saved.');
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  // ---------- rules ----------

  savedDocOptions(): DocOption[] {
    return (this.template()?.documentTemplates ?? [])
      .filter((d) => !!d.id)
      .map((d) => ({ id: d.id as string, name: d.name || d.description || (d.id as string), type: d.type }));
  }

  eidasAttrOptions(): EidasAttrOption[] {
    return this.eidasAttrs()
      .filter((a) => !!a.id)
      .map((a) => ({ id: a.id as string, label: a.humanReadableName || a.friendlyName || a.uri || (a.id as string), personType: a.personType }));
  }

  hasSavedEidasDoc(): boolean {
    return this.savedDocOptions().some((d) => d.type === 'EIDAS');
  }

  ruleTypes(): { type: RuleType; enabled: boolean }[] {
    const list: { type: RuleType; enabled: boolean }[] = [
      { type: 'DOCUMENT_PRESENCE_CHECK', enabled: true },
      { type: 'DOCUMENT_CONTENT_CHECK', enabled: true },
      { type: 'COMPOSITE', enabled: true },
    ];
    if (this.eidasEnabled) list.push({ type: 'EIDAS', enabled: this.hasSavedEidasDoc() });
    return list;
  }

  startRulesEdit(): void {
    this.ruleDrafts = this.rules().map((r) => fromApi(r as unknown as Record<string, unknown>));
    this.rulesEdit = true;
  }

  cancelRulesEdit(): void {
    this.rulesEdit = false;
    this.ruleDrafts = [];
  }

  addRule(t: RuleType): void {
    this.addRuleMenu = false;
    const eidasDoc = this.savedDocOptions().find((d) => d.type === 'EIDAS')?.id ?? '';
    this.ruleDrafts.push(newRule(t, eidasDoc));
  }

  confirmRemoveRule(): void {
    if (this.ruleToRemove !== null) this.ruleDrafts.splice(this.ruleToRemove, 1);
    this.ruleToRemove = null;
  }

  rulesValid(): boolean {
    return this.ruleDrafts.every((r) => ruleErrors(r).length === 0);
  }

  async saveRules(): Promise<void> {
    const t = this.template();
    if (!t?.id || !this.rulesValid()) return;
    this.busy.set(true);
    try {
      // D52: PUT replaces the template's whole rule list.
      const res = await firstValueFrom(
        this.rulesApi.updateValidationRules(t.id, { content: this.ruleDrafts.map(toApi) as never }),
      );
      this.rules.set(res?.content ?? []);
      if (!res?.content) await this.loadRules();
      this.rulesEdit = false;
      this.messages.success('The validation rules have been saved.');
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  docNameOf(id: string | undefined): string {
    return this.savedDocOptions().find((d) => d.id === id)?.name ?? '';
  }

  childRules(r: OnboardingValidationRule): OnboardingValidationRule[] {
    return (r.rules ?? []) as unknown as OnboardingValidationRule[];
  }
}
