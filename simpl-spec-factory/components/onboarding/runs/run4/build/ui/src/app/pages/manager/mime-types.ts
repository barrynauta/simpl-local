import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { MimeTypeResponse, MimeTypesService } from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { TEMPLATES_PAGE } from '../../core/domain';
import { ModalComponent } from '../../shared/modal';

/** MIME types managed by the component (create, edit, delete), used by document templates (D11, D63). */
@Component({
  selector: 'app-mime-types',
  imports: [FormsModule, RouterLink, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ModalComponent],
  template: `
    <section class="page-card">
      <div class="toolbar"><a [routerLink]="templatesPath">&larr; Onboarding procedures</a></div>
      <h1>MIME types</h1>
      <form class="filters" (ngSubmit)="create()" data-testid="mime-create-form">
        <div class="field">
          <label for="mime-value">MIME type *</label>
          <input euiInputText id="mime-value" name="value" list="supported-mime" [(ngModel)]="value" (input)="searchSupported()" maxlength="255" data-testid="mime-value" />
          <datalist id="supported-mime">
            @for (s of supported(); track s) {
              <option [value]="s"></option>
            }
          </datalist>
        </div>
        <div class="field">
          <label for="mime-desc">Description *</label>
          <input euiInputText id="mime-desc" name="description" [(ngModel)]="description" maxlength="255" data-testid="mime-description" />
        </div>
        <button euiButton euiPrimary type="submit" [disabled]="busy() || !value.trim() || !description.trim()" data-testid="mime-create">Add MIME type</button>
      </form>

      <table class="data-table" data-testid="mime-table">
        <thead><tr><th>MIME type</th><th>Description</th><th>Actions</th></tr></thead>
        <tbody>
          @for (m of rows(); track m.id) {
            <tr data-testid="mime-row">
              @if (editId() === m.id) {
                <td><input euiInputText [(ngModel)]="editValue" data-testid="mime-edit-value" /></td>
                <td><input euiInputText [(ngModel)]="editDescription" data-testid="mime-edit-description" /></td>
                <td>
                  <button euiButton euiPrimary euiSizeS type="button" (click)="saveEdit(m)" data-testid="mime-save">Save</button>
                  <button euiButton euiBasicButton euiSizeS type="button" (click)="editId.set(null)">Cancel</button>
                </td>
              } @else {
                <td data-testid="mime-row-value">{{ m.value }}</td>
                <td>{{ m.description }}</td>
                <td>
                  <button euiButton euiSecondary euiSizeS type="button" (click)="startEdit(m)" data-testid="mime-edit">Edit</button>
                  <button euiButton euiDanger euiSizeS euiOutline type="button" (click)="toDelete.set(m)" data-testid="mime-delete">Delete</button>
                </td>
              }
            </tr>
          }
        </tbody>
      </table>
      @if (rows().length === 0 && !loading()) {
        <p class="empty">No MIME types are defined.</p>
      }
      <div class="pager">
        <span>Page {{ page() + 1 }} of {{ Math.max(totalPages(), 1) }}</span>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() === 0" (click)="go(page() - 1)">Previous</button>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() + 1 >= totalPages()" (click)="go(page() + 1)">Next</button>
      </div>
    </section>
    <app-modal [open]="!!toDelete()" title="Delete the MIME type" testId="confirm-delete" (dismissed)="toDelete.set(null)">
      <p>Do you want to delete the MIME type {{ toDelete()?.value }}?</p>
      <div class="toolbar toolbar--end">
        <button euiButton euiSecondary type="button" (click)="toDelete.set(null)" data-testid="confirm-cancel">Cancel</button>
        <button euiButton euiDanger type="button" (click)="remove()" data-testid="confirm-ok">Delete</button>
      </div>
    </app-modal>
  `,
})
export class MimeTypesPage implements OnInit {
  private readonly api = inject(MimeTypesService);
  private readonly messages = inject(MessagesService);

  protected readonly Math = Math;
  protected readonly templatesPath = TEMPLATES_PAGE;
  protected readonly rows = signal<MimeTypeResponse[]>([]);
  protected readonly supported = signal<string[]>([]);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly editId = signal<string | null>(null);
  protected readonly toDelete = signal<MimeTypeResponse | null>(null);
  protected value = '';
  protected description = '';
  protected editValue = '';
  protected editDescription = '';
  private searchTimer: ReturnType<typeof setTimeout> | null = null;

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    try {
      const res = await firstValueFrom(this.api.getAllMimeTypes(this.page(), 20, ['value,ASC']));
      this.rows.set(res?.content ?? []);
      this.totalPages.set(res?.page?.totalPages ?? 1);
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.loading.set(false);
    }
  }

  go(p: number): void {
    this.page.set(p);
    void this.load();
  }

  searchSupported(): void {
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(async () => {
      try {
        this.supported.set((await firstValueFrom(this.api.getAllAvailableMimeTypes(this.value))) ?? []);
      } catch {
        this.supported.set([]);
      }
    }, 250);
  }

  async create(): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.createMimeType({ value: this.value.trim(), description: this.description.trim() }));
      this.messages.success(`The MIME type ${this.value.trim()} has been added.`);
      this.value = '';
      this.description = '';
      await this.load();
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.busy.set(false);
    }
  }

  startEdit(m: MimeTypeResponse): void {
    this.editId.set(m.id);
    this.editValue = m.value;
    this.editDescription = m.description;
  }

  async saveEdit(m: MimeTypeResponse): Promise<void> {
    try {
      await firstValueFrom(
        this.api.updateMimeType(m.id, { id: m.id, value: this.editValue.trim(), description: this.editDescription.trim() } as never),
      );
      this.editId.set(null);
      this.messages.success('The MIME type has been saved.');
      await this.load();
    } catch (e) {
      this.messages.problem(e);
    }
  }

  async remove(): Promise<void> {
    const m = this.toDelete();
    this.toDelete.set(null);
    if (!m) return;
    try {
      await firstValueFrom(this.api.deleteMimeType(m.id));
      this.messages.success(`The MIME type ${m.value} has been deleted.`);
      await this.load();
    } catch (e) {
      this.messages.problem(e);
    }
  }
}
