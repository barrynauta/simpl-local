import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { OnboardingTemplatesService } from '../api/generated/onboarding-v1';

/**
 * Document template ids of the onboarding procedure templates, per participant type value. Used to
 * tell template slots from slots the NOTARY requested (D75 badge, SIMPL-13256/13257 notes).
 * When the templates cannot be read, callers fall back to "slot without a document template".
 */
@Injectable({ providedIn: 'root' })
export class TemplateLookupService {
  private readonly api = inject(OnboardingTemplatesService);
  private cache: Promise<Map<string, Set<string>>> | null = null;

  docIdsByParticipantType(): Promise<Map<string, Set<string>>> {
    if (!this.cache) {
      this.cache = firstValueFrom(this.api.getOnboardingTemplates())
        .then((templates) => {
          const m = new Map<string, Set<string>>();
          for (const t of templates ?? []) {
            const ids = new Set((t.documentTemplates ?? []).map((d) => d.id ?? '').filter(Boolean));
            if (t.participantType?.value) m.set(t.participantType.value, ids);
          }
          return m;
        })
        .catch(() => {
          this.cache = null;
          return new Map<string, Set<string>>();
        });
    }
    return this.cache;
  }

  async docIdsFor(participantTypeValue: string | undefined): Promise<Set<string> | undefined> {
    if (!participantTypeValue) return undefined;
    return (await this.docIdsByParticipantType()).get(participantTypeValue);
  }

  invalidate(): void {
    this.cache = null;
  }
}
