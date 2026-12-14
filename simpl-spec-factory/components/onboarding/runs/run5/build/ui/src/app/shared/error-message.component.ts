import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { EuiAlertComponent } from '@eui/components/eui-alert';
import type { ParsedProblem } from '../core/problem';

/** The one error display: shows the decided text of a parsed problem (D4). */
@Component({
  selector: 'app-error-message',
  imports: [EuiAlertComponent],
  templateUrl: './error-message.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ErrorMessageComponent {
  readonly problem = input<ParsedProblem | null>(null);
}
