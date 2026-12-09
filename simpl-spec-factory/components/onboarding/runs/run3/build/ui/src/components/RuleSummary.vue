<script setup lang="ts">
import { ref } from 'vue';
import { CONDITION_LABELS, PERSON_TYPE_LABELS, RULE_TYPE_LABELS, STRATEGY_LABELS } from '../lib/labels';
import type { DocumentTemplate, Rule } from '../lib/types';

defineOptions({ name: 'RuleSummary' });
const props = defineProps<{ rule: Rule; documents: DocumentTemplate[]; depth: number }>();
const open = ref(false);
const docName = (id?: string) => props.documents.find((d) => d.id === id)?.name ?? '';
const day = (v?: string) => (v ? v.substring(0, 10) : '');
</script>

<template>
  <li class="py-2" data-testid="rule" :data-rule-name="rule.name">
    <div class="flex flex-wrap items-center gap-2">
      <button
        v-if="rule.ruleType === 'COMPOSITE'"
        type="button"
        class="font-medium text-blue-800 underline"
        :aria-expanded="open"
        data-testid="rule-expand"
        @click="open = !open"
      >
        {{ rule.name }}
      </button>
      <span v-else class="font-medium" data-testid="rule-name-view">{{ rule.name }}</span>
      <span class="text-xs rounded bg-slate-200 px-2 py-0.5" data-testid="rule-type-view">{{
        RULE_TYPE_LABELS[rule.ruleType]
      }}</span>
      <span v-if="rule.documentTemplate" class="text-sm" data-testid="rule-document-view"
        >Document: {{ docName(rule.documentTemplate.id) || rule.documentTemplate.name }}</span
      >
    </div>
    <p class="text-sm text-slate-700 plain-text">{{ rule.description }}</p>
    <p class="text-xs text-slate-600">
      Enabled: {{ rule.active ? 'Yes' : 'No' }}; Required: {{ rule.required ? 'Yes' : 'No' }}; Auto approval:
      {{ rule.forApproval ? 'Yes' : 'No' }}; Valid since {{ day(rule.validSince)
      }}<span v-if="rule.validTo">, valid to {{ day(rule.validTo) }}</span>
      <span v-if="rule.ruleType === 'COMPOSITE'"
        >; Strategy: {{ STRATEGY_LABELS[rule.strategy ?? 'ALL'] }}</span
      >
      <span v-if="rule.ruleType === 'DOCUMENT_CONTENT_CHECK'"
        >; Validation service URL: {{ rule.validationUri }}</span
      >
      <span v-if="rule.ruleType === 'EIDAS'">
        ; {{ PERSON_TYPE_LABELS[rule.eidasPersonType ?? ''] }};
        {{ rule.eidasAttribute?.humanReadableName || rule.eidasAttribute?.friendlyName }};
        {{ CONDITION_LABELS[rule.eidasAttributeCondition ?? '']
        }}<span v-if="rule.eidasAttributeValue"> "{{ rule.eidasAttributeValue }}"</span>
      </span>
    </p>
    <ul
      v-if="rule.ruleType === 'COMPOSITE' && open"
      class="ml-6 border-l border-slate-300 pl-3"
      data-testid="rule-children-view"
    >
      <RuleSummary
        v-for="(c, i) in rule.rules ?? []"
        :key="c.id || i"
        :rule="c"
        :documents="documents"
        :depth="depth + 1"
      />
    </ul>
  </li>
</template>
