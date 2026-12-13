// Stubs of the services outside the Schema Manager (D41, D42), for the local stack only.
// Port 8081: Identity Provider (participants). Port 8082: Authentication Provider (identity attributes).
// Port 8086: Vocabulary Manager, answering the calls of simpl-semantic-validation-sdk.
// Every answer is JSON. State is in memory. See INTERFACES.md for the shapes.
import http from 'node:http';

const participants = [
  { id: 'provider-data', contactEmail: 'data.provider@participant.example', attributes: [{ code: 'DATA_PROVIDER', enabled: true }] },
  { id: 'provider-app', contactEmail: 'app.provider@participant.example', attributes: [{ code: 'APP_PROVIDER', enabled: true }] },
  { id: 'provider-infra', contactEmail: 'infra.provider@participant.example', attributes: [{ code: 'INFRA_PROVIDER', enabled: true }] },
  { id: 'provider-disabled', contactEmail: 'disabled.provider@participant.example', attributes: [{ code: 'DATA_PROVIDER', enabled: false }] },
  { id: 'consumer', contactEmail: 'consumer@participant.example', attributes: [{ code: 'CONSUMER', enabled: true }] },
  { id: 'provider-no-mail', contactEmail: '', attributes: [{ code: 'DATA_PROVIDER', enabled: true }] },
];

// Registered external vocabularies: { name, namespaceUri, aliasUris, content (Turtle) }.
const externalVocabularies = [];
const MAX_BODY = 1024 * 1024;

function send(res, status, body) {
  const text = JSON.stringify(body);
  res.writeHead(status, { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(text) });
  res.end(text);
}

function readBody(req) {
  return new Promise((resolve) => {
    let size = 0;
    const chunks = [];
    req.on('data', (c) => {
      size += c.length;
      if (size <= MAX_BODY) chunks.push(c);
    });
    req.on('end', () => {
      try {
        resolve(chunks.length ? JSON.parse(Buffer.concat(chunks).toString('utf8')) : {});
      } catch {
        resolve(null);
      }
    });
  });
}

function collection(items) {
  return { items, page: 1, total: items.length, pageSize: 20, totalPages: items.length ? 1 : 0, self: null, first: null, prev: null, next: null, last: null };
}

function strip(uri) {
  return typeof uri === 'string' ? uri.replace(/[#/]+$/, '') : '';
}

const identityProvider = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://stub');
  if (req.method === 'GET' && url.pathname === '/participants') {
    const page = Math.max(0, parseInt(url.searchParams.get('page') ?? '0', 10) || 0);
    const size = Math.min(100, Math.max(1, parseInt(url.searchParams.get('size') ?? '20', 10) || 20));
    const content = participants.slice(page * size, page * size + size).map(({ id, contactEmail }) => ({ id, contactEmail }));
    return send(res, 200, { content, totalPages: Math.ceil(participants.length / size), totalElements: participants.length });
  }
  if (url.pathname === '/health') return send(res, 200, { status: 'UP' });
  return send(res, 404, { error: 'not found' });
});

const authenticationProvider = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://stub');
  const match = url.pathname.match(/^\/participants\/([A-Za-z0-9._-]{1,128})\/identity-attributes$/);
  if (req.method === 'GET' && match) {
    const participant = participants.find((p) => p.id === match[1]);
    return participant ? send(res, 200, participant.attributes) : send(res, 404, { error: 'not found' });
  }
  return send(res, 404, { error: 'not found' });
});

const vocabularyManager = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://stub');
  if (req.method === 'POST' && url.pathname === '/vocabularies/searches') {
    await readBody(req);
    return send(res, 200, collection([]));
  }
  if (req.method === 'POST' && url.pathname === '/external-vocabulary/searches') {
    const body = await readBody(req);
    if (body === null) return send(res, 400, { error: 'bad json' });
    const wanted = strip(body.namespaceUri ?? body.aliasUri);
    const found = externalVocabularies.filter(
      (v) => strip(v.namespaceUri) === wanted || (v.aliasUris ?? []).some((a) => strip(a) === wanted),
    );
    return send(res, 200, collection(found.map((v) => ({
      href: `/external-vocabularies/${v.name}`, name: v.name, namespaceUri: v.namespaceUri, aliasUris: v.aliasUris ?? [],
    }))));
  }
  const content = url.pathname.match(/^\/external-vocabularies\/([A-Za-z0-9._-]{1,128})\/content$/);
  if (req.method === 'GET' && content) {
    const v = externalVocabularies.find((x) => x.name === content[1]);
    if (!v) return send(res, 404, { error: 'not found' });
    res.writeHead(200, { 'Content-Type': 'text/turtle' });
    return res.end(v.content ?? '');
  }
  // Test hook: register an external vocabulary so its namespace resolves (D42).
  if (req.method === 'POST' && url.pathname === '/__stub/external-vocabularies') {
    const body = await readBody(req);
    if (!body || typeof body.name !== 'string' || typeof body.namespaceUri !== 'string') {
      return send(res, 400, { error: 'name and namespaceUri are required' });
    }
    if (externalVocabularies.length >= 1000) return send(res, 409, { error: 'too many' });
    externalVocabularies.push({ name: body.name, namespaceUri: body.namespaceUri, aliasUris: body.aliasUris ?? [], content: body.content ?? '' });
    return send(res, 201, { name: body.name });
  }
  if (url.pathname === '/health') return send(res, 200, { status: 'UP' });
  return send(res, 404, { error: 'not found' });
});

identityProvider.listen(8081);
authenticationProvider.listen(8082);
vocabularyManager.listen(8086);
for (const signal of ['SIGTERM', 'SIGINT']) {
  process.on(signal, () => {
    identityProvider.close();
    authenticationProvider.close();
    vocabularyManager.close();
    process.exit(0);
  });
}
console.log(JSON.stringify({ level: 'INFO', message: 'stubs listening', ports: [8081, 8082, 8086] }));
