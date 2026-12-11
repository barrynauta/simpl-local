export * from './identity-attributes.service';
import { IdentityAttributesService } from './identity-attributes.service';
export * from './participant.service';
import { ParticipantService } from './participant.service';
export * from './trusted-authorities.service';
import { TrustedAuthoritiesService } from './trusted-authorities.service';
export const APIS = [IdentityAttributesService, ParticipantService, TrustedAuthoritiesService];
