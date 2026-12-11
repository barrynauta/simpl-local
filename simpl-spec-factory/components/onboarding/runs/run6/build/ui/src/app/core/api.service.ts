import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {
  Configuration as OnboardingConfiguration,
  EIDASAttributesService,
  MimeTypesService,
  OnboardingRequestsManagementService,
  OnboardingStatusesService,
  OnboardingTemplatesService,
  OnboardingValidationRulesService,
  ParticipantTypesService,
} from '../api/generated/onboarding';
import {
  Configuration as Tier1Configuration,
  OnboardingRequestsManagementService as Tier1RequestsService,
} from '../api/generated/onboarding-tier1';
import {
  Configuration as IdpConfiguration,
  CredentialsService,
  ParticipantsService,
} from '../api/generated/identityprovider';
import {
  Configuration as SapConfiguration,
  IdentityAttributesService,
} from '../api/generated/securityattributesprovider';
import { apiBases, APP_CONFIG } from './config';

/** The v1 operations of one gateway prefix (applicant or management). */
export interface OnboardingV1Clients {
  requests: OnboardingRequestsManagementService;
  templates: OnboardingTemplatesService;
  rules: OnboardingValidationRulesService;
  mimeTypes: MimeTypesService;
  statuses: OnboardingStatusesService;
  participantTypes: ParticipantTypesService;
  eidasAttributes: EIDASAttributesService;
}

/**
 * The generated API clients (openapi-generator typescript-angular), built with the base path of each
 * gateway prefix: applicant calls with the onboarding realm token, management calls with the
 * authority realm token (see auth.interceptor.ts).
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly config = inject(APP_CONFIG);

  readonly applicant: OnboardingV1Clients;
  readonly management: OnboardingV1Clients;
  readonly applicantTier1: Tier1RequestsService;
  readonly identityParticipants: ParticipantsService;
  readonly identityCredentials: CredentialsService;
  readonly identityAttributes: IdentityAttributesService;

  constructor() {
    const b = apiBases(this.config);
    this.applicant = this.v1(b.applicantV1);
    this.management = this.v1(b.managementV1);
    this.applicantTier1 = new Tier1RequestsService(
      this.http,
      b.applicantTier1,
      new Tier1Configuration({ basePath: b.applicantTier1 }),
    );
    const idp = new IdpConfiguration({ basePath: b.identityTier1 });
    this.identityParticipants = new ParticipantsService(this.http, b.identityTier1, idp);
    this.identityCredentials = new CredentialsService(this.http, b.identityTier1, idp);
    this.identityAttributes = new IdentityAttributesService(
      this.http,
      b.sapTier1,
      new SapConfiguration({ basePath: b.sapTier1 }),
    );
  }

  private v1(base: string): OnboardingV1Clients {
    const cfg = new OnboardingConfiguration({ basePath: base });
    return {
      requests: new OnboardingRequestsManagementService(this.http, base, cfg),
      templates: new OnboardingTemplatesService(this.http, base, cfg),
      rules: new OnboardingValidationRulesService(this.http, base, cfg),
      mimeTypes: new MimeTypesService(this.http, base, cfg),
      statuses: new OnboardingStatusesService(this.http, base, cfg),
      participantTypes: new ParticipantTypesService(this.http, base, cfg),
      eidasAttributes: new EIDASAttributesService(this.http, base, cfg),
    };
  }
}
