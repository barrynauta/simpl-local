import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';

export interface CatalogueAttribute {
  readonly code: string;
  readonly name: string;
}

export interface AddAttributeData {
  readonly available: readonly CatalogueAttribute[];
}

/** SIMPL-8227 AC3, SIMPL-8228 AC2: pick identity attributes of the data space catalogue. */
@Component({
  selector: 'app-add-attribute-dialog',
  imports: [EuiButtonComponent],
  templateUrl: './add-attribute-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AddAttributeDialogComponent {
  protected readonly data = inject<AddAttributeData>(DIALOG_DATA);
  protected readonly selected = signal<ReadonlySet<string>>(new Set());
  protected readonly hasSelection = computed(() => this.selected().size > 0);
  private readonly ref = inject<DialogRef<string[]>>(DialogRef);

  protected toggle(code: string, checked: boolean): void {
    this.selected.update((current) => {
      const next = new Set(current);
      if (checked) {
        next.add(code);
      } else {
        next.delete(code);
      }
      return next;
    });
  }

  protected checked(event: Event): boolean {
    return (event.target as HTMLInputElement).checked;
  }

  protected add(): void {
    this.ref.close([...this.selected()]);
  }

  protected cancel(): void {
    this.ref.close();
  }
}
