import { request } from './client';

export type SchemaType = 'RESOURCE' | 'SEARCH';
export type SchemaStatus = 'PUBLISHED' | 'REVOKED';
export const RESOURCE_TYPES = ['Data', 'Application', 'Infrastructure'] as const;

/** An item of GET /schemas (D30). */
export interface SchemaItem {
  name: string;
  title: string;
  description: string;
  resourceType?: string;
  schemaType: SchemaType;
  version: string;
  changelog?: string;
  status: SchemaStatus;
  created?: string;
  modified?: string;
}

/** An item of GET /schemas/{schemaName}/versions (D30). */
export interface VersionItem {
  name: string;
  graphName: string | null;
  version: string;
  changelog: string | null;
  created: string | null;
  schemaType: SchemaType;
}

export interface Page<T> {
  page: number;
  totalPages: number;
  total: number;
  pageSize: number;
  next: string | null;
  metadata: T[];
}

export interface ValidationWarning {
  code?: string;
  description?: string;
  location?: string;
}

export interface ListFilter {
  schemaType: SchemaType;
  status?: SchemaStatus;
  resourceType?: string;
  page: number;
  pageSize: number;
}

const enc = encodeURIComponent;

export async function listSchemas(filter: ListFilter): Promise<Page<SchemaItem>> {
  const query = new URLSearchParams({ schemaType: filter.schemaType });
  if (filter.status) {
    query.set('status', filter.status);
  }
  // D34: never send resourceType with SEARCH.
  if (filter.resourceType && filter.schemaType !== 'SEARCH') {
    query.set('resourceType', filter.resourceType);
  }
  query.set('page', String(filter.page));
  query.set('pageSize', String(filter.pageSize));
  const response = await request(`/schemas?${query.toString()}`);
  return (await response.json()) as Page<SchemaItem>;
}

export async function listVersions(
  name: string,
  schemaType: SchemaType,
  page: number,
  pageSize: number,
): Promise<Page<VersionItem>> {
  const query = new URLSearchParams({ schemaType, page: String(page), pageSize: String(pageSize) });
  const response = await request(`/schemas/${enc(name)}/versions?${query.toString()}`);
  return (await response.json()) as Page<VersionItem>;
}

export interface CreateSchemaForm {
  name: string;
  title: string;
  description: string;
  schemaType: SchemaType;
  resourceType?: string;
  file: File;
}

export interface CreateSchemaResult {
  schemaName: string;
  schemaVersion: string;
  validationWarnings?: ValidationWarning[] | null;
}

export async function createSchema(form: CreateSchemaForm): Promise<CreateSchemaResult> {
  const body = new FormData();
  body.append('name', form.name);
  body.append('title', form.title);
  body.append('description', form.description);
  body.append('schemaType', form.schemaType);
  if (form.schemaType === 'RESOURCE' && form.resourceType) {
    body.append('resourceType', form.resourceType);
  }
  body.append('schemaFile', form.file, form.file.name);
  const response = await request('/schemas', { method: 'POST', body });
  return (await response.json()) as CreateSchemaResult;
}

export interface CreateVersionForm {
  schemaType: SchemaType;
  changelog: string;
  file: File;
}

export interface CreateVersionResult {
  name: string;
  version: string;
  status: SchemaStatus;
  validationWarnings?: ValidationWarning[] | null;
}

export async function createVersion(name: string, form: CreateVersionForm): Promise<CreateVersionResult> {
  const body = new FormData();
  body.append('changelog', form.changelog);
  body.append('schemaType', form.schemaType);
  body.append('schemaFile', form.file, form.file.name);
  const response = await request(`/schemas/${enc(name)}/versions`, { method: 'POST', body });
  return (await response.json()) as CreateVersionResult;
}

export async function revokeSchema(name: string, schemaType: SchemaType): Promise<void> {
  await request(`/schemas/${enc(name)}?schemaType=${schemaType}`, {
    method: 'PATCH',
    body: JSON.stringify({ status: 'REVOKED' }),
    contentType: 'application/json',
  });
}

/** D16: the latest content. */
export async function downloadLatest(name: string, schemaType: SchemaType): Promise<Blob> {
  const response = await request(`/schemas/${enc(name)}?schemaType=${schemaType}`, { accept: 'text/turtle' });
  return response.blob();
}

/** D35: one version. */
export async function downloadVersion(name: string, version: string, schemaType: SchemaType): Promise<Blob> {
  const response = await request(`/schemas/${enc(name)}/${enc(version)}?schemaType=${schemaType}`, {
    accept: 'text/turtle',
  });
  return response.blob();
}
