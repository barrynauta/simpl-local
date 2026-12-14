import { Injectable } from '@angular/core';
import texts from './texts.json';

/**
 * Words the catalogue does not hold. Renew is the existing manual renewal of the Identity Provider frontend;
 * SCREENS.md says its text is "existing" and not in the catalogue, so the build uses the name the stories use.
 */
const EXISTING: Record<string, string> = { 'participants.action.renew': 'Renew' };
const CATALOGUE = { ...EXISTING, ...(texts as Record<string, string>) };

/** All wording comes from specs/ux/texts.json, by key. */
@Injectable({ providedIn: 'root' })
export class TextsService {
  t(key: string, params: Record<string, string | number | undefined | null> = {}): string {
    const template = CATALOGUE[key];
    if (template === undefined) {
      return key;
    }
    return template.replace(/\{(\w+)\}/g, (whole, name: string) => {
      const value = params[name];
      return value === undefined || value === null ? whole : String(value);
    });
  }

  has(key: string): boolean {
    return CATALOGUE[key] !== undefined;
  }
}
