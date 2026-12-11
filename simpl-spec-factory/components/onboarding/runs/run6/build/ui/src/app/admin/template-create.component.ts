import { Component, computed, inject, input, OnInit, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { EUI_TEXTAREA } from '@eui/components/eui-textarea';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { APP_CONFIG } from '../core/config';
import { participantTypeLabel, TIME_UNIT_LABELS } from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent } from '../shared/error-alert.component';
import { DocumentsEditorComponent } from './documents-editor.component';
import { DocDraft, docErrors, docToApi, MimeOption } from './template-model';
import { ParticipantTypeLike, TEMPLATES_BASE } from './templates-overview.component';

/** T2IAA_M: define the onboarding procedure template of a participant type. */
@Component({
  selector: 'app-template-create',
  imports: [
    FormsModule,
    RouterLink,
    ErrorAlertComponent,
    DocumentsEditorComponent,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_SELECT,
    ...EUI_TEXTAREA,
  ],
  template: `
    <section class="app-page" aria-labelledby="template-create-title">
      <p><a [routerLink]="base">Back to the onboarding procedure templates</a></p>
      <h1 id="template-create-title">Define the onboarding procedure{{ ptLabel() ? ' for ' + ptLabel() : '' }}</h1>
      <app-error-alert [error]="loadError()" prefix="The data needed to define the onboarding procedure could not be loaded." />
      <app-error-alert [error]="saveError()" prefix="The onboarding procedure could not be saved." />
      @if (!loadError() && pt()) {
        <form (ngSubmit)="save()" novalidate>
          <section class="app-card" aria-labelledby="details-title">
            <h2 id="details-title">Details</h2>
            <div class="app-field-row">
              <div class="app-field">
                <label for="tpl-timeframe">Expiration timeframe <span class="app-required" aria-hidden="true">*</span></label>
                <input euiInputText id="tpl-timeframe" name="timeframe" type="number" min="1" max="1000" required aria-required="true"
                  [(ngModel)]="timeframe" />
              </div>
              <div class="app-field">
                <label for="tpl-unit">Time unit <span class="app-required" aria-hidden="true">*</span></label>
                <select euiSelect ariaLabel="Time unit" id="tpl-unit" name="unit" required aria-required="true" [(ngModel)]="timeUnit">
                  @for (u of units; track u) { <option [value]="u">{{ unitLabels[u] }}</option> }
                </select>
              </div>
            </div>
            <div class="app-field">
              <label for="tpl-instructions">Application instructions</label>
              <textarea euiTextArea id="tpl-instructions" name="instructions" rows="5" maxlength="5000" [(ngModel)]="instructions"></textarea>
            </div>
          </section>
          <section class="app-card" aria-labelledby="documents-title">
            <h2 id="documents-title">Documents</h2>
            <app-documents-editor [editing]="true" [(documents)]="documents" [mimeTypes]="mimeTypes()" [eidasEnabled]="eidasEnabled" />
          </section>
          @if (attempted() && problems().length > 0) {
            <div role="alert">
              <ul class="app-field-error">
                @for (p of problems(); track p) { <li>{{ p }}</li> }
              </ul>
            </div>
          }
          <div class="app-actions">
            <button euiButton euiPrimary type="submit" [disabled]="busy()">Save</button>
            <a euiButton euiSecondary euiOutline [routerLink]="base">Cancel</a>
          </div>
        </form>
      }
    </section>
  `,
})
export class TemplateCreateComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly eidasEnabled = inject(APP_CONFIG).eidasEnabled;
  readonly participantTypeId = input.required<string>();
  readonly editor = viewChild(DocumentsEditorComponent);

  get base() {

    return TEMPLATES_BASE;

  }
  readonly units = ['HOUR', 'DAY', 'YEAR'];
  get unitLabels() {
    return TIME_UNIT_LABELS;
  }
  readonly pt = signal<ParticipantTypeLike | null>(null);
  readonly mimeTypes = signal<MimeOption[]>([]);
  readonly loadError = signal<UiError | null>(null);
  readonly saveError = signal<UiError | null>(null);
  readonly busy = signal(false);
  readonly attempted = signal(false);
  readonly documents = signal<DocDraft[]>([]);
  readonly ptLabel = computed(() => (this.pt() ? participantTypeLabel(this.pt()) : ''));
  timeframe: number | null = 30;
  timeUnit = 'DAY';
  instructions = '';

  readonly problems = computed(() => {
    const out: string[] = [];
    this.documents().forEach((d, i) => docErrors(d).forEach((e) => out.push(`Document ${i + 1}: ${e}`)));
    return out;
  });

  async ngOnInit(): Promise<void> {
    try {
      const [types, mimes] = await Promise.all([
        firstValueFrom(this.api.management.participantTypes.getParticipantTypes()),
        firstValueFrom(this.api.management.mimeTypes.getAllMimeTypes(0, 1000)),
      ]);
      const pt = ((types ?? []) as ParticipantTypeLike[]).find((t) => t.id === this.participantTypeId());
      if (!pt) {
        this.loadError.set({ status: 404, typeKey: 'notFound', message: 'The participant type does not exist.' });
        return;
      }
      this.pt.set(pt);
      this.mimeTypes.set(((mimes?.content ?? []) as MimeOption[]).filter((m) => !!m.id));
    } catch (e) {
      this.loadError.set(toUiError(e));
    }
  }

  timeframeValid(): boolean {
    const n = Number(this.timeframe);
    return this.timeframe !== null && `${this.timeframe}` !== '' && Number.isInteger(n) && n > 0;
  }

  async save(): Promise<void> {
    this.attempted.set(true);
    this.editor()?.touchAll();
    if (this.problems().length > 0 || !this.timeframeValid()) {
      if (!this.timeframeValid()) {
        this.saveError.set({ status: 0, typeKey: 'badRequest', message: 'Expiration timeframe must be a positive number.' });
      }
      return;
    }
    const pt = this.pt();
    if (!pt?.id) {
      return;
    }
    this.busy.set(true);
    this.saveError.set(null);
    try {
      const body = {
        participantType: { id: pt.id },
        description: `Onboarding procedure for ${participantTypeLabel(pt)}`,
        documentTemplates: this.documents().map(docToApi),
        identityAttributes: [],
        expirationTimeframe: Number(this.timeframe),
        expirationTimeframeTimeUnit: this.timeUnit,
        applicationInstructions: this.instructions.trim() || undefined,
      };
      await firstValueFrom(this.api.management.templates.createOnboardingTemplate(body as never));
      await this.router.navigate([this.base], {
        queryParams: { participantType: pt.id },
        state: { message: 'The onboarding procedure has been created.' },
      });
    } catch (e) {
      this.saveError.set(toUiError(e));
    } finally {
      this.busy.set(false);
    }
  }
}
