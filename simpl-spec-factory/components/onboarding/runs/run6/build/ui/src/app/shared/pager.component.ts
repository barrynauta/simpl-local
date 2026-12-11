import { Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_SELECT } from '@eui/components/eui-select';

let nextId = 0;

/** Pagination controls with a labelled page size select (REG-006). Pages are zero-based. */
@Component({
  selector: 'app-pager',
  imports: [FormsModule, ...EUI_BUTTON, ...EUI_SELECT],
  template: `
    <nav class="app-pager" [attr.aria-label]="label()">
      <label [for]="sizeId">Items per page</label>
      <select euiSelect ariaLabel="Items per page" [id]="sizeId" [ngModel]="size()" (ngModelChange)="sizeChange.emit(+$event)">
        @for (s of sizes; track s) {
          <option [ngValue]="s">{{ s }}</option>
        }
      </select>
      <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() <= 0" (click)="pageChange.emit(page() - 1)">
        Previous page
      </button>
      <span class="app-pager__info" aria-live="polite">Page {{ totalPages() === 0 ? 0 : page() + 1 }} of {{ totalPages() }} ({{ total() }} items)</span>
      <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() + 1 >= totalPages()" (click)="pageChange.emit(page() + 1)">
        Next page
      </button>
    </nav>
  `,
})
export class PagerComponent {
  readonly page = input(0);
  readonly size = input(10);
  readonly total = input(0);
  readonly label = input('Pagination');
  readonly pageChange = output<number>();
  readonly sizeChange = output<number>();
  readonly sizes = [5, 10, 20, 50, 100];
  readonly sizeId = `app-pager-size-${++nextId}`;
  readonly totalPages = computed(() => (this.size() > 0 ? Math.ceil(this.total() / this.size()) : 0));
}
