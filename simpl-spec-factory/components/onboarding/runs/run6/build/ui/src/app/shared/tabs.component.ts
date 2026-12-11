import { Component, ElementRef, input, model, viewChildren } from '@angular/core';

export interface TabDef {
  id: string;
  label: string;
}

/**
 * WAI-ARIA tablist (REG-007): buttons with role tab, aria-selected "true" or "false", aria-controls
 * pointing at a tabpanel that is always in the DOM (the parent renders every panel and hides the
 * others with the hidden attribute). Use tabPanelId()/tabId() for the panel attributes.
 */
@Component({
  selector: 'app-tabs',
  template: `
    <div role="tablist" class="app-tabs" [attr.aria-label]="label()">
      @for (t of tabs(); track t.id; let i = $index) {
        <button #tabBtn type="button" role="tab" class="app-tabs__tab" [id]="tabId(prefix(), t.id)"
          [attr.aria-selected]="t.id === selected() ? 'true' : 'false'"
          [attr.aria-controls]="tabPanelId(prefix(), t.id)" [attr.tabindex]="t.id === selected() ? 0 : -1"
          [class.app-tabs__tab--active]="t.id === selected()" (click)="select(t.id)" (keydown)="onKey($event, i)">
          {{ t.label }}
        </button>
      }
    </div>
  `,
})
export class TabsComponent {
  readonly tabs = input<TabDef[]>([]);
  readonly prefix = input('tabs');
  readonly label = input('Sections');
  readonly selected = model<string>('');
  private readonly buttons = viewChildren<ElementRef<HTMLButtonElement>>('tabBtn');

  tabId = tabId;
  tabPanelId = tabPanelId;

  select(id: string): void {
    this.selected.set(id);
  }

  onKey(ev: KeyboardEvent, i: number): void {
    const n = this.tabs().length;
    let next = -1;
    if (ev.key === 'ArrowRight') {
      next = (i + 1) % n;
    } else if (ev.key === 'ArrowLeft') {
      next = (i - 1 + n) % n;
    } else if (ev.key === 'Home') {
      next = 0;
    } else if (ev.key === 'End') {
      next = n - 1;
    }
    if (next >= 0) {
      ev.preventDefault();
      this.select(this.tabs()[next].id);
      this.buttons()[next]?.nativeElement.focus();
    }
  }
}

export function tabId(prefix: string, id: string): string {
  return `${prefix}-tab-${id}`;
}

export function tabPanelId(prefix: string, id: string): string {
  return `${prefix}-panel-${id}`;
}
