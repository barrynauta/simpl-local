import { Component, HostListener, input, output } from '@angular/core';

/** A simple modal dialog (role=dialog), closed by Escape, the backdrop or the caller. */
@Component({
  selector: 'app-modal',
  template: `
    @if (open()) {
      <div class="modal-backdrop" (click)="onBackdrop($event)">
        <div class="modal" role="dialog" aria-modal="true" [attr.aria-label]="title()" [attr.data-testid]="testId()">
          <h2>{{ title() }}</h2>
          <ng-content />
        </div>
      </div>
    }
  `,
})
export class ModalComponent {
  readonly open = input(false);
  readonly title = input('');
  readonly testId = input('modal');
  readonly dismissed = output<void>();

  onBackdrop(e: MouseEvent): void {
    if (e.target === e.currentTarget) this.dismissed.emit();
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open()) this.dismissed.emit();
  }
}
