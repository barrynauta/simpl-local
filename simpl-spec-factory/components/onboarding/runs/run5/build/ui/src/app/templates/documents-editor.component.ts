import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import type { DocumentType, MimeType } from '../../generated/onboarding-v1';
import { DOCUMENT_TYPE_LABELS } from '../shared/format';
import { type DocumentDraft, TEMPLATE_TEXTS, documentErrors } from './template-model';

/** Document template forms with the "Add Documents" menu (SIMPL-20517, 20516, 8887, REG-005, REG-015). */
@Component({
  selector: 'app-documents-editor',
  imports: [FormsModule, EuiButtonComponent, EuiInputTextComponent, EuiSelectComponent],
  templateUrl: './documents-editor.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DocumentsEditorComponent {
  readonly drafts = input.required<readonly DocumentDraft[]>();
  readonly mimeTypes = input<readonly MimeType[]>([]);
  readonly eidasEnabled = input(false);
  /** True when the saved template, or the list being edited, already has an eIDAS document. */
  readonly eidasPresent = input(false);
  readonly idPrefix = input('docs');
  readonly showAllErrors = input(false);
  readonly changed = output();
  readonly add = output<DocumentType>();
  readonly remove = output<DocumentDraft>();

  protected readonly texts = TEMPLATE_TEXTS;
  protected readonly typeLabels = DOCUMENT_TYPE_LABELS;
  protected readonly menuOpen = signal(false);
  protected readonly menuId = computed(() => `${this.idPrefix()}-add-menu`);
  protected readonly errors = documentErrors;
  private readonly touched = signal<ReadonlySet<string>>(new Set());

  protected fieldId(draft: DocumentDraft, field: string): string {
    return `${this.idPrefix()}-${draft.key}-${field}`;
  }

  protected showError(draft: DocumentDraft): boolean {
    return this.showAllErrors() || this.touched().has(draft.key) || draft.name === '';
  }

  protected markTouched(draft: DocumentDraft): void {
    this.touched.update((current) => new Set(current).add(draft.key));
  }

  protected update(draft: DocumentDraft, patch: Partial<DocumentDraft>): void {
    Object.assign(draft, patch);
    this.changed.emit();
  }

  protected onMandatoryChange(draft: DocumentDraft, event: Event): void {
    const target = event.target;
    if (target instanceof HTMLInputElement) {
      this.update(draft, { mandatory: target.checked });
    }
  }

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  protected choose(type: DocumentType): void {
    if (type === 'EIDAS' && this.eidasPresent()) {
      return;
    }
    this.menuOpen.set(false);
    this.add.emit(type);
  }

  protected onMenuKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      this.menuOpen.set(false);
    }
  }
}
