import { ChangeDetectionStrategy, Component, type OnInit, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import type { EidasAttribute, MimeType, OnboardingTemplateResponse, ParticipantType } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { APP_CONFIG } from '../core/config';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { handleTabKeydown } from '../shared/tabs';
import { TemplateEditorComponent } from './template-editor.component';

/** Fixed order of the four participant types (D33); labels come from GET /participantTypes. */
const TYPE_ORDER = ['CONSUMER', 'DATA_PROVIDER', 'INFRASTRUCTURE_PROVIDER', 'APPLICATION_PROVIDER'];

/** T2IAA_M: one tab per participant type (SIMPL-4746, 4747, REG-007). */
@Component({
  selector: 'app-templates-page',
  imports: [ErrorMessageComponent, TemplateEditorComponent],
  templateUrl: './templates-page.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TemplatesPageComponent implements OnInit {
  protected readonly config = inject(APP_CONFIG);
  protected readonly loading = signal(true);
  protected readonly error = signal<ParsedProblem | null>(null);
  protected readonly types = signal<ParticipantType[]>([]);
  protected readonly templates = signal<OnboardingTemplateResponse[]>([]);
  protected readonly mimeTypes = signal<MimeType[]>([]);
  protected readonly eidasAttributes = signal<EidasAttribute[]>([]);
  protected readonly selectedIndex = signal(0);
  protected readonly tabIds = computed(() => this.types().map((t) => this.tabId(t)));
  private readonly api = inject(ApiService);

  ngOnInit(): void {
    void this.initialise();
  }

  private async initialise(): Promise<void> {
    try {
      const [types, templates] = await Promise.all([
        firstValueFrom(this.api.participantTypes().getParticipantTypes()),
        firstValueFrom(this.api.templates().getOnboardingTemplates()),
      ]);
      this.types.set(
        [...(types ?? [])].sort((a, b) => TYPE_ORDER.indexOf(a.value ?? '') - TYPE_ORDER.indexOf(b.value ?? '')),
      );
      this.templates.set(templates ?? []);
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    } finally {
      this.loading.set(false);
    }
    void this.loadMimeTypes();
    if (this.config.eidasEnabled) {
      void this.loadEidasAttributes();
    }
  }

  protected tabId(type: ParticipantType): string {
    return `type-tab-${type.value ?? type.id ?? ''}`;
  }

  protected panelId(type: ParticipantType): string {
    return `type-panel-${type.value ?? type.id ?? ''}`;
  }

  protected templateFor(type: ParticipantType): OnboardingTemplateResponse | undefined {
    return this.templates().find((t) => (type.id && t.participantType.id === type.id) || t.participantType.value === type.value);
  }

  protected select(index: number): void {
    this.selectedIndex.set(index);
  }

  protected onKeydown(event: KeyboardEvent): void {
    handleTabKeydown(event, this.tabIds(), this.selectedIndex(), (i) => {
      this.select(i);
    });
  }

  protected async reloadTemplates(): Promise<void> {
    try {
      this.templates.set((await firstValueFrom(this.api.templates().getOnboardingTemplates())) ?? []);
    } catch (error: unknown) {
      this.error.set(parseProblem(error));
    }
  }

  private async loadMimeTypes(): Promise<void> {
    try {
      const page = await firstValueFrom(this.api.mimeTypes().getAllMimeTypes(0, 1000));
      this.mimeTypes.set(page?.content ?? []);
    } catch {
      this.mimeTypes.set([]);
    }
  }

  private async loadEidasAttributes(): Promise<void> {
    try {
      this.eidasAttributes.set((await firstValueFrom(this.api.eidasAttributes().getEidasAttributes())) ?? []);
    } catch {
      this.eidasAttributes.set([]);
    }
  }
}
