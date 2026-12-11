import { Component, input, output } from '@angular/core';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { UiError } from '../core/problem';
import { ErrorAlertComponent } from './error-alert.component';
import { ModalComponent } from './modal.component';

export interface EidasAttributeValue {
  id?: string;
  uri?: string;
  friendlyName?: string;
  humanReadableName?: string;
  personType?: string;
  value?: string;
}

/** Pop-up with the eIDAS attributes of the eIDAS document (SIMPL-20243 AC4, SIMPL-21599). */
@Component({
  selector: 'app-eidas-attributes-dialog',
  imports: [ModalComponent, ErrorAlertComponent, ...EUI_BUTTON],
  template: `
    <app-modal [open]="open()" heading="eIDAS data" (closed)="closed.emit()">
      @if (loading()) {
        <p>Loading the eIDAS data...</p>
      }
      <app-error-alert [error]="error()" />
      @if (!loading() && !error()) {
        @if (attributes().length === 0) {
          <p>No eIDAS attributes are available for this document.</p>
        } @else {
          <table class="app-table">
            <caption>eIDAS identity attributes shared during the eIDAS login</caption>
            <thead>
              <tr><th scope="col">Attribute</th><th scope="col">Value</th></tr>
            </thead>
            <tbody>
              @for (a of attributes(); track $index) {
                <tr>
                  <td>{{ a.humanReadableName || a.friendlyName || a.uri }}</td>
                  <td>{{ a.value }}</td>
                </tr>
              }
            </tbody>
          </table>
        }
      }
      <button modal-actions euiButton euiPrimary type="button" (click)="closed.emit()">Close</button>
    </app-modal>
  `,
})
export class EidasAttributesDialogComponent {
  readonly open = input(false);
  readonly loading = input(false);
  readonly error = input<UiError | null>(null);
  readonly attributes = input<EidasAttributeValue[]>([]);
  readonly closed = output<void>();
}
