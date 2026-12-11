import { Component, computed, input, model, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_CHECKBOX } from '@eui/components/eui-input-checkbox';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { DOCUMENT_TYPE_LABELS } from '../core/domain';
import {
  DOC_LINKED_MESSAGE,
  DocDraft,
  docErrors,
  MimeOption,
  newEidasDoc,
  newUploadDoc,
  ONE_EIDAS_DOC_MESSAGE,
} from './template-model';

let editorSeq = 0;

/**
 * Editable list of document templates (SIMPL-8887, SIMPL-18911, SIMPL-20516, SIMPL-20517).
 * The parent owns the drafts and saves them; this component only changes the list.
 */
@Component({
  selector: 'app-documents-editor',
  imports: [FormsModule, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_TEXTAREA, ...EUI_SELECT, ...EUI_INPUT_CHECKBOX],
  template: `
    @if (!editing()) {
      @if (documents().length === 0) {
        <p>No documents have been defined.</p>
      } @else {
        <table class="app-table">
          <caption class="app-visually-hidden">Document templates</caption>
          <thead>
            <tr><th scope="col">Name</th><th scope="col">Description</th><th scope="col">Mandatory</th>
              <th scope="col">Document Type</th><th scope="col">MIME type</th></tr>
          </thead>
          <tbody>
            @for (d of documents(); track d.key) {
              <tr>
                <td>{{ d.name }}</td>
                <td>{{ d.description }}</td>
                <td>{{ d.mandatory ? 'Yes' : 'No' }}</td>
                <td>{{ typeLabel(d) }}</td>
                <td>{{ mimeLabel(d.mimeTypeId) }}</td>
              </tr>
            }
          </tbody>
        </table>
      }
    } @else {
      @for (d of documents(); track d.key; let i = $index) {
        <fieldset class="app-card app-doc-form" [attr.data-document-type]="d.type">
          <legend>Document {{ i + 1 }}{{ d.name ? ': ' + d.name : '' }}</legend>
          <div class="app-field">
            <label [for]="uid + '-name-' + d.key">Document Name <span class="app-required" aria-hidden="true">*</span></label>
            <input euiInputText type="text" [id]="uid + '-name-' + d.key" [name]="uid + '-name-' + d.key" required aria-required="true"
              maxlength="255" [(ngModel)]="d.name" (blur)="touch(d.key)" (ngModelChange)="changed()"
              [attr.aria-invalid]="showNameError(d) ? 'true' : null"
              [attr.aria-describedby]="showNameError(d) ? uid + '-name-err-' + d.key : null" />
            @if (showNameError(d)) {
              <p class="app-field-error" [id]="uid + '-name-err-' + d.key">Document Name is mandatory</p>
            }
          </div>
          <div class="app-field">
            <label [for]="uid + '-desc-' + d.key">Document Description <span class="app-required" aria-hidden="true">*</span></label>
            <textarea euiTextArea [id]="uid + '-desc-' + d.key" [name]="uid + '-desc-' + d.key" rows="2" required aria-required="true"
              [(ngModel)]="d.description" (ngModelChange)="changed()"></textarea>
          </div>
          <div class="app-field app-field--inline">
            <input euiInputCheckBox type="checkbox" [id]="uid + '-mand-' + d.key" [name]="uid + '-mand-' + d.key"
              [(ngModel)]="d.mandatory" (ngModelChange)="changed()" />
            <label [for]="uid + '-mand-' + d.key">Mandatory</label>
          </div>
          <div class="app-field">
            <label [for]="uid + '-type-' + d.key">Document Type</label>
            <input euiInputText type="text" readonly [id]="uid + '-type-' + d.key" [value]="typeLabel(d)" />
          </div>
          @if (d.type === 'UPLOAD') {
            <div class="app-field">
              <label [for]="uid + '-mime-' + d.key">MIME type <span class="app-required" aria-hidden="true">*</span></label>
              <select euiSelect ariaLabel="MIME type" [id]="uid + '-mime-' + d.key" [name]="uid + '-mime-' + d.key" required aria-required="true"
                [(ngModel)]="d.mimeTypeId" (ngModelChange)="changed()">
                <option value="" disabled>Select a MIME type</option>
                @for (m of mimeTypes(); track m.id) { <option [value]="m.id">{{ m.value }}</option> }
              </select>
            </div>
          }
          <button euiButton euiDanger euiOutline type="button" (click)="remove(d)" [attr.aria-label]="'Remove document ' + (d.name || i + 1)">
            <span aria-hidden="true">&#128465;</span> Remove
          </button>
          @if (blocked() === d.key) {
            <p class="app-alert app-alert--warning" role="alert">{{ linkedMessage }}</p>
          }
        </fieldset>
      }
      <div class="app-menu">
        <button euiButton euiSecondary type="button" aria-haspopup="true" [attr.aria-expanded]="menuOpen()"
          [attr.aria-controls]="uid + '-add-menu'" (click)="menuOpen.set(!menuOpen())">Add Documents</button>
        @if (menuOpen()) {
          <ul class="app-menu__list" [id]="uid + '-add-menu'" aria-label="Document types">
            <li><button type="button" class="app-menu__item" (click)="addUpload()">User Upload</button></li>
            @if (eidasEnabled()) {
              <li>
                <button type="button" class="app-menu__item" [disabled]="hasEidas()" (click)="addEidas()"
                  [attr.aria-describedby]="hasEidas() ? uid + '-eidas-hint' : null">eIDAS document</button>
                @if (hasEidas()) {
                  <p class="app-menu__hint" [id]="uid + '-eidas-hint'">{{ oneEidasMessage }}</p>
                }
              </li>
            }
          </ul>
        }
      </div>
    }
  `,
})
export class DocumentsEditorComponent {
  readonly documents = model<DocDraft[]>([]);
  readonly mimeTypes = input<MimeOption[]>([]);
  readonly eidasEnabled = input(false);
  readonly editing = input(false);
  /** Ids of document templates referenced by saved validation rules. */
  readonly linkedIds = input<Set<string>>(new Set());

  readonly uid = `docs-${++editorSeq}`;
  get linkedMessage() {
    return DOC_LINKED_MESSAGE;
  }
  get oneEidasMessage() {
    return ONE_EIDAS_DOC_MESSAGE;
  }
  readonly menuOpen = signal(false);
  readonly blocked = signal<string | null>(null);
  private readonly touched = signal<Set<string>>(new Set());
  readonly hasEidas = computed(() => this.documents().some((d) => d.type === 'EIDAS'));

  typeLabel(d: DocDraft): string {
    return DOCUMENT_TYPE_LABELS[d.type] ?? d.type;
  }

  mimeLabel(id: string): string {
    return this.mimeTypes().find((m) => m.id === id)?.value ?? '';
  }

  touch(key: string): void {
    this.touched.update((s) => new Set(s).add(key));
  }

  showNameError(d: DocDraft): boolean {
    return this.touched().has(d.key) && !d.name.trim();
  }

  errors(d: DocDraft): string[] {
    return docErrors(d);
  }

  changed(): void {
    this.documents.set([...this.documents()]);
  }

  addUpload(): void {
    this.menuOpen.set(false);
    this.documents.set([...this.documents(), newUploadDoc()]);
  }

  addEidas(): void {
    this.menuOpen.set(false);
    if (this.hasEidas()) {
      return;
    }
    this.documents.set([...this.documents(), newEidasDoc(this.mimeTypes())]);
  }

  remove(d: DocDraft): void {
    if (d.id && this.linkedIds().has(d.id)) {
      this.blocked.set(d.key);
      return;
    }
    this.blocked.set(null);
    this.documents.set(this.documents().filter((x) => x.key !== d.key));
  }

  /** Marks every name as touched so the mandatory messages show (on a save attempt). */
  touchAll(): void {
    this.touched.set(new Set(this.documents().map((d) => d.key)));
  }
}
