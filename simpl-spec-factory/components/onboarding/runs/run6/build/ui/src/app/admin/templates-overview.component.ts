import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { DOCUMENT_TYPE_LABELS, participantTypeLabel, TIME_UNIT_LABELS } from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { TabDef, tabId, tabPanelId, TabsComponent } from '../shared/tabs.component';

export const TEMPLATES_BASE = '/onboarding/administration/management/onboarding-procedures';

export interface ParticipantTypeLike {
  id?: string;
  value?: string;
  label?: string;
}

export interface DocumentTemplateLike {
  id?: string;
  name?: string;
  description?: string;
  mandatory?: boolean;
  type?: string;
  mimeType?: { id?: string; value?: string; description?: string };
}

export interface TemplateLike {
  id?: string;
  participantType?: ParticipantTypeLike;
  description?: string;
  documentTemplates?: DocumentTemplateLike[];
  identityAttributes?: { code?: string }[];
  expirationTimeframe?: number;
  expirationTimeframeTimeUnit?: string;
  applicationInstructions?: string;
  updateTimestamp?: string;
}

/** T2IAA_M: one tab per participant type with its onboarding procedure template, or a define button. */
@Component({
  selector: 'app-templates-overview',
  imports: [RouterLink, ErrorAlertComponent, MessageComponent, TabsComponent, ...EUI_BUTTON],
  template: `
    <section class="app-page" aria-labelledby="templates-title">
      <h1 id="templates-title">Onboarding procedure templates</h1>
      <p>Each participant type has at most one onboarding procedure template. Select a participant type to see or define it.</p>
      <app-message [text]="message" />
      <app-error-alert [error]="error()" prefix="The onboarding procedure templates could not be loaded." />
      @if (loading()) {
        <p>Loading...</p>
      } @else if (types().length > 0) {
        <app-tabs [tabs]="tabs()" prefix="pt" label="Participant types" [(selected)]="selected" />
        @for (pt of types(); track pt.id) {
          <div role="tabpanel" class="app-tabpanel" [id]="panelId(pt.id!)" [attr.aria-labelledby]="tabIdOf(pt.id!)"
            [hidden]="selected() !== pt.id" tabindex="0">
            @if (templateFor(pt); as t) {
              <h2>Onboarding procedure for {{ label(pt) }}</h2>
              <dl class="app-dl">
                <dt>Participant type</dt>
                <dd>{{ label(pt) }}</dd>
                @if (t.description) {
                  <dt>Description</dt>
                  <dd>{{ t.description }}</dd>
                }
                <dt>Expiration timeframe</dt>
                <dd>{{ t.expirationTimeframe }} {{ unitLabels[t.expirationTimeframeTimeUnit ?? ''] || t.expirationTimeframeTimeUnit }}</dd>
                <dt>Identity attributes</dt>
                <dd>{{ (t.identityAttributes ?? []).length }}</dd>
                @if (t.applicationInstructions) {
                  <dt>Application instructions</dt>
                  <dd class="app-pre">{{ t.applicationInstructions }}</dd>
                }
              </dl>
              <h3 [id]="'pt-docs-title-' + pt.id">Documents to submit</h3>
              @if ((t.documentTemplates ?? []).length > 0) {
                <table class="app-table" [attr.aria-labelledby]="'pt-docs-title-' + pt.id">
                  <thead>
                    <tr>
                      <th scope="col">Document Name</th>
                      <th scope="col">Document Description</th>
                      <th scope="col">MIME type</th>
                      <th scope="col">Mandatory</th>
                      <th scope="col">Document Type</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (d of t.documentTemplates; track $index) {
                      <tr>
                        <td>{{ d.name }}</td>
                        <td>{{ d.description }}</td>
                        <td>{{ mimeValue(d) }}</td>
                        <td>{{ d.mandatory ? 'Yes' : 'No' }}</td>
                        <td>{{ docTypeLabels[d.type ?? ''] || d.type }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              } @else {
                <p>No documents are defined.</p>
              }
              <a euiButton euiPrimary [routerLink]="[base, t.id]" [attr.aria-label]="'View details of the onboarding procedure for ' + label(pt)">View details</a>
            } @else {
              <h2>{{ label(pt) }}</h2>
              <p>No onboarding procedure is defined for this participant type yet.</p>
              <a euiButton euiPrimary [routerLink]="[base, 'new', pt.id]">Define Onboarding Procedure</a>
            }
          </div>
        }
      } @else if (!error()) {
        <p>No participant types are available.</p>
      }
    </section>
  `,
})
export class TemplatesOverviewComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute, { optional: true });
  /** Shown after a template was created (SIMPL-4747 AC6). */
  readonly message = (history.state?.message as string) ?? '';
  get docTypeLabels() {
    return DOCUMENT_TYPE_LABELS;
  }
  get base() {
    return TEMPLATES_BASE;
  }
  get unitLabels() {
    return TIME_UNIT_LABELS;
  }
  readonly types = signal<ParticipantTypeLike[]>([]);
  readonly templates = signal<TemplateLike[]>([]);
  readonly loading = signal(true);
  readonly error = signal<UiError | null>(null);
  readonly selected = signal('');
  /** MIME type values by id, read only when a document template carries the id without the value. */
  private readonly mimeValues = signal<Record<string, string>>({});
  readonly tabs = computed<TabDef[]>(() => this.types().map((t) => ({ id: t.id ?? '', label: this.label(t) })));

  async ngOnInit(): Promise<void> {
    try {
      const [types, templates] = await Promise.all([
        firstValueFrom(this.api.management.participantTypes.getParticipantTypes()),
        firstValueFrom(this.api.management.templates.getOnboardingTemplates()),
      ]);
      const list = ((types ?? []) as ParticipantTypeLike[]).filter((t) => !!t.id);
      this.types.set(list);
      const tpls = (templates ?? []) as TemplateLike[];
      this.templates.set(tpls);
      // The tab of the participant type passed in the URL (after creating its template) or the first one.
      const wanted = this.route?.snapshot.queryParamMap.get('participantType');
      this.selected.set(list.find((t) => t.id === wanted)?.id ?? list[0]?.id ?? '');
      if (tpls.some((t) => (t.documentTemplates ?? []).some((d) => d.mimeType?.id && !d.mimeType.value))) {
        void this.loadMimeValues();
      }
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.loading.set(false);
    }
  }

  private async loadMimeValues(): Promise<void> {
    try {
      const res = await firstValueFrom(this.api.management.mimeTypes.getAllMimeTypes(0, 1000));
      const map: Record<string, string> = {};
      for (const m of res?.content ?? []) {
        map[m.id] = m.value;
      }
      this.mimeValues.set(map);
    } catch {
      // The MIME id stays hidden; the rest of the summary is still useful.
    }
  }

  /** The MIME type value (for example application/pdf), never only its description or id. */
  mimeValue(d: DocumentTemplateLike): string {
    const m = d.mimeType;
    return m?.value || (m?.id ? this.mimeValues()[m.id] ?? '' : '');
  }

  label(pt: ParticipantTypeLike): string {
    return participantTypeLabel(pt);
  }

  templateFor(pt: ParticipantTypeLike): TemplateLike | undefined {
    return this.templates().find(
      (t) => t.participantType?.id === pt.id || (!!pt.value && t.participantType?.value === pt.value),
    );
  }

  tabIdOf(id: string): string {
    return tabId('pt', id);
  }

  panelId(id: string): string {
    return tabPanelId('pt', id);
  }
}
