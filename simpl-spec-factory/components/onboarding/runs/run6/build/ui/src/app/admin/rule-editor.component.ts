import { Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_CHECKBOX } from '@eui/components/eui-input-checkbox';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { CONDITION_LABELS, PERSON_TYPE_LABELS, RULE_TYPE_LABELS, STRATEGY_LABELS } from '../core/domain';
import { ModalComponent } from '../shared/modal.component';
import { containsRule, DocDraft, newRule, RuleDraft, ruleErrors, ruleTreeValid, RuleType } from './template-model';

export interface EidasAttributeOption {
  id?: string;
  friendlyName?: string;
  humanReadableName?: string;
  personType?: string;
}

let ruleEditorSeq = 0;

/**
 * One validation rule in edit mode. A composite rule lists its child rules as read-only rows with an edit
 * and a remove icon; the selected child opens as a nested editor (SIMPL-8500 AC4).
 */
@Component({
  selector: 'app-rule-editor',
  imports: [
    FormsModule,
    ModalComponent,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_TEXTAREA,
    ...EUI_SELECT,
    ...EUI_INPUT_CHECKBOX,
  ],
  template: `
    @let r = rule();
    <fieldset class="app-card app-rule-form" [attr.data-rule-type]="r.ruleType" [attr.data-rule-key]="r.key"
      [class.app-rule-form--child]="depth() > 0" [class.app-rule-form--selected]="selectedKey() === r.key">
      <legend>{{ typeLabel(r.ruleType) }} rule{{ r.name ? ': ' + r.name : '' }}</legend>
      <div class="app-field">
        <label [for]="uid + '-type'">Rule Type</label>
        <input euiInputText type="text" readonly [id]="uid + '-type'" [value]="typeLabel(r.ruleType)" />
      </div>
      <div class="app-field">
        <label [for]="uid + '-name'">Rule Name <span class="app-required" aria-hidden="true">*</span></label>
        <input euiInputText type="text" [id]="uid + '-name'" [name]="uid + '-name'" required aria-required="true" maxlength="255"
          [(ngModel)]="r.name" (ngModelChange)="changed.emit()" />
      </div>
      <div class="app-field">
        <label [for]="uid + '-desc'">Rule Description <span class="app-required" aria-hidden="true">*</span></label>
        <textarea euiTextArea [id]="uid + '-desc'" [name]="uid + '-desc'" rows="2" required aria-required="true" maxlength="500"
          [(ngModel)]="r.description" (ngModelChange)="changed.emit()"></textarea>
      </div>
      @if (r.ruleType !== 'COMPOSITE') {
        <div class="app-field">
          <label [for]="uid + '-doc'">Document <span class="app-required" aria-hidden="true">*</span></label>
          <select euiSelect ariaLabel="Document" [id]="uid + '-doc'" [name]="uid + '-doc'" required aria-required="true"
            [(ngModel)]="r.documentTemplateId" (ngModelChange)="changed.emit()">
            <option value="" disabled>Select a document</option>
            @for (d of docOptions(); track d.key) { <option [value]="d.id">{{ d.name }}</option> }
          </select>
        </div>
      }
      <div class="app-field-row">
        <div class="app-field">
          <label [for]="uid + '-from'">Valid From <span class="app-required" aria-hidden="true">*</span></label>
          <input euiInputText type="date" [id]="uid + '-from'" [name]="uid + '-from'" required aria-required="true"
            [(ngModel)]="r.validSince" (ngModelChange)="changed.emit()" />
        </div>
        <div class="app-field">
          <label [for]="uid + '-to'">Valid To</label>
          <input euiInputText type="date" [id]="uid + '-to'" [name]="uid + '-to'" [(ngModel)]="r.validTo" (ngModelChange)="changed.emit()" />
        </div>
      </div>
      <div class="app-field-row">
        <div class="app-field app-field--inline">
          <input euiInputCheckBox type="checkbox" [id]="uid + '-active'" [name]="uid + '-active'" [(ngModel)]="r.active" (ngModelChange)="changed.emit()" />
          <label [for]="uid + '-active'">Enabled</label>
        </div>
        <div class="app-field app-field--inline">
          <input euiInputCheckBox type="checkbox" [id]="uid + '-required'" [name]="uid + '-required'" [(ngModel)]="r.required" (ngModelChange)="changed.emit()" />
          <label [for]="uid + '-required'">Required</label>
        </div>
        <div class="app-field app-field--inline">
          <input euiInputCheckBox type="checkbox" [id]="uid + '-approval'" [name]="uid + '-approval'" [(ngModel)]="r.forApproval" (ngModelChange)="changed.emit()" />
          <label [for]="uid + '-approval'">Autoapprove</label>
        </div>
      </div>
      @if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') {
        <div class="app-field">
          <label [for]="uid + '-uri'">Validation URI <span class="app-required" aria-hidden="true">*</span></label>
          <input euiInputText type="url" [id]="uid + '-uri'" [name]="uid + '-uri'" required aria-required="true"
            [(ngModel)]="r.validationUri" (ngModelChange)="changed.emit()" />
        </div>
      }
      @if (r.ruleType === 'EIDAS') {
        <fieldset class="app-radio-group">
          <legend>Applicable To <span class="app-required" aria-hidden="true">*</span></legend>
          @for (p of personTypes; track p) {
            <span class="app-radio">
              <input type="radio" [id]="uid + '-pt-' + p" [name]="uid + '-pt'" [value]="p" [(ngModel)]="r.eidasPersonType"
                (ngModelChange)="personTypeChanged()" />
              <label [for]="uid + '-pt-' + p">{{ personLabels[p] }}</label>
            </span>
          }
        </fieldset>
        <div class="app-field">
          <label [for]="uid + '-attr'">eIDAS Attribute <span class="app-required" aria-hidden="true">*</span></label>
          <select euiSelect ariaLabel="eIDAS Attribute" [id]="uid + '-attr'" [name]="uid + '-attr'" required aria-required="true"
            [(ngModel)]="r.eidasAttributeId" (ngModelChange)="changed.emit()">
            <option value="" disabled>Select an eIDAS attribute</option>
            @for (a of attributeOptions(); track a.id) { <option [value]="a.id">{{ a.humanReadableName || a.friendlyName }}</option> }
          </select>
        </div>
        <div class="app-field">
          <label [for]="uid + '-cond'">Condition <span class="app-required" aria-hidden="true">*</span></label>
          <select euiSelect ariaLabel="Condition" [id]="uid + '-cond'" [name]="uid + '-cond'" required aria-required="true"
            [(ngModel)]="r.eidasAttributeCondition" (ngModelChange)="changed.emit()">
            @for (c of conditions; track c) { <option [value]="c">{{ conditionLabels[c] }}</option> }
          </select>
        </div>
        <div class="app-field">
          <label [for]="uid + '-value'">Value
            @if (r.eidasAttributeCondition === 'CONTAINS') { <span class="app-required" aria-hidden="true">*</span> }</label>
          <input euiInputText type="text" [id]="uid + '-value'" [name]="uid + '-value'" [disabled]="r.eidasAttributeCondition !== 'CONTAINS'"
            [required]="r.eidasAttributeCondition === 'CONTAINS'" [attr.aria-required]="r.eidasAttributeCondition === 'CONTAINS' ? 'true' : null"
            [(ngModel)]="r.eidasAttributeValue" (ngModelChange)="changed.emit()" />
        </div>
      }
      @if (r.ruleType === 'COMPOSITE') {
        <div class="app-field">
          <label [for]="uid + '-strategy'">Strategy</label>
          <select euiSelect ariaLabel="Strategy" [id]="uid + '-strategy'" [name]="uid + '-strategy'" [(ngModel)]="r.strategy" (ngModelChange)="changed.emit()">
            @for (s of strategies; track s) { <option [value]="s">{{ strategyLabels[s] }}</option> }
          </select>
        </div>
        <div class="app-rule-children" role="group" [attr.aria-label]="'Child rules of ' + (r.name || 'the composite rule')">
          <ul class="app-rule-children__list">
            @for (c of r.rules; track c.key) {
              @if (isOpen(c)) {
                <li class="app-rule-children__item">
                  <app-rule-editor [rule]="c" [documents]="documents()" [eidasAttributes]="eidasAttributes()" [eidasEnabled]="eidasEnabled()"
                    [depth]="depth() + 1" [showErrors]="showErrors()" [selectedKey]="selectedKey()" (selectRule)="selectRule.emit($event)"
                    (removed)="askRemoveChild(c)" (changed)="changed.emit()" />
                </li>
              } @else {
                <li class="app-rule-row" [class.app-rule-row--error]="showErrors() && !childValid(c)" [attr.data-rule-key]="c.key"
                  [attr.data-rule-type]="c.ruleType">
                  <span class="app-rule-row__name">{{ ruleName(c) }}</span>
                  <span class="app-rule-row__type">{{ typeLabel(c.ruleType) }}</span>
                  @if (showErrors() && !childValid(c)) {
                    <span class="app-rule-row__error">This rule has errors</span>
                  }
                  <span class="app-rule-row__actions">
                    <button type="button" class="app-icon-button" [attr.aria-label]="'Edit rule ' + ruleName(c)" title="Edit"
                      (click)="selectRule.emit(c.key)">
                      <svg aria-hidden="true" focusable="false" width="16" height="16" viewBox="0 0 24 24"><path fill="currentColor" d="M3 17.25V21h3.75L17.8 9.94l-3.75-3.75L3 17.25zM20.7 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg>
                    </button>
                    <button type="button" class="app-icon-button" [attr.aria-label]="'Remove rule ' + ruleName(c)" title="Remove"
                      (click)="askRemoveChild(c)">
                      <svg aria-hidden="true" focusable="false" width="16" height="16" viewBox="0 0 24 24"><path fill="currentColor" d="M9 3h6l1 2h4v2H4V5h4l1-2zm-3 6h12l-1 12H7L6 9z"/></svg>
                    </button>
                  </span>
                </li>
              }
            }
          </ul>
          <div class="app-field-row">
            <div class="app-field">
              <label [for]="uid + '-child-type'">Child rule type</label>
              <select euiSelect ariaLabel="Child rule type" [id]="uid + '-child-type'" [name]="uid + '-child-type'" [(ngModel)]="childType">
                @for (t of childTypes(); track t) { <option [value]="t">{{ typeLabel(t) }}</option> }
              </select>
            </div>
            <button euiButton euiSecondary type="button" (click)="addChild()">Add child rule</button>
          </div>
        </div>
      }
      @if (showErrors() && errors().length > 0) {
        <div role="alert">
          <ul class="app-field-error">
            @for (e of errors(); track e) { <li>{{ e }}</li> }
          </ul>
        </div>
      }
      <button euiButton euiDanger euiOutline type="button" (click)="removed.emit()" [attr.aria-label]="'Remove rule ' + (r.name || typeLabel(r.ruleType))">
        <span aria-hidden="true">&#128465;</span> Remove
      </button>
    </fieldset>

    <app-modal [open]="!!pendingChild()" heading="Remove the child rule" (closed)="pendingChild.set(null)">
      <p>Do you want to remove the child rule {{ pendingChild()?.name }}?</p>
      <button modal-actions euiButton euiDanger type="button" (click)="removeChild()">Remove</button>
      <button modal-actions euiButton euiSecondary type="button" (click)="pendingChild.set(null)">Cancel</button>
    </app-modal>
  `,
})
export class RuleEditorComponent {
  readonly rule = input.required<RuleDraft>();
  readonly documents = input<DocDraft[]>([]);
  readonly eidasAttributes = input<EidasAttributeOption[]>([]);
  readonly eidasEnabled = input(false);
  readonly depth = input(0);
  readonly showErrors = input(false);
  /** Key of the rule selected in the rule menu; a child rule opens in edit mode when it is or holds that rule. */
  readonly selectedKey = input<string | null>(null);
  readonly selectRule = output<string>();
  readonly removed = output<void>();
  readonly changed = output<void>();

  readonly uid = `rule-${++ruleEditorSeq}`;
  readonly personTypes = ['NATURAL_PERSON', 'LEGAL_PERSON'];
  get personLabels() {
    return PERSON_TYPE_LABELS;
  }
  readonly conditions = ['IS_PRESENT', 'CONTAINS'];
  get conditionLabels() {
    return CONDITION_LABELS;
  }
  readonly strategies = ['ALL', 'AT_LEAST_ONE'];
  get strategyLabels() {
    return STRATEGY_LABELS;
  }
  readonly pendingChild = signal<RuleDraft | null>(null);
  private readonly tick = signal(0);
  childType: RuleType = 'DOCUMENT_PRESENCE_CHECK';

  readonly docOptions = computed(() => {
    const saved = this.documents().filter((d) => !!d.id);
    return this.rule().ruleType === 'EIDAS' ? saved.filter((d) => d.type === 'EIDAS') : saved.filter((d) => d.type !== 'EIDAS');
  });

  readonly attributeOptions = computed(() => {
    this.tick();
    const pt = this.rule().eidasPersonType;
    return this.eidasAttributes().filter((a) => !a.personType || a.personType === pt);
  });

  readonly childTypes = computed<RuleType[]>(() => {
    const base: RuleType[] = ['DOCUMENT_PRESENCE_CHECK', 'DOCUMENT_CONTENT_CHECK', 'COMPOSITE'];
    return this.eidasEnabled() && this.documents().some((d) => d.type === 'EIDAS' && d.id) ? [...base, 'EIDAS'] : base;
  });

  errors(): string[] {
    return ruleErrors(this.rule());
  }

  /** A child rule shows as an open form only when it is, or contains, the selected rule (SIMPL-8500 AC4). */
  isOpen(c: RuleDraft): boolean {
    const key = this.selectedKey();
    return !!key && containsRule(c, key);
  }

  childValid(c: RuleDraft): boolean {
    return ruleTreeValid(c);
  }

  ruleName(c: RuleDraft): string {
    return c.name.trim() || this.typeLabel(c.ruleType) + ' rule';
  }

  typeLabel(t: string): string {
    return RULE_TYPE_LABELS[t] ?? t;
  }

  personTypeChanged(): void {
    this.rule().eidasAttributeId = '';
    this.tick.update((v) => v + 1);
    this.changed.emit();
  }

  addChild(): void {
    const child = newRule(this.childType, this.documents());
    this.rule().rules.push(child);
    this.changed.emit();
    this.selectRule.emit(child.key);
  }

  askRemoveChild(c: RuleDraft): void {
    this.pendingChild.set(c);
  }

  removeChild(): void {
    const c = this.pendingChild();
    this.pendingChild.set(null);
    if (!c) {
      return;
    }
    const list = this.rule().rules;
    const i = list.indexOf(c);
    if (i >= 0) {
      list.splice(i, 1);
    }
    this.changed.emit();
  }
}
