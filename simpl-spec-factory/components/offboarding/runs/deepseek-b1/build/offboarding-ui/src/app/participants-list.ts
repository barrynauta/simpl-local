import { Component, OnInit } from '@angular/core';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { NgFor, NgIf, SlicePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { api, Participant } from './api';
import { t, statusLabels } from './texts';
import { hasRole } from './config';

@Component({
  selector: 'app-participants-list',
  standalone: true,
  imports: [RouterLink, NgFor, NgIf, SlicePipe, FormsModule],
  template: `
    <div class="container">
      <h1>{{ title }}</h1>

      <div *ngIf="droppedStatus" class="note">{{ noteDropped }}</div>

      <label for="status-filter">{{ filterLabel }}</label>
      <div>
        <select id="status-filter" [ngModel]="statuses[0] || ''" (ngModelChange)="onFilter($event)" [attr.aria-label]="filterLabel">
          <option value="">{{ filterAll }}</option>
          <option value="ACTIVE">{{ statusLabels['ACTIVE'] }}</option>
          <option value="OFFBOARDING">{{ statusLabels['OFFBOARDING'] }}</option>
          <option value="OFFBOARDED">{{ statusLabels['OFFBOARDED'] }}</option>
        </select>
        <button *ngIf="statuses.length" class="secondary" (click)="clearFilter()">{{ filterClear }}</button>
      </div>

      <p *ngIf="loading">{{ loadingText }}</p>
      <p *ngIf="error">{{ errorText }} <button class="secondary" (click)="load()">{{ retry }}</button></p>
      <p *ngIf="!loading && !error && items.length === 0">{{ emptyText }}</p>

      <table *ngIf="!loading && !error && items.length">
        <thead>
          <tr>
            <th>{{ colOrganisation }}</th>
            <th>{{ colId }}</th>
            <th>{{ colCreated }}</th>
            <th>{{ colStatus }}</th>
            <th *ngIf="canAct">{{ colActions }}</th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let p of items">
            <td><a [routerLink]="['/identity-provider/participants', p.id]">{{ p.organization }}</a></td>
            <td>{{ p.id }}</td>
            <td>{{ (p.creationTimestamp || '') | slice:0:10 }}</td>
            <td>{{ statusLabels[p.status || ''] || p.status }}</td>
            <td *ngIf="canAct">
              <button class="primary" *ngIf="p.status === 'ACTIVE'"
                [attr.aria-label]="offboardAria.replace('{organization}', p.organization)"
                (click)="offboard(p)">{{ offboardLabel }}</button>
              <button class="primary" *ngIf="p.status === 'OFFBOARDING'"
                [attr.aria-label]="repeatAria.replace('{organization}', p.organization)"
                (click)="offboard(p)">{{ repeatLabel }}</button>
              <button class="primary" *ngIf="pendingFor(p)"
                [attr.aria-label]="reviewAria.replace('{organization}', p.organization)"
                (click)="openReview(p)">{{ reviewLabel }}</button>
            </td>
          </tr>
        </tbody>
      </table>

      <div *ngIf="!loading && items.length" style="margin-top:12px;">
        <button class="secondary" (click)="go(page-1)" [disabled]="page === 0">{{ prev }}</button>
        <span style="margin:0 12px;">{{ pageStatus }}</span>
        <button class="secondary" (click)="go(page+1)">{{ next }}</button>
      </div>
    </div>
  `,
})
export class ParticipantsList implements OnInit {
  title = t('participants.list.title');
  colOrganisation = t('participants.list.column.organisation');
  colId = t('participants.list.column.id');
  colCreated = t('participants.list.column.created');
  colStatus = t('participants.list.column.status');
  colActions = t('participants.list.column.actions');
  loadingText = t('participants.list.loading');
  emptyText = t('participants.list.empty');
  errorText = t('participants.list.error');
  retry = t('participants.list.retry');
  filterLabel = t('participants.filter.status.label');
  filterAll = t('participants.filter.status.all');
  filterClear = t('participants.filter.clear');
  noteDropped = t('participants.filter.invalidDropped');
  offboardLabel = t('participants.action.offboard');
  offboardAria = t('participants.action.offboard.aria');
  repeatLabel = t('participants.action.repeatOffboard');
  repeatAria = t('participants.action.repeatOffboard.aria');
  reviewLabel = t('participants.action.reviewForced');
  reviewAria = t('participants.action.reviewForced.aria');
  prev = t('participants.pager.previous');
  next = t('participants.pager.next');
  statusLabels = statusLabels;

  items: Participant[] = [];
  loading = false;
  error = false;
  page = 0;
  statuses: string[] = [];
  droppedStatus = false;
  pending: Record<string, boolean> = {};

  constructor(private router: Router, private route: ActivatedRoute) {}

  get canAct(): boolean {
    return hasRole('IATTR_M');
  }

  get pageStatus(): string {
    return t('participants.pager.status', { page: this.page + 1, pageCount: this.page + 1 });
  }

  ngOnInit() {
    this.route.queryParamMap.subscribe((params) => {
      const raw = params.getAll('statuses');
      const known = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'];
      this.statuses = raw.filter((s) => known.includes(s));
      this.droppedStatus = raw.length !== this.statuses.length;
      this.load();
    });
  }

  load() {
    this.loading = true;
    this.error = false;
    api.listParticipants(this.statuses, this.page, 20)
      .then((res) => {
        this.items = res.items;
        this.loading = false;
        this.loadPending();
      })
      .catch(() => {
        this.error = true;
        this.loading = false;
      });
  }

  loadPending() {
    // A pending forced request shows the review action; only for the visible list, best effort.
    this.pending = {};
  }

  pendingFor(p: Participant): boolean {
    return !!this.pending[p.id];
  }

  onFilter(value: string) {
    this.statuses = value ? [value] : [];
    this.syncQuery();
  }

  clearFilter() {
    this.statuses = [];
    this.syncQuery();
  }

  syncQuery() {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: this.statuses.length ? { statuses: this.statuses } : {},
    });
  }

  go(next: number) {
    this.page = next;
    this.load();
  }

  offboard(p: Participant) {
    this.router.navigate(['/identity-provider/participants', p.id], { queryParams: { offboard: '1' } });
  }

  openReview(p: Participant) {
    this.router.navigate(['/identity-provider/participants', p.id], { queryParams: { review: '1' } });
  }
}
