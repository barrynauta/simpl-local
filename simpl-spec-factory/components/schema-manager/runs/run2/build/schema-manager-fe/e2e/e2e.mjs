// End-to-end checks of the UI container and of the error paths through its nginx proxy.
// Usage: BASE_URL=http://localhost:4533 TOKEN_URL=... npm run e2e
const BASE_URL = process.env.BASE_URL ?? 'http://localhost:4533';
const TOKEN_URL = process.env.TOKEN_URL ?? 'http://localhost:8293/realms/simpl/protocol/openid-connect/token';
const CLIENT_ID = process.env.CLIENT_ID ?? 'schema-tests';
const PASSWORD = process.env.PASSWORD ?? 'Password1!';

let failures = 0;

function check(name, condition, info = '') {
  if (condition) {
    console.log(`PASS ${name}`);
  } else {
    failures += 1;
    console.log(`FAIL ${name} ${info}`);
  }
}

async function token(username) {
  const response = await fetch(TOKEN_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'password', client_id: CLIENT_ID, username, password: PASSWORD }),
  });
  if (!response.ok) {
    throw new Error(`token for ${username}: HTTP ${response.status}`);
  }
  return (await response.json()).access_token;
}

async function problemOf(response) {
  const type = response.headers.get('content-type') ?? '';
  const body = await response.json().catch(() => ({}));
  return { type, body, parts: String(body.type ?? '').split(':') };
}

function createForm(fileName, content) {
  const form = new FormData();
  form.append('name', `E2eInvalid${Date.now()}`);
  form.append('title', 'E2E');
  form.append('description', 'E2E invalid file check');
  form.append('resourceType', 'Data');
  form.append('schemaFile', new Blob([content], { type: 'text/plain' }), fileName);
  return form;
}

async function main() {
  const index = await fetch(`${BASE_URL}/`);
  check('GET / answers the SPA', index.status === 200 && (await index.text()).includes('id="app"'));

  const deepLink = await fetch(`${BASE_URL}/schemas/SomeSchema`);
  check('SPA fallback serves index.html', deepLink.status === 200);

  const cfg = await fetch(`${BASE_URL}/config.json`);
  const cfgBody = await cfg.json().catch(() => ({}));
  check(
    'GET /config.json',
    cfg.status === 200 && typeof cfgBody.keycloakUrl === 'string' && cfgBody.apiBase === '/v1',
  );

  const health = await fetch(`${BASE_URL}/healthz`);
  check('GET /healthz', health.status === 200 && (await health.text()) === 'ok');

  const noToken = await fetch(`${BASE_URL}/v1/schemas`);
  const p401 = await problemOf(noToken);
  check(
    'no token gives 401 problem',
    noToken.status === 401 &&
      p401.type.includes('application/problem+json') &&
      p401.parts[3] === 'unauthorized',
    `${noToken.status} ${JSON.stringify(p401.body)}`,
  );

  const viewer = await token('ga-viewer');
  const forbidden = await fetch(`${BASE_URL}/v1/schemas`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${viewer}` },
    body: createForm('x.ttl', '@prefix a: <http://a/> .'),
  });
  const p403 = await problemOf(forbidden);
  check(
    'viewer gets 403 on create',
    forbidden.status === 403 && p403.parts[3] === 'forbidden',
    `${forbidden.status}`,
  );

  const admin = await token('ga-admin');
  const missing = await fetch(`${BASE_URL}/v1/schemas/NoSuchSchemaE2e`, {
    headers: { Authorization: `Bearer ${admin}`, Accept: 'text/turtle' },
  });
  const p404 = await problemOf(missing);
  check(
    'unknown schema gives 404 problem',
    missing.status === 404 && p404.parts[3] === 'notFound' && p404.body.detail?.includes('NoSuchSchemaE2e'),
    `${missing.status} ${JSON.stringify(p404.body)}`,
  );

  const invalid = await fetch(`${BASE_URL}/v1/schemas`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${admin}` },
    body: createForm('schema.json', '{"not":"turtle"}'),
  });
  const p400 = await problemOf(invalid);
  check(
    'invalid file gives 400 problem with detail',
    invalid.status === 400 &&
      p400.parts[2] === 'simpl' &&
      p400.parts[3] === 'badRequest' &&
      Boolean(p400.body.detail),
    `${invalid.status} ${JSON.stringify(p400.body)}`,
  );

  const listed = await fetch(`${BASE_URL}/v1/schemas`, { headers: { Authorization: `Bearer ${admin}` } });
  check('admin can list schemas through the proxy', listed.status === 200);

  console.log(failures === 0 ? 'E2E OK' : `E2E FAILED: ${failures} check(s)`);
  process.exit(failures === 0 ? 0 : 1);
}

main().catch((error) => {
  console.error(`E2E ERROR ${error.message}`);
  process.exit(2);
});
