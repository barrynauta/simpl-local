import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, type OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import type { OnboardingRequestResponse } from '../../generated/onboarding-v1';
import { type SortDirection, statusLabel } from '../core/request-rules';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { DATE_TIME_FORMAT } from '../shared/format';
import { PaginatorComponent } from '../shared/paginator.component';
import { RequestListStore } from '../shared/request-list.store';

export const ADMIN_DETAIL_BASE = '/onboarding/administration';

/** NOTARY request list (SIMPL-273, 274, 275, 276, 277, 24268, D34). */
@Component({
  selector: 'app-admin-list',
  imports: [DatePipe, FormsModule, RouterLink, EuiButtonComponent, EuiInputTextComponent, EuiSelectComponent, ErrorMessageComponent, PaginatorComponent],
  templateUrl: './admin-list.component.html',
  providers: [RequestListStore],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AdminListComponent implements OnInit {
  protected readonly store = inject(RequestListStore);
  protected readonly dateFormat = DATE_TIME_FORMAT;
  protected readonly detailBase = ADMIN_DETAIL_BASE;
  protected readonly sortFields = [
    { value: 'creationTimestamp', label: 'Request date' },
    { value: 'updateTimestamp', label: 'Last change date' },
  ];
  private readonly router = inject(Router);

  ngOnInit(): void {
    void this.store.loadStatuses();
    void this.store.load();
  }

  protected label(request: OnboardingRequestResponse): string {
    return statusLabel(request);
  }

  protected async open(request: OnboardingRequestResponse): Promise<void> {
    await this.router.navigate([ADMIN_DETAIL_BASE, request.id]);
  }

  protected setDirection(value: string): void {
    this.store.update({ sortDirection: value as SortDirection });
  }
}
