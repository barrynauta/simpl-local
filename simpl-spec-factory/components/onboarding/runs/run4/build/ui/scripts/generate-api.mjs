// Generates the typed API clients from the published OpenAPI files (decision E7, build.yaml stack.ui).
// Run with `npm run generate:api` (needs Java 11 or newer for openapi-generator 7.28.0, pinned in openapitools.json).
// The generated code is committed under src/app/api/generated/ so the Docker build needs no Java.
// The OpenAPI files are copied, unchanged, from the read-only input set into openapi/.
import { execFileSync } from 'node:child_process';
import { copyFileSync, mkdirSync, rmSync, existsSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const input = process.env.SPEC_INPUT_DIR ?? resolve(root, '../../input/specs');

const specs = [
  { name: 'onboarding-v1', src: 'api/onboarding-be/onboarding-v1.yaml' },
  { name: 'onboarding-tier1-v2', src: 'api/onboarding-be/onboarding-tier1-v2.yaml' },
  { name: 'applicationinfo-v1', src: 'api/onboarding-be/applicationinfo-v1.yaml' },
  { name: 'identityprovider-tier1-v2', src: 'consumed-api/identityprovider/identityprovider-tier1-v2.yaml' },
];

mkdirSync(join(root, 'openapi'), { recursive: true });
for (const s of specs) {
  const from = join(input, s.src);
  const to = join(root, 'openapi', `${s.name}.yaml`);
  if (existsSync(from)) copyFileSync(from, to);
  const out = join(root, 'src/app/api/generated', s.name);
  rmSync(out, { recursive: true, force: true });
  execFileSync(
    'npx',
    [
      'openapi-generator-cli', 'generate',
      '-g', 'typescript-angular',
      '-i', to,
      '-o', out,
      '--skip-validate-spec',
      '--additional-properties',
      [
        'ngVersion=21.0.0',
        'providedIn=root',
        'fileNaming=kebab-case',
        'stringEnums=true',
        'enumPropertyNaming=original',
        'supportsES6=true',
        'withInterfaces=false',
        'useSingleRequestParameter=false',
      ].join(','),
    ],
    { stdio: 'inherit', cwd: root },
  );
  for (const junk of ['.openapi-generator', '.openapi-generator-ignore', 'git_push.sh', 'README.md', '.gitignore', 'package.json', 'tsconfig.json', 'ng-package.json']) {
    rmSync(join(out, junk), { recursive: true, force: true });
  }
}
console.log('API clients generated in src/app/api/generated/');
