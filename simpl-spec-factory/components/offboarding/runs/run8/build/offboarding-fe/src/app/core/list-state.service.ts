import { Injectable } from '@angular/core';
import { Params } from '@angular/router';

const KEY = 'offboarding-fe.list-query';

/** Keeps the page address of the list (filter and page, U9, U22) for "Back to participants", and the focus target after D1. */
@Injectable({ providedIn: 'root' })
export class ListStateService {
  pendingFocusParticipantId: string | null = null;

  save(params: Params): void {
    try {
      sessionStorage.setItem(KEY, JSON.stringify(params));
    } catch {
      /* storage not available: the list opens unfiltered */
    }
  }

  query(): Params {
    try {
      const read = sessionStorage.getItem(KEY);
      return read ? (JSON.parse(read) as Params) : {};
    } catch {
      return {};
    }
  }
}
