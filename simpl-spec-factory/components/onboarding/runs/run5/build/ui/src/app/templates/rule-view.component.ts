import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import type { OnboardingValidationRule } from '../../generated/onboarding-v1';
import { DATE_FORMAT, RULE_TYPE_LABELS, yesNo } from '../shared/format';

/** Read-only view of a rule; composite rules expand to their child rules (SIMPL-8500 AC1, AC2). */
@Component({
  selector: 'app-rule-view',
  imports: [DatePipe],
  templateUrl: './rule-view.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RuleViewComponent {
  readonly rule = input.required<OnboardingValidationRule>();
  readonly child = input(false);
  protected readonly typeLabels = RULE_TYPE_LABELS;
  protected readonly dateFormat = DATE_FORMAT;
  protected readonly yesNo = yesNo;

  protected children(): OnboardingValidationRule[] {
    return (this.rule().rules ?? []) as OnboardingValidationRule[];
  }
}
