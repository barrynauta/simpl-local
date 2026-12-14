import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import type { OnboardingValidationRuleExecution } from '../../generated/onboarding-v1';
import { EXECUTION_STATUS_LABELS } from './format';

/** Rule execution results of one document: name, status and remarks. */
@Component({
  selector: 'app-rule-executions',
  templateUrl: './rule-executions.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RuleExecutionsComponent {
  readonly executions = input<readonly OnboardingValidationRuleExecution[]>([]);
  readonly documentName = input('');
  protected readonly labels = EXECUTION_STATUS_LABELS;
}
