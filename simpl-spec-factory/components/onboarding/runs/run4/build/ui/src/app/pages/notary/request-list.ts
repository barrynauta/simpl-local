import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EUI_BUTTON } from '@eui/components/eui-button';
import { EUI_INPUT_TEXT } from '@eui/components/eui-input-text';
import { EUI_SELECT } from '@eui/components/eui-select';
import { OnboardingRequestResponse, OnboardingRequestsManagementService } from '../../api/generated/onboarding-v1';
import { MessagesService } from '../../core/messages.service';
import { STATUS_LABELS, STATUS_VALUES, participantTypeLabel, statusLabel } from '../../core/domain';

export const NOTARY_NO_REQUESTS_TEXT = 'There are no onboarding requests available.';

/** NOTARY request list (SIMPL-272 to 277, 24268; D28, D34). */
@Component({
  selector: 'app-notary-request-list',
  imports: [DatePipe, FormsModule, ...EUI_BUTTON, ...EUI_INPUT_TEXT, ...EUI_SELECT],
  template: `
    <section class="page-card">
      <h1>Onboarding requests</h1>
      <form class="filters" (ngSubmit)="applyFilters()" data-testid="filters">
        <div class="field">
          <label for="f-status">Status</label>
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
        <div class="field">
          <label for="f-email">Requester email</label>
          <input euiInputText id="f-email" name="email" [(ngModel)]="email" data-testid="filter-email" />
        </div>
        <button euiButton euiSecondary type="submit" data-testid="apply-filters">Filter</button>
        <button euiButton euiBasicButton type="button" (click)="resetFilters()">Reset</button>
      </form>

      <table class="data-table" data-testid="request-table">
        <thead>
          <tr>
            <th>Status</th>
            <th>Organisation name</th>
            <th>Requester Email</th>
            <th>Participant Type</th>
            <th><button type="button" class="sort-button" (click)="sortBy('creationTimestamp')" data-testid="sort-request-date">Request Date {{ arrow('creationTimestamp') }}</button></th>
            <th><button type="button" class="sort-button" (click)="sortBy('updateTimestamp')" data-testid="sort-last-update">Last update date {{ arrow('updateTimestamp') }}</button></th>
          </tr>
        </thead>
        <tbody>
          @for (r of rows(); track r.id) {
            <tr class="clickable" tabindex="0" (click)="open(r)" (keydown.enter)="open(r)" [attr.data-testid]="'request-row-' + r.id">
              <td data-testid="request-status">{{ label(r) }}</td>
              <td data-testid="request-organization">{{ r.organization }}</td>
              <td data-testid="request-email">{{ r.applicant?.email }}</td>
              <td>{{ ptLabel(r) }}</td>
              <td>{{ r.creationTimestamp | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ r.updateTimestamp | date: 'dd/MM/yyyy HH:mm' }}</td>
            </tr>
          }
        </tbody>
      </table>
      @if (!loading() && rows().length === 0) {
        <p class="empty" data-testid="no-requests">{{ noRequests }}</p>
      }
      @if (loading()) {
        <p class="note">Loading...</p>
      }
      <div class="pager">
        <span>Page {{ page() + 1 }} of {{ Math.max(totalPages(), 1) }} ({{ total() }} requests)</span>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() === 0" (click)="go(page() - 1)">Previous</button>
        <button euiButton euiSecondary euiSizeS type="button" [disabled]="page() + 1 >= totalPages()" (click)="go(page() + 1)">Next</button>
      </div>
    </section>
  `,
})
export class NotaryRequestListPage implements OnInit {
  private readonly api = inject(OnboardingRequestsManagementService);
  private readonly messages = inject(MessagesService);
  private readonly router = inject(Router);

  protected readonly Math = Math;
  protected readonly statuses = STATUS_VALUES;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly noRequests = NOTARY_NO_REQUESTS_TEXT;
  protected status = '';
  protected organization = '';
  protected email = '';
  protected readonly rows = signal<OnboardingRequestResponse[]>([]);
  protected readonly loading = signal(true);
  protected readonly page = signal(0);
  protected readonly total = signal(0);
  protected readonly totalPages = signal(0);
  protected sort = { field: 'creationTimestamp', dir: 'DESC' as 'ASC' | 'DESC' };
  private readonly size = 10;

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    try {
      const filter: { status?: string; organization?: string; email?: string } = {};
      if (this.status) filter.status = this.status;
      if (this.organization.trim()) filter.organization = this.organization.trim();
      if (this.email.trim()) filter.email = this.email.trim();
      const res = await firstValueFrom(this.api.search(this.page(), this.size, [`${this.sort.field},${this.sort.dir}`], filter));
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
    this.email = '';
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

  open(r: OnboardingRequestResponse): void {
    void this.router.navigate(['/onboarding/administration/onboarding-requests', r.id]);
  }

  label(r: OnboardingRequestResponse): string {
    return statusLabel(r.status);
  }

  ptLabel(r: OnboardingRequestResponse): string {
    return participantTypeLabel(r.participantType);
  }
}
