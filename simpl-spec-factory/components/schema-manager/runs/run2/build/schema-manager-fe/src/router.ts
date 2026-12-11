import { createRouter, createWebHistory, type RouterHistory } from 'vue-router';
import SchemaListView from './views/SchemaListView.vue';
import CreateSchemaView from './views/CreateSchemaView.vue';
import SchemaDetailView from './views/SchemaDetailView.vue';
import NewVersionView from './views/NewVersionView.vue';

export function createAppRouter(history: RouterHistory = createWebHistory()) {
  return createRouter({
    history,
    routes: [
      { path: '/', name: 'list', component: SchemaListView },
      { path: '/schemas/new', name: 'create', component: CreateSchemaView },
      { path: '/schemas/:name', name: 'detail', component: SchemaDetailView, props: true },
      { path: '/schemas/:name/versions/new', name: 'newVersion', component: NewVersionView, props: true },
      { path: '/:pathMatch(.*)*', redirect: '/' },
    ],
  });
}
