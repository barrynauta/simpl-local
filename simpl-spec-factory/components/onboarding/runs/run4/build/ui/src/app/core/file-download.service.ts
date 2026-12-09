import { Injectable } from '@angular/core';

/** Saves content as a file in the browser (an object URL and a temporary link). */
@Injectable({ providedIn: 'root' })
export class FileDownloadService {
  save(content: BlobPart, filename: string, mimeType = 'application/octet-stream'): void {
    const blob = new Blob([content], { type: mimeType || 'application/octet-stream' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.rel = 'noopener';
    a.style.display = 'none';
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}
