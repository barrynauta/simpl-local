import { DatePipe } from '@angular/common';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { participantTypeLabel, RequestLike, STATUS_LABELS, STATUS_VALUES } from '../core/domain';
import { toUiError, UiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from '../shared/error-alert.component';
import { PagerComponent } from '../shared/pager.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';

export const NO_REQUESTS_TEXT = 'There are no onboarding requests available.';

type SortField = 'creationTimestamp' | 'updateTimestamp' | 'organization';

/** NOTARY dashboard (SIMPL-273 to 277, SIMPL-24268, D34): filter, sort, paginate, open a request. */
@Component({
  selector: 'app-notary-request-list',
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
    <section class="app-page" aria-labelledby="notary-list-title">
      <h1 id="notary-list-title">Onboarding requests</h1>
      <app-message [text]="flash" />
      <app-error-alert [error]="error()" />
      <form class="app-filters" role="search" aria-label="Filter onboarding requests" (ngSubmit)="applyFilters()">
        <div class="app-field">
          <label for="filter-status">Status</label>
          <select euiSelect ariaLabel="Status" id="filter-status" name="status" [(ngModel)]="statusFilter" (ngModelChange)="applyFilters()">
            <option [ngValue]="''">All statuses</option>
            @for (s of statusValues; track s) {
              <option [ngValue]="s">{{ statusLabel(s) }}</option>
            }
          </select>
        </div>
        <div class="app-field">
          <label for="filter-email">Requester email</label>
          <input euiInputText id="filter-email" name="email" type="text" [(ngModel)]="emailFilter" (ngModelChange)="scheduleFilter()" />
        </div>
        <div class="app-field">
          <label for="filter-organisation">Organisation name</label>
          <input euiInputText id="filter-organisation" name="organization" type="text" [(ngModel)]="organizationFilter"
            (ngModelChange)="scheduleFilter()" />
        </div>
        <button euiButton euiSecondary type="submit">Search</button>
        <button euiButton euiSecondary euiOutline type="button" (click)="resetFilters()">Reset</button>
      </form>
      <table class="app-table app-table--clickable" aria-describedby="notary-list-title">
        <thead>
          <tr>
            <th scope="col">Status</th>
            <th scope="col">Requester Email</th>
            <th scope="col" [attr.aria-sort]="ariaSort('organization')">
              <button type="button" class="app-sort" (click)="sortBy('organization')">Organisation name{{ arrow('organization') }}</button>
            </th>
            <th scope="col">Participant Type</th>
            <th scope="col" [attr.aria-sort]="ariaSort('creationTimestamp')">
              <button type="button" class="app-sort" (click)="sortBy('creationTimestamp')">Request Date{{ arrow('creationTimestamp') }}</button>
            </th>
            <th scope="col" [attr.aria-sort]="ariaSort('updateTimestamp')">
              <button type="button" class="app-sort" (click)="sortBy('updateTimestamp')">Last update date{{ arrow('updateTimestamp') }}</button>
            </th>
            <th scope="col">Actions</th>
          </tr>
        </thead>
        <tbody>
          @for (r of rows(); track r.id) {
            <tr [attr.data-request-id]="r.id" (click)="open(r)">
              <td><app-status-badge [status]="r.status" /></td>
              <td>{{ email(r) }}</td>
              <td>{{ r['organization'] }}</td>
              <td>{{ ptLabel(r) }}</td>
              <td>{{ $any(r['creationTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ $any(r['updateTimestamp']) | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>
                <a [routerLink]="['/onboarding/administration', r.id]" (click)="$event.stopPropagation()"
                  [attr.aria-label]="'View onboarding request ' + r['organization']">View</a>
              </td>
            </tr>
          } @empty {
            @if (loaded()) {
              <tr><td colspan="7">{{ noRequestsText }}</td></tr>
            }
          }
        </tbody>
      </table>
      @if (loading() && !loaded()) {
        <p>Loading the onboarding requests...</p>
      }
      <app-pager [page]="page()" [size]="size()" [total]="total()" label="Onboarding requests pages"
        (pageChange)="goToPage($event)" (sizeChange)="changeSize($event)" />
    </section>
  `,
})
export class NotaryRequestListComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  get noRequestsText() {
    return NO_REQUESTS_TEXT;
  }
  get statusValues() {
    return STATUS_VALUES;
  }
  readonly flash = (history.state?.message as string) ?? '';
  private labels: Record<string, string> = { ...STATUS_LABELS };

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
  emailFilter = '';
  organizationFilter = '';
  private timer: ReturnType<typeof setTimeout> | undefined;

  ngOnInit(): void {
    void this.loadLabels();
    void this.load();
  }

  ngOnDestroy(): void {
    clearTimeout(this.timer);
  }

  private async loadLabels(): Promise<void> {
    try {
      const statuses = (await firstValueFrom(this.api.management.statuses.getStatus())) as
        | { value?: string; label?: string }[]
        | null;
      for (const s of statuses ?? []) {
        if (s.value && s.label) {
          this.labels[s.value] = s.label;
        }
      }
    } catch {
      // The fixed labels stay.
    }
  }

  statusLabel(v: string): string {
    return this.labels[v] ?? v;
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    const filter: Record<string, string> = {};
    if (this.statusFilter) {
      filter['status'] = this.statusFilter;
    }
    if (this.emailFilter.trim()) {
      filter['email'] = this.emailFilter.trim();
    }
    if (this.organizationFilter.trim()) {
      filter['organization'] = this.organizationFilter.trim();
    }
    try {
      const res = await firstValueFrom(
        this.api.management.requests.search(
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
      this.rows.set([]);
      this.total.set(0);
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
    this.emailFilter = '';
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

  open(r: RequestLike): void {
    void this.router.navigate(['/onboarding/administration', r.id]);
  }

  email(r: RequestLike): string {
    return (r['applicant'] as { email?: string } | undefined)?.email ?? '';
  }

  ptLabel(r: RequestLike): string {
    return participantTypeLabel(r['participantType'] as { label?: string; value?: string });
  }
}
