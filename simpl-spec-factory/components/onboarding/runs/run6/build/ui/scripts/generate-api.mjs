// Generates the TypeScript Angular API clients from the published OpenAPI files in openapi/.
// Run with `npm run generate:api` (needs Java 11 or newer). The output is committed under
// src/app/api/generated/ so that the Docker build needs no Java.
import { execFileSync } from 'node:child_process';
import { rmSync } from 'node:fs';
import { join } from 'node:path';

const specs = [
  { file: 'onboarding-v1.yaml', out: 'onboarding' },
  { file: 'onboarding-tier1-v2.yaml', out: 'onboarding-tier1' },
  { file: 'applicationinfo-v1.yaml', out: 'applicationinfo' },
  { file: 'identityprovider-tier1-v2.yaml', out: 'identityprovider' },
  { file: 'securityattributesprovider-tier1-v2.yaml', out: 'securityattributesprovider' },
];

const props = [
  'ngVersion=21.0.0',
  'providedIn=none',
  'supportsES6=true',
  'stringEnums=true',
  'enumPropertyNaming=original',
  'withInterfaces=false',
  'paramNaming=original',
  'fileNaming=kebab-case',
].join(',');

for (const s of specs) {
  const out = join('src', 'app', 'api', 'generated', s.out);
  rmSync(out, { recursive: true, force: true });
  execFileSync(
    'npx',
    [
      'openapi-generator-cli',
      'generate',
      '-g',
      'typescript-angular',
      '-i',
      join('openapi', s.file),
      '-o',
      out,
      '--skip-validate-spec',
      '--additional-properties',
      props,
      '--global-property',
      'apiTests=false,modelTests=false,apiDocs=false,modelDocs=false',
    ],
    { stdio: 'inherit' },
  );
}
