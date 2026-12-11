// Module federation container (ES module form). A shell loads this file, calls init() and get('./app'),
// then places <offboarding-app></offboarding-app>. The file sits next to main.js of the same build.
const modules = {
  './app': () => import('./main.js').then(() => ({ tag: 'offboarding-app' })),
};

export function init() {
  return Promise.resolve();
}

export function get(name) {
  const factory = modules[name];
  return factory
    ? Promise.resolve(() => factory())
    : Promise.reject(new Error('offboarding remote: unknown module ' + name));
}

if (typeof window !== 'undefined') {
  window.offboarding = { get, init };
}
