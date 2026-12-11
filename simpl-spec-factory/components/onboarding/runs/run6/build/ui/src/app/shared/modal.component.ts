import { AfterViewChecked, Component, ElementRef, input, output, viewChild } from '@angular/core';

let nextId = 0;

/** An accessible modal dialog (role dialog, aria-modal, labelled by its title, Escape closes). */
@Component({
  selector: 'app-modal',
  template: `
    @if (open()) {
      <div class="app-modal__backdrop" (click)="onBackdrop($event)">
        <div #dialog class="app-modal" role="dialog" aria-modal="true" [attr.aria-labelledby]="titleId"
          tabindex="-1" (keydown.escape)="dismiss()">
          <h2 class="app-modal__title" [id]="titleId">{{ heading() }}</h2>
          <div class="app-modal__body">
            <ng-content />
          </div>
          <div class="app-modal__actions">
            <ng-content select="[modal-actions]" />
          </div>
        </div>
      </div>
    }
  `,
})
export class ModalComponent implements AfterViewChecked {
  readonly open = input(false);
  readonly heading = input('');
  readonly closed = output<void>();
  readonly titleId = `app-modal-title-${++nextId}`;
  private readonly dialog = viewChild<ElementRef<HTMLElement>>('dialog');
  private focused = false;

  ngAfterViewChecked(): void {
    const el = this.dialog()?.nativeElement;
    if (el && !this.focused) {
      this.focused = true;
      const first = el.querySelector<HTMLElement>('input, textarea, select, button');
      (first ?? el).focus();
    }
    if (!el) {
      this.focused = false;
    }
  }

  dismiss(): void {
    this.closed.emit();
  }

  onBackdrop(ev: MouseEvent): void {
    if (ev.target === ev.currentTarget) {
      this.dismiss();
    }
  }
}
