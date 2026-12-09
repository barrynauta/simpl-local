import { Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { EditableRule, RuleType, newRule, ruleErrors } from './rule-model';
import { RULE_TYPE_LABELS } from '../../core/domain';

export interface DocOption {
  id: string;
  name: string;
  type?: string;
}

export interface EidasAttrOption {
  id: string;
  label: string;
  personType?: string;
}

/** Edit form of one validation rule; composite rules hold child editors (SIMPL-8500). */
@Component({
  selector: 'app-rule-editor',
  // A standalone component can use its own selector (recursive child editors) without importing itself.
  imports: [FormsModule, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_SELECT, ...EUI_TEXTAREA],
  template: `
    @let r = rule();
    <div class="rule-item" data-testid="rule-editor" [attr.data-rule-type]="r.ruleType">
      <div class="status-row">
        <strong>{{ typeLabel(r.ruleType) }}{{ isChild() ? ' (child rule)' : '' }}</strong>
        <span class="spacer"></span>
        <button euiButton euiDanger euiSizeS euiOutline type="button" (click)="remove.emit()" data-testid="rule-remove">&#128465; Remove</button>
      </div>
      <div class="grid">
        <div class="field">
          <label>Rule Name *</label>
          <input euiInputText [(ngModel)]="r.name" maxlength="255" data-testid="rule-name" />
        </div>
        <div class="field">
          <label>Rule Description *</label>
          <input euiInputText [(ngModel)]="r.description" maxlength="500" data-testid="rule-description" />
        </div>
        @if (r.ruleType !== 'COMPOSITE') {
          <div class="field">
            <label>Document *</label>
            <select euiSelect [(ngModel)]="r.documentTemplateId" [disabled]="r.ruleType === 'EIDAS'" data-testid="rule-document">
              <option value="">Select a document</option>
              @for (d of docsFor(r.ruleType); track d.id) {
                <option [value]="d.id">{{ d.name }}</option>
              }
            </select>
          </div>
        }
        <div class="field">
          <label>Valid From *</label>
          <input euiInputText type="date" [(ngModel)]="r.validSince" data-testid="rule-valid-since" />
        </div>
        <div class="field">
          <label>Valid To</label>
          <input euiInputText type="date" [(ngModel)]="r.validTo" data-testid="rule-valid-to" />
        </div>
        @if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') {
          <div class="field">
            <label>External validation endpoint *</label>
            <input euiInputText type="url" [(ngModel)]="r.validationUri" placeholder="https://validator.example/api" data-testid="rule-validation-uri" />
          </div>
        }
        @if (r.ruleType === 'COMPOSITE') {
          <div class="field">
            <label>Strategy *</label>
            <select euiSelect [(ngModel)]="r.strategy" data-testid="rule-strategy">
              <option value="ALL">All</option>
              <option value="AT_LEAST_ONE">At least one</option>
            </select>
          </div>
        }
        @if (r.ruleType === 'EIDAS') {
          <div class="field">
            <label>Applicable To *</label>
            <div class="field--inline">
              <label><input type="radio" [name]="'pt-' + uid" value="NATURAL_PERSON" [(ngModel)]="r.eidasPersonType" (change)="r.eidasAttributeId = ''" /> Natural Person</label>
              <label><input type="radio" [name]="'pt-' + uid" value="LEGAL_PERSON" [(ngModel)]="r.eidasPersonType" (change)="r.eidasAttributeId = ''" /> Legal Person</label>
            </div>
          </div>
          <div class="field">
            <label>eIDAS Attribute *</label>
            <select euiSelect [(ngModel)]="r.eidasAttributeId" data-testid="rule-eidas-attribute">
              <option value="">Select an attribute</option>
              @for (a of attrsFor(r.eidasPersonType); track a.id) {
                <option [value]="a.id">{{ a.label }}</option>
              }
            </select>
          </div>
          <div class="field">
            <label>Condition *</label>
            <select euiSelect [(ngModel)]="r.eidasAttributeCondition" data-testid="rule-eidas-condition">
              <option value="IS_PRESENT">IS PRESENT</option>
              <option value="CONTAINS">CONTAINS</option>
            </select>
          </div>
          <div class="field">
            <label>Value{{ r.eidasAttributeCondition === 'CONTAINS' ? ' *' : '' }}</label>
            <input euiInputText [(ngModel)]="r.eidasAttributeValue" [disabled]="r.eidasAttributeCondition !== 'CONTAINS'" data-testid="rule-eidas-value" />
          </div>
        }
      </div>
      <div class="field--inline flags">
        <label><input type="checkbox" [(ngModel)]="r.active" data-testid="rule-active" /> Enabled</label>
        <label><input type="checkbox" [(ngModel)]="r.required" data-testid="rule-required" /> Required</label>
        <label><input type="checkbox" [(ngModel)]="r.forApproval" data-testid="rule-autoapprove" /> Autoapprove</label>
      </div>

      @if (r.ruleType === 'COMPOSITE') {
        <div class="children">
          <h3>Child rules ({{ r.rules.length }})</h3>
          @for (c of r.rules; track $index) {
            <app-rule-editor
              [rule]="c"
              [isChild]="true"
              [documents]="documents()"
              [eidasAttributes]="eidasAttributes()"
              [eidasEnabled]="eidasEnabled()"
              (remove)="removeChild($index)"
            />
          }
          <div class="toolbar">
            <span class="note">Add child rule:</span>
            @for (t of childTypes(); track t) {
              <button euiButton euiSecondary euiSizeS type="button" (click)="addChild(t)" [attr.data-testid]="'add-child-' + t">{{ typeLabel(t) }}</button>
            }
          </div>
        </div>
      }
      @if (!isChild() && errors().length) {
        <ul class="errors" data-testid="rule-errors">
          @for (e of errors(); track $index) {
            <li>{{ e }}</li>
          }
        </ul>
      }
    </div>
  `,
  styles: [
    `
      .grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
        gap: 0 1rem;
        margin-top: 0.5rem;
      }
      .spacer {
        flex: 1;
      }
      .flags {
        gap: 1.5rem;
      }
      .children {
        margin: 0.75rem 0 0 1rem;
        padding-left: 1rem;
        border-left: 3px solid #dde3ec;
      }
      .errors {
        color: var(--eui-c-danger, #c00);
        font-size: 0.85rem;
      }
    `,
  ],
})
export class RuleEditorComponent {
  private static seq = 0;
  readonly uid = ++RuleEditorComponent.seq;

  readonly rule = input.required<EditableRule>();
  readonly isChild = input(false);
  readonly documents = input<DocOption[]>([]);
  readonly eidasAttributes = input<EidasAttrOption[]>([]);
  readonly eidasEnabled = input(false);
  readonly remove = output<void>();

  /** Recomputed on every change detection through the plain-object model. */
  errors(): string[] {
    return ruleErrors(this.rule());
  }

  protected readonly childTypes = computed<RuleType[]>(() => {
    const base: RuleType[] = ['DOCUMENT_PRESENCE_CHECK', 'DOCUMENT_CONTENT_CHECK', 'COMPOSITE'];
    return this.eidasEnabled() && this.documents().some((d) => d.type === 'EIDAS') ? [...base, 'EIDAS'] : base;
  });

  typeLabel(t: string): string {
    return RULE_TYPE_LABELS[t] ?? t;
  }

  docsFor(type: RuleType): DocOption[] {
    return type === 'EIDAS' ? this.documents().filter((d) => d.type === 'EIDAS') : this.documents().filter((d) => d.type !== 'EIDAS');
  }

  attrsFor(pt: string): EidasAttrOption[] {
    return this.eidasAttributes().filter((a) => !pt || !a.personType || a.personType === pt);
  }

  addChild(t: RuleType): void {
    const eidasDoc = this.documents().find((d) => d.type === 'EIDAS')?.id ?? '';
    this.rule().rules.push(newRule(t, eidasDoc));
  }

  removeChild(i: number): void {
    if (confirm('Do you want to remove this child rule?')) this.rule().rules.splice(i, 1);
  }
}
