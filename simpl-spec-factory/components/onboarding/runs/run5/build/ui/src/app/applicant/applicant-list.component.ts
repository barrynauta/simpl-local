import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, type OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EuiBadgeComponent } from '@eui/components/eui-badge';
import { EuiButtonComponent } from '@eui/components/eui-button';
import { EuiInputTextComponent } from '@eui/components/eui-input-text';
import { EuiSelectComponent } from '@eui/components/eui-select';
import type { OnboardingRequestResponse } from '../../generated/onboarding-v1';
import { BADGE_ADDITIONAL_DOCUMENTS, type SortDirection, hasMissingRequestedDocument, statusLabel } from '../core/request-rules';
import { ErrorMessageComponent } from '../shared/error-message.component';
import { DATE_TIME_FORMAT } from '../shared/format';
import { PaginatorComponent } from '../shared/paginator.component';
import { RequestListStore } from '../shared/request-list.store';

export const NO_REQUESTS_TEXT =
  'There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.';

/** SIMPL-22676: the applicant's own requests. */
@Component({
  selector: 'app-applicant-list',
  imports: [
    DatePipe,
    FormsModule,
    RouterLink,
    EuiBadgeComponent,
    EuiButtonComponent,
    EuiInputTextComponent,
    EuiSelectComponent,
    ErrorMessageComponent,
    PaginatorComponent,
  ],
  templateUrl: './applicant-list.component.html',
  providers: [RequestListStore],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ApplicantListComponent implements OnInit {
  protected readonly store = inject(RequestListStore);
  protected readonly noRequestsText = NO_REQUESTS_TEXT;
  protected readonly badgeText = BADGE_ADDITIONAL_DOCUMENTS;
  protected readonly dateFormat = DATE_TIME_FORMAT;
  protected readonly sortFields = [
    { value: 'organization', label: 'Organisation Name' },
    { value: 'creationTimestamp', label: 'Request Date' },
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

  protected showBadge(request: OnboardingRequestResponse): boolean {
    return hasMissingRequestedDocument(request);
  }

  protected async create(): Promise<void> {
    await this.router.navigateByUrl('/onboarding/application/create-onboarding-request');
  }

  protected setDirection(value: string): void {
    this.store.update({ sortDirection: value as SortDirection });
  }
}
