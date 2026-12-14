import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, input, output, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import { EuiTextareaComponent } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import type { DocumentType, EidasAttribute, ExpirationTimeframeTimeUnit, MimeType, OnboardingTemplateResponse, ParticipantType } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { DOCUMENT_TYPE_LABELS, UNIT_LABELS, yesNo } from '../shared/format';
import { handleTabKeydown } from '../shared/tabs';
import { DocumentsEditorComponent } from './documents-editor.component';
import { RulesTabComponent } from './rules-tab.component';
import { TemplateAttributesComponent } from './template-attributes.component';
import {
  type DocumentDraft,
  type GeneralDraft,
  TEMPLATE_TEXTS,
  documentDraft,
  documentValid,
  generalDraft,
  generalErrors,
  newDocumentDraft,
  templateBody,
} from './template-model';

type InnerTab = 'documents' | 'rules' | 'attributes';

/** One participant type: create or show and edit its onboarding procedure template. */
@Component({
  selector: 'app-template-editor',
  imports: [
    FormsModule,
    NgTemplateOutlet,
    EuiButtonComponent,
    EuiInputTextComponent,
    EuiSelectComponent,
    EuiTextareaComponent,
    DocumentsEditorComponent,
    ErrorMessageComponent,
    FeedbackComponent,
    RulesTabComponent,
    TemplateAttributesComponent,
  ],
  templateUrl: './template-editor.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TemplateEditorComponent implements OnInit {
  readonly participantType = input.required<ParticipantType>();
  readonly template = input<OnboardingTemplateResponse | undefined>(undefined);
  readonly mimeTypes = input<readonly MimeType[]>([]);
  readonly eidasAttributes = input<readonly EidasAttribute[]>([]);
  readonly eidasEnabled = input(false);
  readonly saved = output();

  protected readonly texts = TEMPLATE_TEXTS;
  protected readonly unitLabels = UNIT_LABELS;
  protected readonly typeLabels = DOCUMENT_TYPE_LABELS;
  protected readonly units: readonly ExpirationTimeframeTimeUnit[] = ['HOUR', 'DAY', 'YEAR'];
  protected readonly yesNo = yesNo;
  protected readonly innerTabs: readonly { key: InnerTab; label: string }[] = [
    { key: 'documents', label: 'Documents' },
    { key: 'rules', label: 'Rules' },
    { key: 'attributes', label: 'Identity Attributes' },
  ];

  protected readonly creating = signal(false);
  protected readonly editingGeneral = signal(false);
  protected readonly general = signal<GeneralDraft>(generalDraft());
  protected readonly generalAttempted = signal(false);
  protected readonly innerIndex = signal(0);
  protected readonly docsEditing = signal(false);
  protected readonly docDrafts = signal<DocumentDraft[]>([]);
  protected readonly docsAttempted = signal(false);
  protected readonly attributeCodes = signal<string[]>([]);
  protected readonly busy = signal(false);
  protected readonly error = signal<ParsedProblem | null>(null);
  protected readonly feedback = signal<string | null>(null);

  protected readonly prefix = computed(() => (this.participantType().value ?? this.participantType().id ?? 'type').toLowerCase());
  protected readonly generalErrs = computed(() => generalErrors(this.general()));
  protected readonly savedEidas = computed(() => (this.template()?.documentTemplates ?? []).some((d) => d.type === 'EIDAS'));
  protected readonly eidasInDrafts = computed(() => this.savedEidas() || this.docDrafts().some((d) => d.type === 'EIDAS'));
  protected readonly mimeLabels = computed(() => new Map(this.mimeTypes().map((m) => [m.id ?? '', m.value ?? ''])));

  private readonly api = inject(ApiService);
  private removedDocs: DocumentDraft[] = [];

  ngOnInit(): void {
    this.general.set(generalDraft(this.template()));
    this.attributeCodes.set((this.template()?.identityAttributes ?? []).map((a) => a.code));
  }

  protected innerTabId(key: InnerTab): string {
    return `${this.prefix()}-inner-tab-${key}`;
  }

  protected innerPanelId(key: InnerTab): string {
    return `${this.prefix()}-inner-panel-${key}`;
  }

  protected selectInner(index: number): void {
    this.innerIndex.set(index);
  }

  protected onInnerKeydown(event: KeyboardEvent): void {
    handleTabKeydown(
      event,
      this.innerTabs.map((t) => this.innerTabId(t.key)),
      this.innerIndex(),
      (i) => {
        this.selectInner(i);
      },
    );
  }

  protected fieldId(name: string): string {
    return `${this.prefix()}-${name}`;
  }

  protected patchGeneral(patch: Partial<GeneralDraft>): void {
    this.general.update((g) => ({ ...g, ...patch }));
  }

  protected setTimeframe(value: unknown): void {
    const parsed = typeof value === 'number' ? value : Number(value);
    this.patchGeneral({ expirationTimeframe: value === '' || value === null || Number.isNaN(parsed) ? null : parsed });
  }

  protected startCreate(): void {
    this.general.set(generalDraft());
    this.docDrafts.set([]);
    this.generalAttempted.set(false);
    this.docsAttempted.set(false);
    this.error.set(null);
    this.feedback.set(null);
    this.creating.set(true);
  }

  protected cancelCreate(): void {
    this.creating.set(false);
    this.error.set(null);
  }

  protected startEditGeneral(): void {
    this.general.set(generalDraft(this.template()));
    this.generalAttempted.set(false);
    this.error.set(null);
    this.feedback.set(null);
    this.editingGeneral.set(true);
  }

  protected cancelEditGeneral(): void {
    this.editingGeneral.set(false);
    this.error.set(null);
  }

  protected startEditDocs(): void {
    this.docDrafts.set((this.template()?.documentTemplates ?? []).map((d) => documentDraft(d)));
    this.removedDocs = [];
    this.docsAttempted.set(false);
    this.error.set(null);
    this.feedback.set(null);
    this.docsEditing.set(true);
  }

  protected cancelEditDocs(): void {
    this.docsEditing.set(false);
    this.removedDocs = [];
    this.error.set(null);
  }

  protected docsChanged(): void {
    this.docDrafts.update((list) => [...list]);
  }

  protected addDocument(type: DocumentType): void {
    this.docDrafts.update((list) => [...list, newDocumentDraft(type, this.mimeTypes())]);
  }

  protected removeDocument(draft: DocumentDraft): void {
    if (draft.id) {
      this.removedDocs.push(draft);
    }
    this.docDrafts.update((list) => list.filter((d) => d.key !== draft.key));
  }

  protected attributesChanged(codes: string[]): void {
    this.attributeCodes.set(codes);
  }

  protected async create(): Promise<void> {
    this.generalAttempted.set(true);
    this.docsAttempted.set(true);
    if (Object.keys(this.generalErrs()).length > 0 || !this.docDrafts().every((d) => documentValid(d))) {
      return;
    }
    const participantTypeId = this.participantType().id;
    if (!participantTypeId) {
      return;
    }
    await this.run(async () => {
      await firstValueFrom(
        this.api.templates().createOnboardingTemplate(
          templateBody({ participantTypeId, general: this.general(), documents: this.docDrafts(), identityAttributeCodes: [] }),
        ),
      );
      this.creating.set(false);
      this.feedback.set('The onboarding procedure has been created.');
    });
  }

  protected async saveGeneral(): Promise<void> {
    this.generalAttempted.set(true);
    if (Object.keys(this.generalErrs()).length > 0) {
      return;
    }
    await this.put(this.general(), (this.template()?.documentTemplates ?? []).map((d) => documentDraft(d)), () => {
      this.editingGeneral.set(false);
      this.feedback.set('The onboarding procedure has been saved.');
    });
  }

  protected async saveDocuments(): Promise<void> {
    this.docsAttempted.set(true);
    if (!this.docDrafts().every((d) => documentValid(d))) {
      return;
    }
    await this.put(generalDraft(this.template()), this.docDrafts(), () => {
      this.docsEditing.set(false);
      this.removedDocs = [];
      this.feedback.set('The documents have been saved.');
    });
  }

  private restoreRemoved(documents: readonly DocumentDraft[], problem?: ParsedProblem): void {
    this.error.set(
      problem ? { ...problem, message: TEMPLATE_TEXTS.linkedToRules } : { status: 200, type: '', message: TEMPLATE_TEXTS.linkedToRules },
    );
    if (documents.length > 0) {
      const restored = [...documents];
      this.removedDocs = this.removedDocs.filter((d) => !restored.includes(d));
      this.docDrafts.update((list) => [...restored, ...list]);
    }
  }

  private async put(general: GeneralDraft, documents: readonly DocumentDraft[], onSuccess: () => void): Promise<void> {
    const template = this.template();
    const participantTypeId = this.participantType().id ?? template?.participantType.id;
    if (!template || !participantTypeId) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.feedback.set(null);
    try {
      const saved = await firstValueFrom(
        this.api.templates().updateOnboardingTemplate(
          template.id,
          templateBody({ id: template.id, participantTypeId, general, documents, identityAttributeCodes: this.attributeCodes() }),
        ),
      );
      // REG-014: a 2xx answer that still holds a removed document means the backend kept it (linked to rules).
      const keptIds = new Set((saved?.documentTemplates ?? []).map((d) => d.id));
      const kept = this.removedDocs.filter((d) => d.id !== undefined && keptIds.has(d.id));
      if (kept.length > 0) {
        this.restoreRemoved(kept);
        this.saved.emit();
        return;
      }
      onSuccess();
      this.saved.emit();
    } catch (error: unknown) {
      const problem = parseProblem(error);
      if (problem.status === 422 || problem.status === 409) {
        // REG-014: the document stays and the page says why.
        this.restoreRemoved(this.removedDocs, problem);
      } else {
        this.error.set(problem);
      }
    } finally {
      this.busy.set(false);
    }
  }

  private async run(action: () => Promise<void>): Promise<void> {
    this.busy.set(true);
    this.error.set(null);
    this.feedback.set(null);
    try {
      await action();
      this.saved.emit();
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }
}
