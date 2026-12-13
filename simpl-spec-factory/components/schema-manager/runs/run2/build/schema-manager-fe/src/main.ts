import { createApp } from 'vue';
import App from './App.vue';
import { initKeycloak } from './auth';
import { loadConfig } from './config';
import { installPlugins } from './plugins';
import { createAppRouter } from './router';
import './style.css';

async function start(): Promise<void> {
  const cfg = await loadConfig();
  await initKeycloak(cfg);
  const app = createApp(App);
  installPlugins(app);
  app.use(createAppRouter());
  app.mount('#app');
}

void start();
