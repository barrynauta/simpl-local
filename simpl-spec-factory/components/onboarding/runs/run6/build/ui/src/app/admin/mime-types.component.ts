import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { ModalComponent } from '../shared/modal.component';
import { PagerComponent } from '../shared/pager.component';
import { MimeOption } from './template-model';

/** T2IAA_M: the MIME types that document templates may use. */
@Component({
  selector: 'app-mime-types',
  imports: [FormsModule, ErrorAlertComponent, MessageComponent, ModalComponent, PagerComponent, ...EUI_BUTTON, ...EUI_INPUT_TEXT],
  template: `
    <section class="app-page" aria-labelledby="mime-title">
      <h1 id="mime-title">MIME types</h1>
      <app-message [text]="message()" />
      <app-error-alert [error]="error()" />
      <div class="app-actions">
        <button euiButton euiPrimary type="button" (click)="openCreate()">Add MIME type</button>
      </div>
      @if (loading()) {
        <p>Loading...</p>
      } @else if (items().length === 0) {
        <p>No MIME types have been defined.</p>
      } @else {
        <table class="app-table">
          <caption class="app-visually-hidden">MIME types</caption>
          <thead><tr><th scope="col">Value</th><th scope="col">Description</th><th scope="col">Actions</th></tr></thead>
          <tbody>
            @for (m of items(); track m.id) {
              <tr>
                <td>{{ m.value }}</td>
                <td>{{ m.description }}</td>
                <td class="app-table__actions">
                  <button euiButton euiSecondary euiSizeS type="button" (click)="openEdit(m)" [attr.aria-label]="'Edit ' + m.value">Edit</button>
                  <button euiButton euiDanger euiOutline euiSizeS type="button" (click)="pendingDelete.set(m)" [attr.aria-label]="'Delete ' + m.value">Delete</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
        <app-pager [page]="page()" [size]="size()" [total]="total()" label="MIME types pages"
          (pageChange)="goTo($event)" (sizeChange)="resize($event)" />
      }

      <app-modal [open]="formOpen()" [heading]="editing() ? 'Edit MIME type' : 'Add MIME type'" (closed)="formOpen.set(false)">
        <div class="app-field">
          <label for="mime-value">Value <span class="app-required" aria-hidden="true">*</span></label>
          <input euiInputText id="mime-value" name="value" type="text" required aria-required="true" list="mime-suggestions"
            [(ngModel)]="value" (ngModelChange)="suggest($event)" />
          <datalist id="mime-suggestions">
            @for (s of suggestions(); track s) { <option [value]="s"></option> }
          </datalist>
        </div>
        <div class="app-field">
          <label for="mime-description">Description <span class="app-required" aria-hidden="true">*</span></label>
          <input euiInputText id="mime-description" name="description" type="text" required aria-required="true" [(ngModel)]="description" />
        </div>
        <app-error-alert [error]="formError()" />
        <button modal-actions euiButton euiPrimary type="button" [disabled]="!value.trim() || !description.trim() || busy()" (click)="save()">Save</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="formOpen.set(false)">Cancel</button>
      </app-modal>

      <app-modal [open]="!!pendingDelete()" heading="Delete the MIME type" (closed)="pendingDelete.set(null)">
        <p>Do you want to delete the MIME type {{ pendingDelete()?.value }}?</p>
        <button modal-actions euiButton euiDanger type="button" (click)="remove()">Delete</button>
        <button modal-actions euiButton euiSecondary type="button" (click)="pendingDelete.set(null)">Cancel</button>
      </app-modal>
    </section>
  `,
})
export class MimeTypesComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly items = signal<MimeOption[]>([]);
  readonly loading = signal(true);
  readonly error = signal<UiError | null>(null);
  readonly message = signal('');
  readonly page = signal(0);
  readonly size = signal(20);
  readonly total = signal(0);
  readonly formOpen = signal(false);
  readonly editing = signal<MimeOption | null>(null);
  readonly formError = signal<UiError | null>(null);
  readonly busy = signal(false);
  readonly suggestions = signal<string[]>([]);
  readonly pendingDelete = signal<MimeOption | null>(null);
  value = '';
  description = '';
  private suggestTimer: ReturnType<typeof setTimeout> | undefined;

  ngOnInit(): Promise<void> {
    return this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    try {
      const res = await firstValueFrom(this.api.management.mimeTypes.getAllMimeTypes(this.page(), this.size(), ['value,ASC']));
      this.items.set((res?.content ?? []) as MimeOption[]);
      this.total.set(res?.page?.totalElements ?? this.items().length);
      this.error.set(null);
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.loading.set(false);
    }
  }

  goTo(p: number): void {
    this.page.set(p);
    void this.load();
  }

  resize(s: number): void {
    this.size.set(s);
    this.page.set(0);
    void this.load();
  }

  openCreate(): void {
    this.editing.set(null);
    this.value = '';
    this.description = '';
    this.formError.set(null);
    this.formOpen.set(true);
  }

  openEdit(m: MimeOption): void {
    this.editing.set(m);
    this.value = m.value;
    this.description = m.description ?? '';
    this.formError.set(null);
    this.formOpen.set(true);
  }

  suggest(term: string): void {
    clearTimeout(this.suggestTimer);
    this.suggestTimer = setTimeout(async () => {
      try {
        const list = await firstValueFrom(this.api.management.mimeTypes.getAllAvailableMimeTypes(term || undefined));
        this.suggestions.set((list ?? []).slice(0, 50));
      } catch {
        this.suggestions.set([]);
      }
    }, 300);
  }

  async save(): Promise<void> {
    const value = this.value.trim();
    const description = this.description.trim();
    if (!value || !description) {
      return;
    }
    this.busy.set(true);
    this.formError.set(null);
    try {
      const e = this.editing();
      if (e) {
        await firstValueFrom(this.api.management.mimeTypes.updateMimeType(e.id, { id: e.id, value, description }));
      } else {
        await firstValueFrom(this.api.management.mimeTypes.createMimeType({ value, description }));
      }
      this.formOpen.set(false);
      this.message.set(e ? 'The MIME type has been updated.' : 'The MIME type has been created.');
      await this.load();
    } catch (err) {
      this.formError.set(toUiError(err));
    } finally {
      this.busy.set(false);
    }
  }

  async remove(): Promise<void> {
    const m = this.pendingDelete();
    this.pendingDelete.set(null);
    if (!m) {
      return;
    }
    this.error.set(null);
    try {
      await firstValueFrom(this.api.management.mimeTypes.deleteMimeType(m.id));
      this.message.set('The MIME type has been deleted.');
      await this.load();
    } catch (e) {
      this.error.set(toUiError(e));
    }
  }
}
