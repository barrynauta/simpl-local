/** Saves a blob as a file in the browser. */
export function saveFile(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

/** D35 file names. */
export function latestFileName(name: string): string {
  return `${name}.ttl`;
}

export function versionFileName(name: string, version: string): string {
  return `${name}-${version}.ttl`;
}
