import { apiFetch, apiJson } from './client'

export type SchemaType = 'RESOURCE' | 'SEARCH'
export type SchemaStatus = 'PUBLISHED' | 'REVOKED'
export const RESOURCE_TYPES = ['Data', 'Application', 'Infrastructure'] as const
export const SCHEMA_TYPES: SchemaType[] = ['RESOURCE', 'SEARCH']
export const STATUSES: SchemaStatus[] = ['PUBLISHED', 'REVOKED']

/** An item of GET /schemas (D30). */
export interface SchemaItem {
  name: string
  title: string
  description: string
  resourceType?: string
  schemaType: SchemaType
  version: string
  changelog?: string | null
  status: SchemaStatus
  /** Extra field of this build (D30 allows it): creation time of the schema. */
  created?: string | null
}

/** An item of GET /schemas/{schemaName}/versions (D30). */
export interface VersionItem {
  name: string
  graphName?: string | null
  version: string
  changelog?: string | null
  created?: string | null
  schemaType: SchemaType
}

export interface Page<T> {
  page: number
  totalPages: number
  total: number
  pageSize: number
  next: string | null
  metadata: T[]
}

export interface ValidationIssue {
  code?: string
  description?: string
  location?: string
}

export interface CreateSchemaResult {
  schemaName: string
  schemaVersion: string
  validationWarnings?: ValidationIssue[]
}

export interface NewVersionResult {
  name: string
  version: string
  status: SchemaStatus
  validationWarnings?: ValidationIssue[]
}

export interface ListFilter {
  status?: SchemaStatus | ''
  schemaType: SchemaType
  resourceType?: string
  page: number
  pageSize: number
}

/** Query of GET /schemas. resourceType is never sent with SEARCH (D34). */
export function listQuery(filter: ListFilter): string {
  const query = new URLSearchParams()
  if (filter.status) query.set('status', filter.status)
  query.set('schemaType', filter.schemaType)
  if (filter.schemaType === 'RESOURCE' && filter.resourceType) query.set('resourceType', filter.resourceType)
  query.set('page', String(filter.page))
  query.set('pageSize', String(filter.pageSize))
  return query.toString()
}

export function listSchemas(filter: ListFilter): Promise<Page<SchemaItem>> {
  return apiJson<Page<SchemaItem>>(`/schemas?${listQuery(filter)}`)
}

export function listVersions(
  name: string,
  schemaType: SchemaType,
  page: number,
  pageSize: number,
): Promise<Page<VersionItem>> {
  const query = new URLSearchParams({ schemaType, page: String(page), pageSize: String(pageSize) })
  return apiJson<Page<VersionItem>>(`/schemas/${encodeURIComponent(name)}/versions?${query}`)
}

export interface CreateSchemaInput {
  name: string
  title: string
  description: string
  schemaType: SchemaType
  resourceType?: string
  file: File
}

/** POST /schemas as multipart (D5): name, title, description, schemaType, resourceType (RESOURCE only), schemaFile. */
export function createSchema(input: CreateSchemaInput): Promise<CreateSchemaResult> {
  const form = new FormData()
  form.append('name', input.name)
  form.append('title', input.title)
  form.append('description', input.description)
  form.append('schemaType', input.schemaType)
  if (input.schemaType === 'RESOURCE' && input.resourceType) form.append('resourceType', input.resourceType)
  form.append('schemaFile', input.file, input.file.name)
  return apiJson<CreateSchemaResult>('/schemas', { method: 'POST', body: form })
}

/** POST /schemas/{schemaName}/versions (D14): schemaFile, changelog and the schemaType of the schema. */
export function createVersion(
  name: string,
  schemaType: SchemaType,
  changelog: string,
  file: File,
): Promise<NewVersionResult> {
  const form = new FormData()
  form.append('schemaFile', file, file.name)
  form.append('changelog', changelog)
  form.append('schemaType', schemaType)
  return apiJson<NewVersionResult>(`/schemas/${encodeURIComponent(name)}/versions`, {
    method: 'POST',
    body: form,
  })
}

/** PATCH /schemas/{schemaName} with {"status":"REVOKED"} (D9). */
export function revokeSchema(name: string, schemaType: SchemaType): Promise<unknown> {
  return apiJson(`/schemas/${encodeURIComponent(name)}?schemaType=${schemaType}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ status: 'REVOKED' }),
  })
}

/** Turtle content: the latest version (GET /schemas/{name}, D16) or one version (D17). */
export async function fetchContent(name: string, schemaType: SchemaType, version?: string): Promise<Blob> {
  const path = version
    ? `/schemas/${encodeURIComponent(name)}/${encodeURIComponent(version)}?schemaType=${schemaType}`
    : `/schemas/${encodeURIComponent(name)}?schemaType=${schemaType}`
  const response = await apiFetch(path, { headers: { Accept: 'text/turtle' } })
  return response.blob()
}

/** File names of downloads (D35). */
export function downloadFileName(name: string, version?: string): string {
  return version ? `${name}-${version}.ttl` : `${name}.ttl`
}
