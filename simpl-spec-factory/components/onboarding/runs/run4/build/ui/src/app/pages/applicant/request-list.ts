import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_BADGE } from '@eui/components/eui-badge';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { OnboardingRequestResponse, OnboardingRequestsManagementService } from '../../api/generated/onboarding-v1';
import { TemplateLookupService } from '../../core/template-lookup.service';
import { MessagesService } from '../../core/messages.service';
import {
  ADDITIONAL_DOCS_BADGE,
  APPLICANT_CREATE,
  STATUS_LABELS,
  STATUS_VALUES,
  participantTypeLabel,
  showAdditionalDocsBadge,
  statusLabel,
} from '../../core/domain';

export const NO_REQUESTS_TEXT =
  'There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.';

/** Applicant request list (SIMPL-22676/AC1 to AC3, D67, D28, D75). */
@Component({
  selector: 'app-applicant-request-list',
  imports: [DatePipe, FormsModule, RouterLink, ...EUI_BUTTON, ...EUI_BADGE, ...EUI_INPUT_TEXT, ...EUI_SELECT],
  template: `
    <section class="page-card">
      <h1>My onboarding requests</h1>
      <div class="toolbar">
        <a euiButton euiPrimary [routerLink]="createPath" data-testid="create-request">Create a new onboarding request</a>
      </div>

      <form class="filters" (ngSubmit)="applyFilters()" data-testid="filters">
        <div class="field">
          <label for="f-status">Request Status</label>
          <select euiSelect id="f-status" name="status" [(ngModel)]="status" data-testid="filter-status">
            <option value="">All</option>
            @for (s of statuses; track s) {
              <option [value]="s">{{ statusLabels[s] }}</option>
            }
          </select>
        </div>
        <div class="field">
          <label for="f-org">Organisation name</label>
          <input euiInputText id="f-org" name="organization" [(ngModel)]="organization" data-testid="filter-organization" />
        </div>
        <button euiButton euiSecondary type="submit" data-testid="apply-filters">Filter</button>
        <button euiButton euiBasicButton type="button" (click)="resetFilters()">Reset</button>
      </form>

      @if (loading()) {
        <p class="note">Loading...</p>
      } @else if (rows().length === 0) {
        <p class="empty" data-testid="no-requests">{{ filtered() ? 'No onboarding requests match the filters.' : noRequestsText }}</p>
      } @else {
        <table class="data-table" data-testid="request-table">
          <thead>
            <tr>
              <th>Request Status</th>
              <th><button type="button" class="sort-button" (click)="sortBy('organization')">Organisation Name {{ arrow('organization') }}</button></th>
              <th>Participant Type</th>
              <th><button type="button" class="sort-button" (click)="sortBy('creationTimestamp')">Request Date {{ arrow('creationTimestamp') }}</button></th>
              <th><button type="button" class="sort-button" (click)="sortBy('updateTimestamp')">Last change date {{ arrow('updateTimestamp') }}</button></th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            @for (r of rows(); track r.id) {
              <tr [attr.data-testid]="'request-row-' + r.id">
                <td>
                  <div class="status-row">
                    <span data-testid="request-status">{{ label(r) }}</span>
                    @if (badge(r)) {
                      <span class="app-badge app-badge--warning" role="status" data-testid="additional-docs-badge">{{ badgeText }}</span>
                    }
                  </div>
                </td>
                <td data-testid="request-organization">{{ r.organization }}</td>
                <td>{{ ptLabel(r) }}</td>
                <td>{{ r.creationTimestamp | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ r.updateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>
                  <a [routerLink]="['/onboarding/application/onboarding-requests', r.id]" aria-label="View" title="View" data-testid="view-request">&#128065; View</a>
                </td>
              </tr>
            }
          </tbody>
        </table>
      }
      <div class="pager">
        <span>Page {{ page() + 1 }} of {{ Math.max(totalPages(), 1) }} ({{ total() }} requests)</span>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() === 0" (click)="go(page() - 1)">Previous</button>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() + 1 >= totalPages()" (click)="go(page() + 1)">Next</button>
      </div>
    </section>
  `,
})
export class ApplicantRequestListPage implements OnInit {
  private readonly api = inject(OnboardingRequestsManagementService);
  private readonly templates = inject(TemplateLookupService);
  private readonly messages = inject(MessagesService);
  protected readonly router = inject(Router);

  protected readonly Math = Math;
  protected readonly createPath = APPLICANT_CREATE;
  protected readonly statuses = STATUS_VALUES;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly noRequestsText = NO_REQUESTS_TEXT;
  protected readonly badgeText = ADDITIONAL_DOCS_BADGE;

  protected status = '';
  protected organization = '';
  protected readonly rows = signal<OnboardingRequestResponse[]>([]);
  protected readonly loading = signal(true);
  protected readonly filtered = signal(false);
  protected readonly page = signal(0);
  protected readonly total = signal(0);
  protected readonly totalPages = signal(0);
  protected sort = { field: 'creationTimestamp', dir: 'DESC' as 'ASC' | 'DESC' };
  private templateDocIds = new Map<string, Set<string>>();
  private readonly size = 10;

  async ngOnInit(): Promise<void> {
    await this.loadTemplates();
    await this.load();
  }

  private async loadTemplates(): Promise<void> {
    this.templateDocIds = await this.templates.docIdsByParticipantType();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    try {
      const filter: { status?: string; organization?: string } = {};
      if (this.status) filter.status = this.status;
      if (this.organization.trim()) filter.organization = this.organization.trim();
      this.filtered.set(Object.keys(filter).length > 0);
      const res = await firstValueFrom(
        this.api.search(this.page(), this.size, [`${this.sort.field},${this.sort.dir}`], filter),
      );
      this.rows.set(res.content ?? []);
      this.total.set(res.page?.totalElements ?? res.content?.length ?? 0);
      this.totalPages.set(res.page?.totalPages ?? 1);
    } catch (e) {
      this.rows.set([]);
      this.messages.problem(e);
    } finally {
      this.loading.set(false);
    }
  }

  applyFilters(): void {
    this.page.set(0);
    void this.load();
  }

  resetFilters(): void {
    this.status = '';
    this.organization = '';
    this.applyFilters();
  }

  sortBy(field: string): void {
    this.sort = { field, dir: this.sort.field === field && this.sort.dir === 'ASC' ? 'DESC' : 'ASC' };
    void this.load();
  }

  arrow(field: string): string {
    if (this.sort.field !== field) return '';
    return this.sort.dir === 'ASC' ? '↑' : '↓';
  }

  go(p: number): void {
    this.page.set(p);
    void this.load();
  }

  label(r: OnboardingRequestResponse): string {
    return statusLabel(r.status);
  }

  ptLabel(r: OnboardingRequestResponse): string {
    return participantTypeLabel(r.participantType);
  }

  badge(r: OnboardingRequestResponse): boolean {
    return showAdditionalDocsBadge(r.documents, this.templateDocIds.get(r.participantType?.value ?? ''));
  }
}
