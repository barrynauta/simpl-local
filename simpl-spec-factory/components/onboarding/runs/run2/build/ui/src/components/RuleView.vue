<script setup lang="ts">
import { ref } from 'vue'
import type { DocumentTemplate, Rule } from '../api'
import { RULE_TYPE, STRATEGY, PERSON, CONDITION, fmt } from '../labels'
// Read-only rule preview; composite rules expand to show their children (SIMPL-8500/AC1, AC2).
const props = defineProps<{ rule: Rule; docs: DocumentTemplate[] }>()
const open = ref(false)
const docName = (id?: string) => props.docs.find((d) => d.id === id)?.name ?? ''
</script>

<template>
  <div class="rounded border border-slate-200 p-2" data-testid="rule">
    <button class="flex w-full items-center justify-between text-left" data-testid="rule-title" @click="open = !open">
      <span><span class="font-medium" data-testid="rule-name">{{ rule.name }}</span>
        <span class="ml-2 badge bg-slate-100">{{ RULE_TYPE[rule.ruleType] }}</span>
        <span v-if="rule.active === false" class="ml-1 badge bg-slate-200">disabled</span></span>
      <span class="text-slate-500">{{ open ? '▾' : '▸' }}</span>
    </button>
    <div v-if="open" class="mt-2 space-y-1 text-sm" data-testid="rule-detail">
      <p class="whitespace-pre-wrap">{{ rule.description }}</p>
      <p v-if="rule.documentTemplate">Document: {{ rule.documentTemplate.name ?? docName(rule.documentTemplate.id) }}</p>
      <p v-if="rule.validationUri">Endpoint: {{ rule.validationUri }}</p>
      <p v-if="rule.strategy">Strategy: {{ STRATEGY[rule.strategy] }}</p>
      <p v-if="rule.eidasPersonType">{{ PERSON[rule.eidasPersonType] }}: {{ rule.eidasAttribute?.friendlyName }} {{ CONDITION[rule.eidasAttributeCondition ?? ''] }} {{ rule.eidasAttributeValue }}</p>
      <p>Valid from {{ fmt(rule.validSince) }}<span v-if="rule.validTo"> to {{ fmt(rule.validTo) }}</span></p>
      <p v-if="rule.required !== undefined">Required: {{ rule.required ? 'yes' : 'no' }} · Autoapprove: {{ rule.forApproval ? 'yes' : 'no' }}</p>
      <div v-if="rule.rules?.length" class="space-y-1 border-l-2 border-slate-200 pl-3">
        <RuleView v-for="(c, i) in rule.rules" :key="c.id ?? i" :rule="c" :docs="docs" />
      </div>
    </div>
  </div>
</template>
