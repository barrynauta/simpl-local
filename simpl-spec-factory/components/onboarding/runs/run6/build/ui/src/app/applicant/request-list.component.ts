import { DatePipe } from '@angular/common';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import {
  hasMissingRequestedDocuments,
  participantTypeLabel,
  RequestLike,
  STATUS_LABELS,
  STATUS_VALUES,
} from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { PagerComponent } from '../shared/pager.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';

export const EMPTY_LIST_TEXT =
  'There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.';

type SortField = 'organization' | 'creationTimestamp' | 'updateTimestamp';

/** SIMPL-22676: the applicant's paginated, filterable and sortable list of onboarding requests. */
@Component({
  selector: 'app-request-list',
  imports: [
    FormsModule,
    RouterLink,
    DatePipe,
    ErrorAlertComponent,
    MessageComponent,
    PagerComponent,
    StatusBadgeComponent,
    ...EUI_BUTTON,
    ...EUI_INPUT_TEXT,
    ...EUI_SELECT,
  ],
  template: `
    <section class="app-page" aria-labelledby="list-title">
      <div class="app-page__header">
        <h1 id="list-title">My onboarding requests</h1>
        @if (loaded() && !isEmptyProfile()) {
          <a euiButton euiPrimary routerLink="/onboarding/application/create-onboarding-request">New onboarding request</a>
        }
      </div>
      <app-message [text]="flash" />
      <app-error-alert [error]="error()" />
      @if (loading() && !loaded()) {
        <p>Loading the onboarding requests...</p>
      }
      @if (loaded() && isEmptyProfile()) {
        <div class="app-empty">
          <p>{{ emptyText }}</p>
          <a euiButton euiPrimary routerLink="/onboarding/application/create-onboarding-request">Create onboarding request</a>
        </div>
      }
      @if (loaded() && !isEmptyProfile()) {
        <form class="app-filters" role="search" aria-label="Filter onboarding requests" (ngSubmit)="applyFilters()">
          <div class="app-field">
            <label for="filter-status">Request status</label>
            <select euiSelect ariaLabel="Request status" id="filter-status" name="status" [(ngModel)]="statusFilter" (ngModelChange)="applyFilters()">
              <option [ngValue]="''">All statuses</option>
              @for (s of statusValues; track s) {
                <option [ngValue]="s">{{ statusLabels[s] }}</option>
              }
            </select>
          </div>
          <div class="app-field">
            <label for="filter-organisation">Organisation name</label>
            <input euiInputText id="filter-organisation" name="organization" type="text" [(ngModel)]="organizationFilter"
              (ngModelChange)="scheduleFilter()" />
          </div>
          <button euiButton euiSecondary type="submit">Search</button>
          <button euiButton euiSecondary euiOutline type="button" (click)="resetFilters()">Reset</button>
        </form>
        <table class="app-table" aria-describedby="list-title">
          <thead>
            <tr>
              <th scope="col">Request Status</th>
              <th scope="col" [attr.aria-sort]="ariaSort('organization')">
                <button type="button" class="app-sort" (click)="sortBy('organization')">Organisation Name{{ arrow('organization') }}</button>
              </th>
              <th scope="col">Participant Type</th>
              <th scope="col" [attr.aria-sort]="ariaSort('creationTimestamp')">
                <button type="button" class="app-sort" (click)="sortBy('creationTimestamp')">Request Date{{ arrow('creationTimestamp') }}</button>
              </th>
              <th scope="col" [attr.aria-sort]="ariaSort('updateTimestamp')">
                <button type="button" class="app-sort" (click)="sortBy('updateTimestamp')">Last change date{{ arrow('updateTimestamp') }}</button>
              </th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            @for (r of rows(); track r.id) {
              <tr [attr.data-request-id]="r.id">
                <td><app-status-badge [status]="r.status" [additionalDocuments]="missingDocs(r)" /></td>
                <td>{{ r['organization'] }}</td>
                <td>{{ ptLabel(r) }}</td>
                <td>{{ $any(r['creationTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ $any(r['updateTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>
                  <a class="app-icon-link" [routerLink]="['/onboarding/application/onboarding-requests', r.id]"
                    [attr.aria-label]="'View onboarding request ' + r['organization']" title="View">
                    <svg aria-hidden="true" focusable="false" width="20" height="20" viewBox="0 0 24 24"><path fill="currentColor" d="M12 5c-7 0-10 7-10 7s3 7 10 7 10-7 10-7-3-7-10-7zm0 11a4 4 0 1 1 0-8 4 4 0 0 1 0 8z"/></svg>
                  </a>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="6">No onboarding requests match the filter.</td></tr>
            }
          </tbody>
        </table>
        <app-pager [page]="page()" [size]="size()" [total]="total()" label="Onboarding requests pages"
          (pageChange)="goToPage($event)" (sizeChange)="changeSize($event)" />
      }
    </section>
  `,
})
export class RequestListComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  get emptyText() {
    return EMPTY_LIST_TEXT;
  }
  get statusValues() {
    return STATUS_VALUES;
  }
  get statusLabels() {
    return STATUS_LABELS;
  }
  readonly flash = (history.state?.message as string) ?? '';

  readonly rows = signal<RequestLike[]>([]);
  readonly total = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(false);
  readonly loaded = signal(false);
  readonly error = signal<UiError | null>(null);
  readonly sortField = signal<SortField>('creationTimestamp');
  readonly sortDir = signal<'ASC' | 'DESC'>('DESC');
  statusFilter = '';
  organizationFilter = '';
  private appliedFilters = false;
  private timer: ReturnType<typeof setTimeout> | undefined;

  ngOnInit(): void {
    void this.load();
  }

  ngOnDestroy(): void {
    clearTimeout(this.timer);
  }

  isEmptyProfile(): boolean {
    return this.total() === 0 && !this.appliedFilters;
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    const filter: Record<string, string> = {};
    if (this.statusFilter) {
      filter['status'] = this.statusFilter;
    }
    if (this.organizationFilter.trim()) {
      filter['organization'] = this.organizationFilter.trim();
    }
    this.appliedFilters = Object.keys(filter).length > 0;
    try {
      const res = await firstValueFrom(
        this.api.applicant.requests.search(
          this.page(),
          this.size(),
          [`${this.sortField()},${this.sortDir()}`],
          Object.keys(filter).length ? filter : undefined,
        ),
      );
      this.rows.set((res?.content ?? []) as unknown as RequestLike[]);
      this.total.set(Number(res?.page?.totalElements ?? res?.content?.length ?? 0));
      this.loaded.set(true);
    } catch (e) {
      this.error.set(toUiError(e));
    } finally {
      this.loading.set(false);
    }
  }

  applyFilters(): void {
    clearTimeout(this.timer);
    this.page.set(0);
    void this.load();
  }

  scheduleFilter(): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(() => this.applyFilters(), 400);
  }

  resetFilters(): void {
    this.statusFilter = '';
    this.organizationFilter = '';
    this.applyFilters();
  }

  sortBy(field: SortField): void {
    if (this.sortField() === field) {
      this.sortDir.set(this.sortDir() === 'ASC' ? 'DESC' : 'ASC');
    } else {
      this.sortField.set(field);
      this.sortDir.set('ASC');
    }
    void this.load();
  }

  ariaSort(field: SortField): string {
    if (this.sortField() !== field) {
      return 'none';
    }
    return this.sortDir() === 'ASC' ? 'ascending' : 'descending';
  }

  arrow(field: SortField): string {
    if (this.sortField() !== field) {
      return '';
    }
    return this.sortDir() === 'ASC' ? ' ▲' : ' ▼';
  }

  goToPage(p: number): void {
    this.page.set(p);
    void this.load();
  }

  changeSize(s: number): void {
    this.size.set(s);
    this.page.set(0);
    void this.load();
  }

  missingDocs(r: RequestLike): boolean {
    return hasMissingRequestedDocuments(r);
  }

  ptLabel(r: RequestLike): string {
    return participantTypeLabel(r['participantType'] as { label?: string; value?: string });
  }
}
