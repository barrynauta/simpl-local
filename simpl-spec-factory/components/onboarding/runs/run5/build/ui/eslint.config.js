// @ts-check
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');

/** angular-eslint 'all' configs. Every rule switched off has its reason in UI-NOTES.md. */
module.exports = tseslint.config(
  { ignores: ['src/generated/**', 'dist/**', 'coverage/**', 'e2e/**', 'playwright-report/**', 'test-results/**', '.angular/**'] },
  {
    files: ['**/*.ts'],
    extends: [...tseslint.configs.recommended, ...angular.configs.tsAll],
    processor: angular.processInlineTemplates,
    languageOptions: { parserOptions: { projectService: true, tsconfigRootDir: __dirname } },
    rules: {
      '@angular-eslint/directive-selector': ['error', { type: 'attribute', prefix: 'app', style: 'camelCase' }],
      '@angular-eslint/component-selector': ['error', { type: 'element', prefix: 'app', style: 'kebab-case' }],
    },
  },
  {
    files: ['**/*.html'],
    extends: [...angular.configs.templateAll],
    rules: {
      // Signals are read by calling them in templates; this rule forbids exactly that.
      '@angular-eslint/template/no-call-expression': 'off',
      // English-only UI with verbatim story texts; no i18n extraction in scope (see UI-NOTES.md).
      '@angular-eslint/template/i18n': 'off',
      // Detail pages have one @if per status rule; splitting them hides the role and status logic.
      '@angular-eslint/template/cyclomatic-complexity': 'off',
    },
  },
);
