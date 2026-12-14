import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import type { CatalogueAttribute } from './add-attribute-dialog.component';

/** The data space identity attribute catalogue of the Security Attributes Provider (enabled, unpaged). */
@Injectable({ providedIn: 'root' })
export class IdentityAttributeCatalogueService {
  private readonly api = inject(ApiService);

  async load(): Promise<CatalogueAttribute[]> {
    const response = await firstValueFrom(
      this.api
        .sapIdentityAttributes()
        .search(undefined, undefined, undefined, undefined, undefined, undefined, undefined, undefined, undefined, undefined, undefined, true, undefined, undefined, true),
    );
    return (response?.items ?? [])
      .filter((item): item is typeof item & { code: string } => typeof item.code === 'string' && item.code !== '')
      .map((item) => ({ code: item.code, name: item.name ?? item.code }));
  }
}
