import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import {
  OnboardingTemplateResponse,
  OnboardingTemplatesService,
  ParticipantType,
  ParticipantTypesService,
} from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { DOCUMENT_TYPE_LABELS, MIME_TYPES_PAGE, TEMPLATES_PAGE, TIME_UNIT_LABELS, participantTypeLabel } from '../../core/domain';
import { ModalComponent } from '../../shared/modal';

export const NO_PROCEDURE_TEXT = 'No onboarding procedure is defined for this participant type.';

/** Onboarding procedure templates summary, one tab per participant type (SIMPL-4746, 4747, 246/AC3). */
@Component({
  selector: 'app-template-list',
  imports: [RouterLink, ...EUI_BUTTON, ModalComponent],
  template: `
    <section class="page-card">
      <h1>Onboarding procedures</h1>
      <div class="toolbar"><a [routerLink]="mimePath">Manage MIME types</a></div>
      @if (loading()) {
        <p class="note">Loading...</p>
      } @else {
        <nav class="tabs" role="tablist">
          @for (pt of types(); track pt.id) {
            <button type="button" role="tab" [attr.aria-selected]="selected()?.id === pt.id" (click)="selectedId.set(pt.id ?? '')" [attr.data-testid]="'pt-tab-' + pt.value">
              {{ ptLabel(pt) }}
            </button>
          }
        </nav>
        @if (selected(); as pt) {
          @if (templateFor(pt); as t) {
            <div data-testid="template-summary">
              <dl class="props">
                <dt>Participant type</dt>
                <dd>{{ ptLabel(pt) }}</dd>
                <dt>Expiration timeframe</dt>
                <dd data-testid="template-expiration">{{ t.expirationTimeframe }} {{ unitLabel(t.expirationTimeframeTimeUnit) }}</dd>
                <dt>Identity attributes</dt>
                <dd>{{ attrCodes(t) || 'none' }}</dd>
              </dl>
              @if (t.applicationInstructions) {
                <h3>Application instructions</h3>
                <div class="plain-text" data-testid="template-instructions">{{ t.applicationInstructions }}</div>
              }
              <h3>Documents</h3>
              @if (!t.documentTemplates?.length) {
                <p class="empty">No documents are defined.</p>
              } @else {
                <table class="data-table">
                  <thead><tr><th>Name</th><th>Description</th><th>MIME type</th><th>Type</th><th>Mandatory</th></tr></thead>
                  <tbody>
                    @for (d of t.documentTemplates; track d.id) {
                      <tr data-testid="template-document-row">
                        <td>{{ d.name }}</td>
                        <td class="plain-text">{{ d.description }}</td>
                        <td>{{ d.mimeType?.value }}</td>
                        <td>{{ docType(d.type) }}</td>
                        <td>{{ d.mandatory ? 'Yes' : 'No' }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              }
              <div class="toolbar">
                <a euiButton euiPrimary [routerLink]="[base, t.id]" data-testid="template-edit">Edit</a>
                <button euiButton euiDanger euiOutline type="button" (click)="toDelete.set(t)" data-testid="template-delete">Delete</button>
              </div>
            </div>
          } @else {
            <p class="empty" data-testid="no-procedure">{{ noProcedure }}</p>
            <a euiButton euiPrimary [routerLink]="[base, 'new']" [queryParams]="{ participantType: pt.id }" data-testid="template-define">Define Onboarding Procedure</a>
          }
        }
      }
    </section>

    <app-modal [open]="!!toDelete()" title="Delete the onboarding procedure" testId="confirm-delete" (dismissed)="toDelete.set(null)">
      <p>Do you want to delete the onboarding procedure template for {{ ptLabel(toDelete()?.participantType) }}?</p>
      <div class="toolbar toolbar--end">
        <button euiButton euiSecondary type="button" (click)="toDelete.set(null)" data-testid="confirm-cancel">Cancel</button>
        <button euiButton euiDanger type="button" (click)="remove()" data-testid="confirm-ok">Delete</button>
      </div>
    </app-modal>
  `,
})
export class TemplateListPage implements OnInit {
  private readonly templatesApi = inject(OnboardingTemplatesService);
  private readonly typesApi = inject(ParticipantTypesService);
  private readonly messages = inject(MessagesService);
  protected readonly router = inject(Router);

  protected readonly base = TEMPLATES_PAGE;
  protected readonly mimePath = MIME_TYPES_PAGE;
  protected readonly noProcedure = NO_PROCEDURE_TEXT;
  protected readonly loading = signal(true);
  protected readonly types = signal<ParticipantType[]>([]);
  protected readonly templates = signal<OnboardingTemplateResponse[]>([]);
  protected readonly selectedId = signal('');
  protected readonly toDelete = signal<OnboardingTemplateResponse | null>(null);
  protected readonly selected = computed(() => this.types().find((t) => t.id === this.selectedId()) ?? this.types()[0] ?? null);

  async ngOnInit(): Promise<void> {
    await this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    try {
      const [types, templates] = await Promise.all([
        firstValueFrom(this.typesApi.getParticipantTypes()),
        firstValueFrom(this.templatesApi.getOnboardingTemplates()),
      ]);
      const list = [...(types ?? [])];
      // A template whose participant type is not in the list still gets a tab.
      for (const t of templates ?? []) {
        if (t.participantType?.id && !list.some((p) => p.id === t.participantType?.id)) list.push(t.participantType);
      }
      this.types.set(list);
      this.templates.set(templates ?? []);
    } catch (e) {
      this.messages.problem(e);
    } finally {
      this.loading.set(false);
    }
  }

  templateFor(pt: ParticipantType): OnboardingTemplateResponse | undefined {
    return this.templates().find((t) => t.participantType?.id === pt.id || (!!pt.value && t.participantType?.value === pt.value));
  }

  ptLabel(pt: ParticipantType | undefined | null): string {
    return participantTypeLabel(pt);
  }

  unitLabel(u: string | undefined): string {
    return TIME_UNIT_LABELS[u ?? ''] ?? u ?? '';
  }

  docType(t: string | undefined): string {
    return DOCUMENT_TYPE_LABELS[t ?? 'UPLOAD'] ?? t ?? '';
  }

  attrCodes(t: OnboardingTemplateResponse): string {
    return (t.identityAttributes ?? []).map((a) => a.code).join(', ');
  }

  async remove(): Promise<void> {
    const t = this.toDelete();
    this.toDelete.set(null);
    if (!t?.id) return;
    try {
      await firstValueFrom(this.templatesApi.deleteOnboardingTemplate(t.id));
      this.messages.success('The onboarding procedure template has been deleted.');
      await this.load();
    } catch (e) {
      this.messages.problem(e);
    }
  }
}
