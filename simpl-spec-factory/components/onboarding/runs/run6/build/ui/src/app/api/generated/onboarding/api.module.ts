import { NgModule, ModuleWithProviders, SkipSelf, Optional } from '@angular/core';
import { Configuration } from './configuration';
import { HttpClient } from '@angular/common/http';

import { EIDASAttributesService } from './api/eidas-attributes.service';
import { MimeTypesService } from './api/mime-types.service';
import { OnboardingRequestsManagementService } from './api/onboarding-requests-management.service';
import { OnboardingStatusesService } from './api/onboarding-statuses.service';
import { OnboardingTemplatesService } from './api/onboarding-templates.service';
import { OnboardingUsersService } from './api/onboarding-users.service';
import { OnboardingValidationRulesService } from './api/onboarding-validation-rules.service';
import { ParticipantTypesService } from './api/participant-types.service';

@NgModule({
  imports:      [],
  declarations: [],
  exports:      [],
  providers: [
    EIDASAttributesService,
    MimeTypesService,
    OnboardingRequestsManagementService,
    OnboardingStatusesService,
    OnboardingTemplatesService,
    OnboardingUsersService,
    OnboardingValidationRulesService,
    ParticipantTypesService ]
})
export class ApiModule {
    public static forRoot(configurationFactory: () => Configuration): ModuleWithProviders<ApiModule> {
        return {
            ngModule: ApiModule,
            providers: [ { provide: Configuration, useFactory: configurationFactory } ]
        };
    }

    constructor( @Optional() @SkipSelf() parentModule: ApiModule,
                 @Optional() http: HttpClient) {
        if (parentModule) {
            throw new Error('ApiModule is already loaded. Import in your base AppModule only.');
        }
        if (!http) {
            throw new Error('You need to import the HttpClientModule in your AppModule! \n' +
            'See also https://github.com/angular/angular/issues/20575');
        }
    }
}
