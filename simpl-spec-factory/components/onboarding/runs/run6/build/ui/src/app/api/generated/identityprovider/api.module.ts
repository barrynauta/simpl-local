import { NgModule, ModuleWithProviders, SkipSelf, Optional } from '@angular/core';
import { Configuration } from './configuration';
import { HttpClient } from '@angular/common/http';

import { AutomaticRenewalsService } from './api/automatic-renewals.service';
import { CredentialsService } from './api/credentials.service';
import { ParticipantsService } from './api/participants.service';
import { TrustedAuthoritiesService } from './api/trusted-authorities.service';
import { TrustorAuthoritiesService } from './api/trustor-authorities.service';

@NgModule({
  imports:      [],
  declarations: [],
  exports:      [],
  providers: [
    AutomaticRenewalsService,
    CredentialsService,
    ParticipantsService,
    TrustedAuthoritiesService,
    TrustorAuthoritiesService ]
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
