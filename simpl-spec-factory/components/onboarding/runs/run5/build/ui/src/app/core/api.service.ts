import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import {
  CredentialsService,
  IdentityProviderConfiguration,
  ParticipantsService,
} from '../../generated/identityprovider';
import {
  OnboardingRequestsManagementService as RequestsTier1Service,
  OnboardingTier1V2Configuration,
  UserSessionService,
} from '../../generated/onboarding-tier1-v2';
import {
  EIDASAttributesService,
  MimeTypesService,
  OnboardingRequestsManagementService,
  OnboardingStatusesService,
  OnboardingTemplatesService,
  OnboardingV1Configuration,
  OnboardingValidationRulesService,
  ParticipantTypesService,
} from '../../generated/onboarding-v1';
import { IdentityAttributesService, SapConfiguration } from '../../generated/securityattributesprovider';
import { AuthService } from './auth.service';
import { APP_CONFIG } from './config';

/**
 * Hands out the generated API clients with the right base URL:
 * applicant calls go to applicantApiUrl, NOTARY and T2IAA_M calls to managementApiUrl.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly config = inject(APP_CONFIG);
  private readonly auth = inject(AuthService);

  requests(): OnboardingRequestsManagementService {
    const base = this.v1Base();
    return new OnboardingRequestsManagementService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  requestsTier1(): RequestsTier1Service {
    const base = this.tier1Base();
    return new RequestsTier1Service(this.http, base, new OnboardingTier1V2Configuration({ basePath: base }));
  }

  userSession(): UserSessionService {
    const base = this.tier1Base();
    return new UserSessionService(this.http, base, new OnboardingTier1V2Configuration({ basePath: base }));
  }

  templates(): OnboardingTemplatesService {
    const base = this.v1Base();
    return new OnboardingTemplatesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  rules(): OnboardingValidationRulesService {
    const base = this.v1Base();
    return new OnboardingValidationRulesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  statuses(): OnboardingStatusesService {
    const base = this.v1Base();
    return new OnboardingStatusesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  participantTypes(): ParticipantTypesService {
    const base = this.v1Base();
    return new ParticipantTypesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  mimeTypes(): MimeTypesService {
    const base = this.v1Base();
    return new MimeTypesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  eidasAttributes(): EIDASAttributesService {
    const base = this.v1Base();
    return new EIDASAttributesService(this.http, base, new OnboardingV1Configuration({ basePath: base }));
  }

  idpCredentials(): CredentialsService {
    const base = `${this.config.idpApiUrl}/tier1/v2`;
    return new CredentialsService(this.http, base, new IdentityProviderConfiguration({ basePath: base }));
  }

  idpParticipants(): ParticipantsService {
    const base = `${this.config.idpApiUrl}/tier1/v2`;
    return new ParticipantsService(this.http, base, new IdentityProviderConfiguration({ basePath: base }));
  }

  sapIdentityAttributes(): IdentityAttributesService {
    const base = `${this.config.sapApiUrl}/tier1/v2`;
    return new IdentityAttributesService(this.http, base, new SapConfiguration({ basePath: base }));
  }

  private apiRoot(): string {
    return this.auth.session()?.realm === 'management' ? this.config.managementApiUrl : this.config.applicantApiUrl;
  }

  private v1Base(): string {
    return `${this.apiRoot()}/v1`;
  }

  private tier1Base(): string {
    return `${this.apiRoot()}/tier1/v2`;
  }
}
