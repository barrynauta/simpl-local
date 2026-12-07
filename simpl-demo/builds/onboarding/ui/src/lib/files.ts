import { api } from './api';
import type { RequestDocument } from './types';

export const MAX_DOCUMENT_BYTES = 10 * 1024 * 1024;

export function readBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const s = String(reader.result ?? '');
      const i = s.indexOf(',');
      resolve(i >= 0 ? s.substring(i + 1) : s);
    };
    reader.onerror = () => reject(reader.error ?? new Error('The file could not be read'));
    reader.readAsDataURL(file);
  });
}

/** Downloads a document with its original file name and MIME type (SIMPL-4652, SIMPL-4653). */
export async function downloadDocument(requestId: string, documentId: string): Promise<void> {
  const doc = await api<RequestDocument>(
    'GET',
    `/v1/onboardingRequests/${requestId}/documents/${documentId}`,
  );
  const binary = atob(doc.content ?? '');
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  const blob = new Blob([bytes], { type: doc.mimeType?.value || 'application/octet-stream' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = doc.filename || 'document';
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 10000);
}
