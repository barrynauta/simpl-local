import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, input, output, signal } from '@angular/core';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { firstValueFrom } from 'rxjs';
import type { OnboardingTemplateResponse } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { AddAttributeDialogComponent, type AddAttributeData, type CatalogueAttribute } from '../shared/add-attribute-dialog.component';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { FeedbackComponent } from '../shared/feedback.component';
import { IdentityAttributeCatalogueService } from '../shared/identity-attribute-catalogue.service';
import { ModalService } from '../shared/modal.service';

/** Identity Attributes tab of a template (SIMPL-8227, REG-016). */
@Component({
  selector: 'app-template-attributes',
  imports: [EuiButtonComponent, ErrorMessageComponent, FeedbackComponent],
  templateUrl: './template-attributes.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TemplateAttributesComponent implements OnInit {
  readonly template = input.required<OnboardingTemplateResponse>();
  readonly idPrefix = input('attrs');
  readonly codesChange = output<string[]>();

  protected readonly loading = signal(true);
  protected readonly saved = signal<string[]>([]);
  protected readonly editing = signal(false);
  protected readonly draft = signal<string[]>([]);
  protected readonly catalogue = signal<CatalogueAttribute[]>([]);
  protected readonly catalogueError = signal<ParsedProblem | null>(null);
  protected readonly error = signal<ParsedProblem | null>(null);
  protected readonly feedback = signal<string | null>(null);
  protected readonly busy = signal(false);
  protected readonly names = computed(() => new Map(this.catalogue().map((a) => [a.code, a.name])));

  private readonly api = inject(ApiService);
  private readonly modal = inject(ModalService);
  private readonly catalogueService = inject(IdentityAttributeCatalogueService);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    void this.loadCatalogue();
    await this.loadSaved();
  }

  protected name(code: string): string {
    return this.names().get(code) ?? code;
  }

  protected startEdit(): void {
    this.draft.set([...this.saved()]);
    this.error.set(null);
    this.feedback.set(null);
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
    this.error.set(null);
  }

  protected async openAdd(): Promise<void> {
    const assigned = new Set(this.draft());
    const available = this.catalogue().filter((a) => !assigned.has(a.code));
    const ref = this.modal.open<string[], AddAttributeData>(AddAttributeDialogComponent, { available });
    const codes = await firstValueFrom(ref.closed);
    if (codes && codes.length > 0) {
      this.draft.update((current) => [...current, ...codes.filter((c) => !current.includes(c))]);
    }
  }

  protected remove(code: string): void {
    this.draft.update((current) => current.filter((c) => c !== code));
  }

  protected async save(): Promise<void> {
    this.busy.set(true);
    this.error.set(null);
    this.feedback.set(null);
    try {
      await firstValueFrom(
        this.api.templates().updateOnboardingProcedureTemplateIdentityAttributes(this.template().id, this.draft().map((code) => ({ code }))),
      );
      this.editing.set(false);
      this.feedback.set('The identity attributes have been saved.');
      await this.loadSaved();
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.busy.set(false);
    }
  }

  private async loadSaved(): Promise<void> {
    this.loading.set(true);
    try {
      const list = await firstValueFrom(this.api.templates().getOnboardingProcedureTemplateIdentityAttributes(this.template().id));
      this.saved.set((list ?? []).map((a) => a.code));
    } catch {
      this.saved.set((this.template().identityAttributes ?? []).map((a) => a.code));
    } finally {
      this.loading.set(false);
      this.codesChange.emit(this.saved());
    }
  }

  private async loadCatalogue(): Promise<void> {
    try {
      this.catalogue.set(await this.catalogueService.load());
    } catch (error: unknown) {
      this.catalogueError.set(parseProblem(error));
    }
  }
}
