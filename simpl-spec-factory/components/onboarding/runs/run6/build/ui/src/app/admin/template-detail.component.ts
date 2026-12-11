import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, input, OnInit, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { APP_CONFIG } from '../core/config';
import {
  CONDITION_LABELS,
  participantTypeLabel,
  PERSON_TYPE_LABELS,
  RULE_TYPE_LABELS,
  STRATEGY_LABELS,
  TIME_UNIT_LABELS,
} from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { IdentityAttributesEditorComponent } from '../shared/identity-attributes-editor.component';
import { ModalComponent } from '../shared/modal.component';
import { TabDef, tabId, tabPanelId, TabsComponent } from '../shared/tabs.component';
import { DocumentsEditorComponent } from './documents-editor.component';
import { EidasAttributeOption, RuleEditorComponent } from './rule-editor.component';
import {
  ApiRule,
  DocDraft,
  docErrors,
  docFromApi,
  docToApi,
  EIDAS_RULE_NEEDS_DOC_MESSAGE,
  INSTRUCTIONS_WARNING,
  linkedDocumentIds,
  MimeOption,
  newRule,
  NO_DOCS_FOR_RULES_MESSAGE,
  NO_RULES_MESSAGE,
  RuleDraft,
  ruleFromApi,
  ruleToApi,
  ruleTreeValid,
  RuleType,
} from './template-model';
import { TEMPLATES_BASE, TemplateLike } from './templates-overview.component';

interface MenuItem {
  type: RuleType;
  label: string;
}

/** T2IAA_M: details, documents, validation rules and identity attributes of an onboarding procedure template. */
@Component({
  selector: 'app-template-detail',
  imports: [
    FormsModule,
    RouterLink,
    NgTemplateOutlet,
    ErrorAlertComponent,
    MessageComponent,
    ModalComponent,
    TabsComponent,
    DocumentsEditorComponent,
    RuleEditorComponent,
    IdentityAttributesEditorComponent,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_SELECT,
    ...EUI_TEXTAREA,
  ],
  template: `
    <section class="app-page" aria-labelledby="template-title">
      <p><a [routerLink]="base">Back to the onboarding procedure templates</a></p>
      <h1 id="template-title">Onboarding procedure{{ ptLabel() ? ' for ' + ptLabel() : '' }}</h1>
      <app-message [text]="message()" />
      <app-error-alert [error]="loadError()" prefix="The onboarding procedure could not be loaded." />
      <app-error-alert [error]="error()" />
      @if (template(); as t) {
        <section class="app-card" aria-labelledby="details-title">
          <h2 id="details-title">Details</h2>
          @if (!editingDetails()) {
            <dl class="app-dl">
              <dt>Participant type</dt><dd>{{ ptLabel() }}</dd>
              <dt>Expiration timeframe</dt>
              <dd data-testid="expiration-timeframe">{{ t.expirationTimeframe }} {{ unitLabels[t.expirationTimeframeTimeUnit ?? ''] || t.expirationTimeframeTimeUnit }}</dd>
              <dt>Application instructions</dt>
              <dd class="app-pre" data-testid="application-instructions">{{ t.applicationInstructions || 'None' }}</dd>
            </dl>
            <div class="app-actions">
              <button euiButton euiSecondary type="button" (click)="editDetails()">Edit Details</button>
              <button euiButton euiDanger euiOutline type="button" (click)="confirmDelete.set(true)">Delete onboarding procedure</button>
            </div>
          } @else {
            <form (ngSubmit)="saveDetails()" novalidate>
              <div class="app-field-row">
                <div class="app-field">
                  <label for="tpl-timeframe">Expiration timeframe <span class="app-required" aria-hidden="true">*</span></label>
                  <input euiInputText id="tpl-timeframe" name="timeframe" type="number" min="1" max="1000" required aria-required="true"
                    [(ngModel)]="timeframe" />
                </div>
                <div class="app-field">
                  <label for="tpl-unit">Time unit <span class="app-required" aria-hidden="true">*</span></label>
                  <select euiSelect ariaLabel="Time unit" id="tpl-unit" name="unit" required aria-required="true" [(ngModel)]="timeUnit">
                    @for (u of units; track u) { <option [value]="u">{{ unitLabels[u] }}</option> }
                  </select>
                </div>
              </div>
              <div class="app-field">
                <label for="tpl-instructions">Application instructions</label>
                <textarea euiTextArea id="tpl-instructions" name="instructions" rows="5" maxlength="5000" [(ngModel)]="instructions"></textarea>
              </div>
              <div class="app-actions">
                <button euiButton euiPrimary type="submit" [disabled]="busy() || !timeframeValid()">Save Details</button>
                <button euiButton euiSecondary euiOutline type="button" (click)="editingDetails.set(false)">Cancel</button>
              </div>
            </form>
          }
        </section>

        <app-tabs [tabs]="tabs" prefix="template" label="Onboarding procedure sections" [(selected)]="tab" />

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('documents')" [attr.aria-labelledby]="tabIdOf('documents')"
          [hidden]="tab() !== 'documents'" tabindex="0">
          <h2>Documents</h2>
          <p class="app-alert app-alert--warning" role="note">{{ instructionsWarning }}</p>
          <app-documents-editor [editing]="editingDocs()" [(documents)]="docs" [mimeTypes]="mimeTypes()"
            [eidasEnabled]="eidasEnabled" [linkedIds]="linkedIds()" />
          @if (editingDocs() && docsAttempted() && docProblems().length > 0) {
            <div role="alert">
              <ul class="app-field-error">
                @for (p of docProblems(); track p) { <li>{{ p }}</li> }
              </ul>
            </div>
          }
          <app-error-alert [error]="docsError()" />
          <div class="app-actions">
            @if (!editingDocs()) {
              <button euiButton euiSecondary type="button" (click)="editDocs()">Edit Documents</button>
            } @else {
              <button euiButton euiPrimary type="button" [disabled]="busy()" (click)="saveDocs()">Save Changes</button>
              <button euiButton euiSecondary euiOutline type="button" (click)="cancelDocs()">Cancel</button>
            }
          </div>
        </div>

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('rules')" [attr.aria-labelledby]="tabIdOf('rules')"
          [hidden]="tab() !== 'rules'" tabindex="0">
          <h2>Rules</h2>
          <p class="app-alert app-alert--warning" role="note">{{ instructionsWarning }}</p>
          <app-error-alert [error]="rulesError()" />
          @if (savedDocs().length === 0) {
            <p data-testid="no-documents-for-rules">{{ noDocsMessage }}</p>
          } @else if (!editingRules()) {
            @if (savedRules().length === 0) {
              <p data-testid="no-rules">{{ noRulesMessage }}</p>
            } @else {
              <ul class="app-rule-list">
                @for (r of savedRules(); track r.key) {
                  <ng-container [ngTemplateOutlet]="ruleView" [ngTemplateOutletContext]="{ $implicit: r, depth: 0 }" />
                }
              </ul>
            }
            <div class="app-actions">
              <button euiButton euiSecondary type="button" (click)="editRules()">Edit Rules</button>
            </div>
          } @else {
            <div class="app-rules-layout">
              @if (draftRules().length > 0) {
                <nav class="app-rule-menu" aria-label="Rule menu">
                  <ul class="app-rule-menu__list">
                    @for (r of draftRules(); track r.key) {
                      <ng-container [ngTemplateOutlet]="ruleMenuItem" [ngTemplateOutletContext]="{ $implicit: r }" />
                    }
                  </ul>
                </nav>
              }
              <div class="app-rules-layout__main">
                @for (r of draftRules(); track r.key) {
                  <app-rule-editor [rule]="r" [documents]="docs()" [eidasAttributes]="eidasAttributes()" [eidasEnabled]="eidasEnabled"
                    [showErrors]="rulesAttempted()" [selectedKey]="selectedRuleKey()" (selectRule)="selectRule($event)"
                    (removed)="askRemoveRule(r)" (changed)="rulesChanged()" />
                } @empty {
                  <p>{{ noRulesMessage }}</p>
                }
              </div>
            </div>
            <div class="app-menu">
              <button euiButton euiSecondary type="button" aria-haspopup="true" [attr.aria-expanded]="rulesMenuOpen()"
                aria-controls="add-rules-menu" (click)="rulesMenuOpen.set(!rulesMenuOpen())">Add Rules</button>
              @if (rulesMenuOpen()) {
                <ul class="app-menu__list" id="add-rules-menu" aria-label="Rule types">
                  @for (m of ruleMenu; track m.type) {
                    <li><button type="button" class="app-menu__item" (click)="addRule(m.type)">{{ m.label }}</button></li>
                  }
                  @if (eidasEnabled) {
                    <li>
                      <button type="button" class="app-menu__item" [disabled]="!hasSavedEidasDoc()" (click)="addRule('EIDAS')"
                        [attr.aria-describedby]="hasSavedEidasDoc() ? null : 'eidas-rule-hint'">eIDAS rule</button>
                      @if (!hasSavedEidasDoc()) {
                        <p class="app-menu__hint" id="eidas-rule-hint">{{ eidasRuleHint }}</p>
                      }
                    </li>
                  }
                </ul>
              }
            </div>
            <div class="app-actions">
              <button euiButton euiPrimary type="button" [disabled]="busy() || !rulesValid()" (click)="saveRules()">Save Changes</button>
              <button euiButton euiSecondary euiOutline type="button" (click)="cancelRules()">Cancel</button>
            </div>
          }
        </div>

        <div role="tabpanel" class="app-tabpanel" [id]="panelId('attributes')" [attr.aria-labelledby]="tabIdOf('attributes')"
          [hidden]="tab() !== 'attributes'" tabindex="0">
          <h2>Identity Attributes</h2>
          <app-identity-attributes-editor mode="toggle" [codes]="attributeCodes()" [editable]="true"
            emptyText="No identity attributes are linked to this onboarding procedure." [saveFn]="saveAttributes" />
        </div>
      }

      <ng-template #ruleMenuItem let-r>
        <li>
          <button type="button" class="app-rule-menu__item" [class.app-rule-menu__item--selected]="selectedRuleKey() === r.key"
            [attr.aria-current]="selectedRuleKey() === r.key ? 'true' : null" (click)="selectRule(r.key)">{{ menuLabel(r) }}</button>
          @if (r.rules.length > 0) {
            <ul class="app-rule-menu__list">
              @for (c of r.rules; track c.key) {
                <ng-container [ngTemplateOutlet]="ruleMenuItem" [ngTemplateOutletContext]="{ $implicit: c }" />
              }
            </ul>
          }
        </li>
      </ng-template>

      <ng-template #ruleView let-r let-depth="depth">
        <li class="app-card app-rule" [attr.data-rule-type]="r.ruleType">
          @if (r.ruleType === 'COMPOSITE') {
            <h3 class="app-rule__title">
              <button type="button" class="app-link-button" [attr.aria-expanded]="isExpanded(r.key)" [attr.aria-controls]="'rule-children-' + r.key"
                (click)="toggleExpanded(r.key)">{{ r.name }}</button>
            </h3>
          } @else {
            <h3 class="app-rule__title">{{ r.name }}</h3>
          }
          <p>{{ r.description }}</p>
          <dl class="app-dl app-dl--compact">
            <dt>Rule Type</dt><dd>{{ ruleTypeLabel(r.ruleType) }}</dd>
            @if (r.ruleType !== 'COMPOSITE') { <dt>Document</dt><dd>{{ docName(r.documentTemplateId) }}</dd> }
            <dt>Valid From</dt><dd>{{ r.validSince }}</dd>
            @if (r.validTo) { <dt>Valid To</dt><dd>{{ r.validTo }}</dd> }
            <dt>Enabled</dt><dd>{{ r.active ? 'Yes' : 'No' }}</dd>
            <dt>Required</dt><dd>{{ r.required ? 'Yes' : 'No' }}</dd>
            <dt>Autoapprove</dt><dd>{{ r.forApproval ? 'Yes' : 'No' }}</dd>
            @if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') { <dt>Validation URI</dt><dd>{{ r.validationUri }}</dd> }
            @if (r.ruleType === 'EIDAS') {
              <dt>Applicable To</dt><dd>{{ personLabels[r.eidasPersonType] }}</dd>
              <dt>eIDAS Attribute</dt><dd>{{ attributeName(r.eidasAttributeId) }}</dd>
              <dt>Condition</dt><dd>{{ conditionLabels[r.eidasAttributeCondition] }}</dd>
              @if (r.eidasAttributeCondition === 'CONTAINS') { <dt>Value</dt><dd>{{ r.eidasAttributeValue }}</dd> }
            }
            @if (r.ruleType === 'COMPOSITE') { <dt>Strategy</dt><dd>{{ strategyLabels[r.strategy] }}</dd> }
          </dl>
          @if (r.ruleType === 'COMPOSITE') {
            <ul class="app-rule-list app-rule-list--children" [id]="'rule-children-' + r.key" [hidden]="!isExpanded(r.key)">
              @for (c of r.rules; track c.key) {
                <ng-container [ngTemplateOutlet]="ruleView" [ngTemplateOutletContext]="{ $implicit: c, depth: depth + 1 }" />
              }
            </ul>
          }
        </li>
      </ng-template>

      <app-modal [open]="!!pendingRule()" heading="Remove the rule" (closed)="pendingRule.set(null)">
        <p>Do you want to remove the rule {{ pendingRule()?.name }}?@if (pendingRule()?.id) { The rule is deleted at once.}</p>
        <button modal-actions euiButton euiDanger type="button" (click)="removeRule()">Remove</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="pendingRule.set(null)">Cancel</button>
      </app-modal>

      <app-modal [open]="confirmDelete()" heading="Delete the onboarding procedure" (closed)="confirmDelete.set(false)">
        <p>Do you want to delete the onboarding procedure{{ ptLabel() ? ' for ' + ptLabel() : '' }}?</p>
        <button modal-actions euiButton euiDanger type="button" (click)="deleteTemplate()">Delete</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="confirmDelete.set(false)">Cancel</button>
      </app-modal>
    </section>
  `,
})
export class TemplateDetailComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly eidasEnabled = inject(APP_CONFIG).eidasEnabled;
  readonly templateId = input.required<string>();
  readonly docsEditor = viewChild(DocumentsEditorComponent);

  get base() {

    return TEMPLATES_BASE;

  }
  readonly units = ['HOUR', 'DAY', 'YEAR'];
  get unitLabels() {
    return TIME_UNIT_LABELS;
  }
  get personLabels() {
    return PERSON_TYPE_LABELS;
  }
  get conditionLabels() {
    return CONDITION_LABELS;
  }
  get strategyLabels() {
    return STRATEGY_LABELS;
  }
  get instructionsWarning() {
    return INSTRUCTIONS_WARNING;
  }
  get noDocsMessage() {
    return NO_DOCS_FOR_RULES_MESSAGE;
  }
  get noRulesMessage() {
    return NO_RULES_MESSAGE;
  }
  get eidasRuleHint() {
    return EIDAS_RULE_NEEDS_DOC_MESSAGE;
  }
  readonly ruleMenu: MenuItem[] = [
    { type: 'DOCUMENT_PRESENCE_CHECK', label: 'Presence check rule' },
    { type: 'DOCUMENT_CONTENT_CHECK', label: 'Content check rule' },
    { type: 'COMPOSITE', label: 'Composite rule' },
  ];
  readonly tabs: TabDef[] = [
    { id: 'documents', label: 'Documents' },
    { id: 'rules', label: 'Rules' },
    { id: 'attributes', label: 'Identity Attributes' },
  ];
  readonly tab = signal('documents');

  readonly template = signal<TemplateLike | null>(null);
  readonly loadError = signal<UiError | null>(null);
  readonly error = signal<UiError | null>(null);
  readonly message = signal((history.state?.message as string) ?? '');
  readonly busy = signal(false);
  readonly mimeTypes = signal<MimeOption[]>([]);
  readonly eidasAttributes = signal<EidasAttributeOption[]>([]);
  readonly attributeCodes = signal<string[]>([]);

  readonly editingDetails = signal(false);
  timeframe: number | null = null;
  timeUnit = 'DAY';
  instructions = '';

  readonly docs = signal<DocDraft[]>([]);
  readonly editingDocs = signal(false);
  readonly docsAttempted = signal(false);
  readonly docsError = signal<UiError | null>(null);

  readonly savedRules = signal<RuleDraft[]>([]);
  readonly draftRules = signal<RuleDraft[]>([]);
  readonly editingRules = signal(false);
  readonly rulesAttempted = signal(false);
  /** Rule selected in the rule menu or through a child edit icon (SIMPL-8500 AC4). */
  readonly selectedRuleKey = signal<string | null>(null);
  readonly rulesError = signal<UiError | null>(null);
  readonly rulesMenuOpen = signal(false);
  readonly pendingRule = signal<RuleDraft | null>(null);
  private readonly rulesTick = signal(0);
  private readonly expanded = signal<Set<string>>(new Set());
  readonly confirmDelete = signal(false);

  readonly ptLabel = computed(() => {
    const pt = this.template()?.participantType;
    return pt ? participantTypeLabel(pt) : '';
  });
  readonly savedDocs = computed(() => this.docsFromTemplate().filter((d) => !!d.id));
  readonly hasSavedEidasDoc = computed(() => this.savedDocs().some((d) => d.type === 'EIDAS'));
  readonly linkedIds = computed(() => linkedDocumentIds(this.savedRules()));
  readonly docProblems = computed(() => {
    const out: string[] = [];
    this.docs().forEach((d, i) => docErrors(d).forEach((e) => out.push(`Document ${i + 1}: ${e}`)));
    return out;
  });
  readonly rulesValid = computed(() => {
    this.rulesTick();
    return this.draftRules().every(ruleTreeValid);
  });

  readonly saveAttributes = async (codes: string[]): Promise<void> => {
    await firstValueFrom(
      this.api.management.templates.updateOnboardingProcedureTemplateIdentityAttributes(
        this.templateId(),
        codes.map((code) => ({ code })),
      ),
    );
    this.attributeCodes.set(codes);
    this.template.update((t) => (t ? { ...t, identityAttributes: codes.map((code) => ({ code })) } : t));
  };

  private docsFromTemplate(): DocDraft[] {
    return (this.template()?.documentTemplates ?? []).map((d) => docFromApi(d));
  }

  async ngOnInit(): Promise<void> {
    await Promise.all([this.loadTemplate(), this.loadMimeTypes(), this.loadRules(), this.loadEidasAttributes()]);
  }

  private async loadTemplate(): Promise<void> {
    try {
      const t = (await firstValueFrom(this.api.management.templates.getOnboardingTemplate(this.templateId()))) as TemplateLike;
      this.setTemplate(t);
      this.loadError.set(null);
    } catch (e) {
      this.loadError.set(toUiError(e));
    }
  }

  private setTemplate(t: TemplateLike): void {
    this.template.set(t);
    this.docs.set(this.docsFromTemplate());
    this.attributeCodes.set((t.identityAttributes ?? []).map((a) => a.code ?? '').filter(Boolean));
  }

  private async loadMimeTypes(): Promise<void> {
    try {
      const res = await firstValueFrom(this.api.management.mimeTypes.getAllMimeTypes(0, 1000));
      this.mimeTypes.set(((res?.content ?? []) as MimeOption[]).filter((m) => !!m.id));
    } catch (e) {
      this.docsError.set(toUiError(e));
    }
  }

  private async loadRules(): Promise<void> {
    try {
      const res = (await firstValueFrom(this.api.management.rules.getValidationRules(this.templateId()))) as {
        content?: ApiRule[];
      };
      this.savedRules.set((res?.content ?? []).map(ruleFromApi));
      this.rulesError.set(null);
    } catch (e) {
      this.rulesError.set(toUiError(e));
    }
  }

  private async loadEidasAttributes(): Promise<void> {
    if (!this.eidasEnabled) {
      return;
    }
    try {
      const list = await firstValueFrom(this.api.management.eidasAttributes.getEidasAttributes());
      this.eidasAttributes.set((list ?? []) as EidasAttributeOption[]);
    } catch {
      // The rule form shows an empty list; the save would then fail with the server's message.
    }
  }

  tabIdOf(id: string): string {
    return tabId('template', id);
  }

  panelId(id: string): string {
    return tabPanelId('template', id);
  }

  ruleTypeLabel(t: string): string {
    return RULE_TYPE_LABELS[t] ?? t;
  }

  docName(id: string): string {
    return this.docsFromTemplate().find((d) => d.id === id)?.name ?? '';
  }

  attributeName(id: string): string {
    const a = this.eidasAttributes().find((x) => x.id === id);
    return a?.humanReadableName || a?.friendlyName || id;
  }

  isExpanded(key: string): boolean {
    return this.expanded().has(key);
  }

  toggleExpanded(key: string): void {
    this.expanded.update((s) => {
      const n = new Set(s);
      if (n.has(key)) {
        n.delete(key);
      } else {
        n.add(key);
      }
      return n;
    });
  }

  timeframeValid(): boolean {
    const n = Number(this.timeframe);
    return this.timeframe !== null && `${this.timeframe}` !== '' && Number.isInteger(n) && n > 0;
  }

  editDetails(): void {
    const t = this.template();
    this.timeframe = t?.expirationTimeframe ?? null;
    this.timeUnit = t?.expirationTimeframeTimeUnit ?? 'DAY';
    this.instructions = t?.applicationInstructions ?? '';
    this.editingDetails.set(true);
  }

  /** The whole template as the PUT body, with the given documents and details. */
  private body(docs: DocDraft[], details?: { timeframe: number; unit: string; instructions: string }): unknown {
    const t = this.template() as TemplateLike;
    return {
      id: t.id,
      participantType: { id: t.participantType?.id },
      description: t.description || `Onboarding procedure for ${this.ptLabel()}`,
      documentTemplates: docs.map(docToApi),
      identityAttributes: this.attributeCodes().map((code) => ({ code })),
      expirationTimeframe: details?.timeframe ?? t.expirationTimeframe,
      expirationTimeframeTimeUnit: details?.unit ?? t.expirationTimeframeTimeUnit,
      applicationInstructions: details ? details.instructions || undefined : t.applicationInstructions,
    };
  }

  private async put(body: unknown): Promise<void> {
    const res = (await firstValueFrom(
      this.api.management.templates.updateOnboardingTemplate(this.templateId(), body as never),
    )) as TemplateLike | null;
    if (res && res.id) {
      this.setTemplate(res);
    } else {
      await this.loadTemplate();
    }
  }

  async saveDetails(): Promise<void> {
    if (!this.timeframeValid()) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.message.set('');
    try {
      await this.put(
        this.body(this.docsFromTemplate(), {
          timeframe: Number(this.timeframe),
          unit: this.timeUnit,
          instructions: this.instructions.trim(),
        }),
      );
      this.editingDetails.set(false);
      this.message.set('The onboarding procedure details have been saved.');
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  editDocs(): void {
    this.docs.set(this.docsFromTemplate());
    this.docsAttempted.set(false);
    this.docsError.set(null);
    this.editingDocs.set(true);
  }

  cancelDocs(): void {
    this.docs.set(this.docsFromTemplate());
    this.editingDocs.set(false);
    this.docsError.set(null);
  }

  async saveDocs(): Promise<void> {
    this.docsAttempted.set(true);
    this.docsEditor()?.touchAll();
    if (this.docProblems().length > 0) {
      return;
    }
    this.busy.set(true);
    this.docsError.set(null);
    this.message.set('');
    try {
      await this.put(this.body(this.docs()));
      this.editingDocs.set(false);
      this.message.set('The documents have been saved.');
      await this.loadRules();
    } catch (e) {
      this.docsError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  editRules(): void {
    this.draftRules.set(this.savedRules().map((r) => structuredClone(r)));
    this.rulesAttempted.set(false);
    this.rulesError.set(null);
    this.rulesMenuOpen.set(false);
    this.selectedRuleKey.set(null);
    this.editingRules.set(true);
  }

  selectRule(key: string): void {
    this.selectedRuleKey.set(key);
    setTimeout(() => {
      const el = document.querySelector(`.app-rules-layout__main [data-rule-key="${key}"]`) as HTMLElement | null;
      el?.scrollIntoView?.({ block: 'nearest' });
    });
  }

  menuLabel(r: RuleDraft): string {
    return r.name.trim() || this.ruleTypeLabel(r.ruleType) + ' rule';
  }

  cancelRules(): void {
    this.editingRules.set(false);
    this.rulesError.set(null);
  }

  rulesChanged(): void {
    this.rulesAttempted.set(true);
    this.rulesTick.update((v) => v + 1);
  }

  addRule(type: RuleType): void {
    if (type === 'EIDAS' && !this.hasSavedEidasDoc()) {
      return;
    }
    this.rulesMenuOpen.set(false);
    const rule = newRule(type, this.savedDocs());
    this.draftRules.set([...this.draftRules(), rule]);
    this.selectedRuleKey.set(rule.key);
    this.rulesTick.update((v) => v + 1);
  }

  askRemoveRule(r: RuleDraft): void {
    this.pendingRule.set(r);
  }

  async removeRule(): Promise<void> {
    const r = this.pendingRule();
    this.pendingRule.set(null);
    if (!r) {
      return;
    }
    if (r.id) {
      try {
        await firstValueFrom(this.api.management.rules.deleteValidationRule(this.templateId(), r.id));
        this.savedRules.set(this.savedRules().filter((x) => x.id !== r.id));
        this.message.set('The rule has been deleted.');
      } catch (e) {
        this.rulesError.set(toUiError(e));
        return;
      }
    }
    this.draftRules.set(this.draftRules().filter((x) => x.key !== r.key));
    this.rulesTick.update((v) => v + 1);
  }

  async saveRules(): Promise<void> {
    this.rulesAttempted.set(true);
    if (!this.rulesValid()) {
      return;
    }
    this.busy.set(true);
    this.rulesError.set(null);
    this.message.set('');
    try {
      await firstValueFrom(
        this.api.management.rules.updateValidationRules(this.templateId(), {
          content: this.draftRules().map(ruleToApi) as never,
        }),
      );
      await this.loadRules();
      this.editingRules.set(false);
      this.message.set('The rules have been saved.');
    } catch (e) {
      this.rulesError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }

  async deleteTemplate(): Promise<void> {
    this.confirmDelete.set(false);
    this.busy.set(true);
    this.error.set(null);
    try {
      await firstValueFrom(this.api.management.templates.deleteOnboardingTemplate(this.templateId()));
      await this.router.navigate([this.base], { state: { message: 'The onboarding procedure has been deleted.' } });
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }
}
