import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_CHECKBOX } from '@eui/components/eui-input-checkbox';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from './error-alert.component';
import { ModalComponent } from './modal.component';

export interface CatalogueAttribute {
  id?: string;
  code: string;
  name?: string;
  description?: string;
}

let nextId = 0;

/**
 * Identity attributes of a template (SIMPL-8227) or of a request (SIMPL-8228). The catalogue of the
 * data space comes from the Security Attributes Provider (GET /identityAttributes?enabled=true).
 * mode 'toggle': read-only list with "Edit Attributes"; mode 'direct': always editable.
 */
@Component({
  selector: 'app-identity-attributes-editor',
  imports: [FormsModule, ErrorAlertComponent, MessageComponent, ModalComponent, ...EUI_BUTTON, ...EUI_INPUT_CHECKBOX, ...EUI_INPUT_TEXT],
  template: `
    <div class="app-attrs">
      @if (!editing()) {
        @if (saved().length === 0) {
          <p data-testid="no-attributes">{{ emptyText() }}</p>
        } @else {
          <ul class="app-attrs__list" aria-label="Identity attributes">
            @for (c of saved(); track c) {
              <li class="app-attrs__item">{{ display(c) }}</li>
            }
          </ul>
        }
        @if (editable()) {
          <button euiButton euiPrimary type="button" (click)="startEdit()">Edit Attributes</button>
        }
      } @else {
        @if (draft().length === 0) {
          <p>No identity attributes selected.</p>
        } @else {
          <ul class="app-attrs__list" aria-label="Selected identity attributes">
            @for (c of draft(); track c) {
              <li class="app-attrs__item">
                <span>{{ display(c) }}</span>
                <button type="button" class="app-icon-button" [attr.aria-label]="'Remove attribute ' + c" title="Remove"
                  [disabled]="!editable() || saving()" (click)="remove(c)">
                  <svg aria-hidden="true" focusable="false" width="16" height="16" viewBox="0 0 24 24"><path fill="currentColor" d="M9 3h6l1 2h4v2H4V5h4l1-2zm-3 6h12l-1 12H7L6 9z"/></svg>
                </button>
              </li>
            }
          </ul>
        }
        <div class="app-actions">
          <button euiButton euiSecondary type="button" [disabled]="!editable() || saving()" (click)="openPicker()">Add Attribute</button>
          <button euiButton euiPrimary type="button" [disabled]="!editable() || saving() || !dirty()" (click)="save()">Save</button>
          @if (mode() === 'toggle') {
            <button euiButton euiSecondary euiOutline type="button" [disabled]="saving()" (click)="cancel()">Cancel</button>
          }
        </div>
      }
      <app-message [text]="message()" />
      <app-error-alert [error]="error()" />
    </div>

    <app-modal [open]="pickerOpen()" heading="Add identity attributes" (closed)="pickerOpen.set(false)">
      @if (catalogueLoading()) {
        <p>Loading the identity attributes of the data space...</p>
      }
      <app-error-alert [error]="catalogueError()" prefix="The identity attributes of the data space could not be loaded." />
      @if (!catalogueLoading()) {
        @if (available().length === 0 && !catalogueError()) {
          <p>All identity attributes of the data space are already selected.</p>
        }
        <fieldset class="app-fieldset">
          <legend>Identity attributes of the data space</legend>
          @for (a of available(); track a.code) {
            <div class="app-check">
              <input euiInputCheckBox type="checkbox" [id]="uid + '-' + a.code" [checked]="picked().includes(a.code)"
                (change)="togglePick(a.code)" />
              <label [for]="uid + '-' + a.code">{{ a.name ? a.name + ' (' + a.code + ')' : a.code }}</label>
            </div>
          }
        </fieldset>
        @if (catalogueError()) {
          <div class="app-field">
            <label [for]="uid + '-manual'">Identity attribute code</label>
            <input euiInputText type="text" [id]="uid + '-manual'" [(ngModel)]="manualCode" />
          </div>
        }
      }
      <button modal-actions euiButton euiPrimary type="button" [disabled]="picked().length === 0 && !manualCode.trim()"
        (click)="addPicked()">Add</button>
      <button modal-actions euiButton euiSecondary type="button" (click)="pickerOpen.set(false)">Cancel</button>
    </app-modal>
  `,
})
export class IdentityAttributesEditorComponent {
  private readonly api = inject(ApiService);
  readonly codes = input<string[]>([]);
  readonly editable = input(true);
  readonly mode = input<'toggle' | 'direct'>('toggle');
  readonly emptyText = input('No identity attributes are linked.');
  readonly saveFn = input.required<(codes: string[]) => Promise<void>>();

  readonly uid = `ia-${++nextId}`;
  readonly saved = signal<string[]>([]);
  readonly draft = signal<string[]>([]);
  readonly editingToggle = signal(false);
  readonly editing = computed(() => this.mode() === 'direct' || this.editingToggle());
  readonly saving = signal(false);
  readonly message = signal('');
  readonly error = signal<UiError | null>(null);
  readonly pickerOpen = signal(false);
  readonly catalogue = signal<CatalogueAttribute[]>([]);
  readonly catalogueLoading = signal(false);
  readonly catalogueError = signal<UiError | null>(null);
  readonly picked = signal<string[]>([]);
  manualCode = '';
  private catalogueLoaded = false;

  readonly available = computed(() => this.catalogue().filter((a) => !this.draft().includes(a.code)));
  readonly dirty = computed(() => {
    const a = [...this.saved()].sort().join('|');
    const b = [...this.draft()].sort().join('|');
    return a !== b;
  });

  constructor() {
    effect(() => {
      const c = [...new Set(this.codes() ?? [])];
      this.saved.set(c);
      this.draft.set(c);
    });
  }

  display(code: string): string {
    const a = this.catalogue().find((x) => x.code === code);
    return a?.name ? `${a.name} (${code})` : code;
  }

  startEdit(): void {
    this.draft.set([...this.saved()]);
    this.message.set('');
    this.editingToggle.set(true);
  }

  cancel(): void {
    this.draft.set([...this.saved()]);
    this.editingToggle.set(false);
  }

  remove(code: string): void {
    this.draft.update((d) => d.filter((c) => c !== code));
  }

  async openPicker(): Promise<void> {
    this.picked.set([]);
    this.manualCode = '';
    this.pickerOpen.set(true);
    if (!this.catalogueLoaded) {
      await this.loadCatalogue();
    }
  }

  async loadCatalogue(): Promise<void> {
    this.catalogueLoading.set(true);
    this.catalogueError.set(null);
    try {
      const res = await firstValueFrom(
        this.api.identityAttributes.search(
          undefined, undefined, undefined, undefined, undefined, undefined, undefined, undefined,
          undefined, undefined, undefined, true, undefined, undefined, true,
        ),
      );
      const items = ((res as { items?: CatalogueAttribute[] } | null)?.items ?? []).filter((a) => !!a?.code);
      this.catalogue.set(items);
      this.catalogueLoaded = true;
    } catch (e) {
      this.catalogueError.set(toUiError(e));
    } finally {
      this.catalogueLoading.set(false);
    }
  }

  togglePick(code: string): void {
    this.picked.update((p) => (p.includes(code) ? p.filter((c) => c !== code) : [...p, code]));
  }

  addPicked(): void {
    const add = [...this.picked()];
    if (this.manualCode.trim()) {
      add.push(this.manualCode.trim());
    }
    this.draft.update((d) => [...new Set([...d, ...add])]);
    this.pickerOpen.set(false);
  }

  async save(): Promise<void> {
    this.saving.set(true);
    this.error.set(null);
    this.message.set('');
    try {
      const codes = [...this.draft()];
      await this.saveFn()(codes);
      this.saved.set(codes);
      this.editingToggle.set(false);
      this.message.set('The identity attributes have been saved.');
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.saving.set(false);
    }
  }
}
