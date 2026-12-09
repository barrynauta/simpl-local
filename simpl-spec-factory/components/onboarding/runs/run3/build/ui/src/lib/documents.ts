import type { DocumentTemplate } from './types';

/** Editable form of a document template. */
export interface DocDraft {
  key: number;
  id?: string;
  name: string;
  description: string;
  mandatory: boolean;
  mimeTypeId: string;
  type: 'UPLOAD' | 'EIDAS';
}

const NAME = /^[a-zA-Z0-9 _\-.@+,=]*[a-zA-Z0-9_\-.@+,=][a-zA-Z0-9 _\-.@+,=]*$/;
let seq = 0;

export const nextKey = (): number => ++seq;

export function docErrors(d: DocDraft): Record<string, string> {
  const e: Record<string, string> = {};
  if (!d.name.trim()) e.name = 'Document Name is required.';
  else if (d.name.length > 50) e.name = 'Document Name must be at most 50 characters.';
  else if (!NAME.test(d.name))
    e.name = 'Document Name may contain letters, digits, spaces and _ - . @ + , = only.';
  if (!d.description.trim()) e.description = 'Document Description is required.';
  else if (d.description.length > 255) e.description = 'Document Description must be at most 255 characters.';
  if (!d.mimeTypeId) e.mimeTypeId = 'MIME type is required.';
  return e;
}

export const docsValid = (docs: DocDraft[]): boolean =>
  docs.every((d) => Object.keys(docErrors(d)).length === 0);

export function toDocDraft(d: DocumentTemplate): DocDraft {
  return {
    key: nextKey(),
    id: d.id,
    name: d.name ?? '',
    description: d.description ?? '',
    mandatory: !!d.mandatory,
    mimeTypeId: d.mimeType?.id ?? '',
    type: d.type === 'EIDAS' ? 'EIDAS' : 'UPLOAD',
  };
}

export function fromDocDraft(d: DocDraft): DocumentTemplate {
  const out: DocumentTemplate = {
    name: d.name.trim(),
    description: d.description.trim(),
    mandatory: d.mandatory,
    mimeType: { id: d.mimeTypeId },
    type: d.type,
  };
  if (d.id) out.id = d.id;
  return out;
}
