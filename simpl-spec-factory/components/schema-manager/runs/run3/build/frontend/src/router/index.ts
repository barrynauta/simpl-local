import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import SchemaListView from '@/views/SchemaListView.vue'
import SchemaDetailView from '@/views/SchemaDetailView.vue'
import CreateSchemaView from '@/views/CreateSchemaView.vue'
import NewVersionView from '@/views/NewVersionView.vue'

export const routes: RouteRecordRaw[] = [
  { path: '/', name: 'schemas', component: SchemaListView },
  { path: '/schemas/new', name: 'create-schema', component: CreateSchemaView },
  { path: '/schemas/:name', name: 'schema', component: SchemaDetailView, props: true },
  { path: '/schemas/:name/versions/new', name: 'new-version', component: NewVersionView, props: true },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

export function createAppRouter() {
  return createRouter({ history: createWebHistory(), routes })
}
