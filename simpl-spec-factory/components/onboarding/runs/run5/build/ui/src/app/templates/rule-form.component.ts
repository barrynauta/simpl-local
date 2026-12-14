import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import { EuiTextareaComponent } from '@eui/components/eui-textarea';
import type { DocumentTemplate, EidasAttribute, ValidationRuleType } from '../../generated/onboarding-v1';
import { RULE_TYPE_LABELS } from '../shared/format';
import { ModalService } from '../shared/modal.service';
import { type RuleDraft, newRuleDraft, ruleErrors } from './template-model';

/** Form of one rule (presence, content, composite or eIDAS); composite rules nest child forms (SIMPL-7923, 10511, 8500, 20250). */
@Component({
  selector: 'app-rule-form',
  imports: [FormsModule, EuiButtonComponent, EuiInputTextComponent, EuiSelectComponent, EuiTextareaComponent],
  templateUrl: './rule-form.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RuleFormComponent {
  readonly rule = input.required<RuleDraft>();
  readonly documents = input<readonly DocumentTemplate[]>([]);
  readonly eidasAttributes = input<readonly EidasAttribute[]>([]);
  readonly child = input(false);
  readonly depth = input(0);
  /** Bumped by the parent after every change, so errors are computed again. */
  readonly version = input(0);
  readonly changed = output();
  readonly remove = output<RuleDraft>();

  protected readonly typeLabels = RULE_TYPE_LABELS;
  protected readonly childMenuOpen = signal(false);
  protected readonly errors = computed(() => {
    this.version();
    return ruleErrors(this.rule());
  });
  protected readonly documentOptions = computed(() => {
    const type = this.rule().ruleType;
    const docs = this.documents().filter((d) => d.id);
    if (type === 'EIDAS') {
      return docs.filter((d) => d.type === 'EIDAS');
    }
    if (type === 'DOCUMENT_CONTENT_CHECK') {
      return docs.filter((d) => d.type !== 'EIDAS');
    }
    return docs;
  });
  protected readonly attributeOptions = computed(() => {
    this.version();
    const personType = this.rule().eidasPersonType;
    return personType === '' ? [] : this.eidasAttributes().filter((a) => a.personType === personType);
  });

  private readonly modal = inject(ModalService);

  protected id(field: string): string {
    return `${this.rule().key}-${field}`;
  }

  protected update(patch: Partial<RuleDraft>): void {
    Object.assign(this.rule(), patch);
    if (patch.eidasPersonType !== undefined) {
      this.rule().eidasAttributeId = '';
    }
    if (patch.eidasAttributeCondition !== undefined && patch.eidasAttributeCondition !== 'CONTAINS') {
      this.rule().eidasAttributeValue = '';
    }
    this.changed.emit();
  }

  protected checked(event: Event): boolean {
    return (event.target as HTMLInputElement).checked;
  }

  protected addChild(type: ValidationRuleType): void {
    this.childMenuOpen.set(false);
    this.rule().children.push(newRuleDraft(type));
    this.changed.emit();
  }

  protected async removeChild(child: RuleDraft): Promise<void> {
    const confirmed = await this.modal.confirm({
      title: 'Delete child rule',
      message: `Do you want to delete the child rule ${child.name || RULE_TYPE_LABELS[child.ruleType] || ''}?`,
      confirmLabel: 'Delete',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    const children = this.rule().children;
    const index = children.indexOf(child);
    if (index >= 0) {
      children.splice(index, 1);
    }
    this.changed.emit();
  }
}
