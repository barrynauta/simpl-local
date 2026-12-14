import { ChangeDetectionStrategy, Component, computed, input, model } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';

export const PAGE_SIZES: readonly number[] = [5, 10, 20, 50];

/** Pagination with a labelled page size select (REG-006). */
@Component({
  selector: 'app-paginator',
  imports: [EuiButtonComponent],
  templateUrl: './paginator.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PaginatorComponent {
  readonly page = model(0);
  readonly size = model(10);
  readonly totalPages = input(0);
  readonly totalElements = input(0);
  readonly idPrefix = input('list');

  protected readonly sizes = PAGE_SIZES;
  protected readonly lastPage = computed(() => Math.max(0, this.totalPages() - 1));

  protected previous(): void {
    if (this.page() > 0) {
      this.page.set(this.page() - 1);
    }
  }

  protected next(): void {
    if (this.page() < this.lastPage()) {
      this.page.set(this.page() + 1);
    }
  }

  protected changeSize(event: Event): void {
    const value = Number((event.target as HTMLSelectElement).value);
    if (Number.isInteger(value) && value > 0) {
      this.size.set(value);
    }
  }
}
