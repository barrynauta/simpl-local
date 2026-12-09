import { api } from './api';
import type { MimeType, PageOf } from './types';

/** Every managed MIME type, all pages (decision D11). */
export async function allManagedMimeTypes(): Promise<MimeType[]> {
  const out: MimeType[] = [];
  for (let page = 0; page < 50; page++) {
    const res = await api<PageOf<MimeType>>('GET', `/v1/mimeTypes?size=100&page=${page}&sort=value,ASC`);
    out.push(...res.content);
    if (page + 1 >= res.page.totalPages) break;
  }
  return out;
}
