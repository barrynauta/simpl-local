<script setup lang="ts">
import { computed, ref } from 'vue'
import type { DocumentTemplate, EidasAttribute, Rule } from '../api'
import { RULE_TYPE, STRATEGY } from '../labels'
import { MAX_DEPTH, fromLocal, newRule, ruleErrors, toLocal } from '../rules'
import ConfirmDialog from './ConfirmDialog.vue'

// One rule in edit mode (SIMPL-7923, 10511, 8500, 20250). Composite children are edited recursively.
const props = defineProps<{ rule: Rule; depth: number; docs: DocumentTemplate[]; attrs: EidasAttribute[]; eidasEnabled: boolean }>()
const emit = defineEmits<{ remove: [] }>()
const top = computed(() => props.depth === 1)
const ownErrors = computed(() => ruleErrors(props.rule, props.depth, props.attrs, false))
const childToRemove = ref<number | null>(null)
const docOptions = computed(() => props.docs.filter((d) => (props.rule.ruleType === 'EIDAS' ? d.type === 'EIDAS' : d.type !== 'EIDAS')))
const attrOptions = computed(() => props.attrs.filter((a) => a.personType === props.rule.eidasPersonType))

const since = computed({ get: () => toLocal(props.rule.validSince), set: (v: string) => (props.rule.validSince = fromLocal(v) ?? '') })
const until = computed({ get: () => toLocal(props.rule.validTo), set: (v: string) => (props.rule.validTo = fromLocal(v)) })
const docId = computed({
  get: () => props.rule.documentTemplate?.id ?? '',
  set: (v: string) => (props.rule.documentTemplate = v ? { id: v } : undefined),
})
const attrId = computed({
  get: () => props.rule.eidasAttribute?.id ?? '',
  set: (v: string) => (props.rule.eidasAttribute = v ? { id: v } : undefined),
})
function addChild(type: string) {
  props.rule.rules = [...(props.rule.rules ?? []), newRule(type, false, props.docs)]
}
function removeChild() {
  if (childToRemove.value !== null) props.rule.rules?.splice(childToRemove.value, 1)
  childToRemove.value = null
}
</script>

<template>
  <div :class="['rounded border p-3 space-y-2', ownErrors.length ? 'border-red-400' : 'border-slate-200']" data-testid="rule-editor">
    <div class="flex items-center justify-between">
      <span class="badge bg-slate-100" data-testid="rule-type">{{ RULE_TYPE[rule.ruleType] }}</span>
      <button class="text-red-700" title="Delete rule" aria-label="Delete rule" data-testid="rule-remove" @click="emit('remove')">🗑</button>
    </div>
    <div class="grid grid-cols-1 gap-2 md:grid-cols-2">
      <label><span class="label">Rule Name</span><input v-model="rule.name" class="field" maxlength="255" data-testid="rule-name" /></label>
      <label><span class="label">Rule Description</span><input v-model="rule.description" class="field" maxlength="500" data-testid="rule-description" /></label>
      <label v-if="rule.ruleType !== 'COMPOSITE'"><span class="label">Document</span>
        <select v-model="docId" class="field" data-testid="rule-document">
          <option value="" disabled>Select a document</option>
          <option v-for="d in docOptions" :key="d.id" :value="d.id">{{ d.name }}</option>
        </select></label>
      <label v-if="rule.ruleType === 'DOCUMENT_CONTENT_CHECK'"><span class="label">Validation endpoint (https)</span>
        <input v-model="rule.validationUri" class="field" maxlength="2048" data-testid="rule-uri" /></label>
      <label v-if="rule.ruleType === 'COMPOSITE'"><span class="label">Strategy</span>
        <select v-model="rule.strategy" class="field" data-testid="rule-strategy"><option v-for="(l, v) in STRATEGY" :key="v" :value="v">{{ l }}</option></select></label>
      <label><span class="label">Valid From</span><input v-model="since" type="datetime-local" class="field" data-testid="rule-valid-from" /></label>
      <label><span class="label">Valid To</span><input v-model="until" type="datetime-local" class="field" data-testid="rule-valid-to" /></label>
    </div>
    <template v-if="rule.ruleType === 'EIDAS'">
      <fieldset class="flex gap-4"><legend class="label">Applicable To</legend>
        <label><input v-model="rule.eidasPersonType" type="radio" value="NATURAL_PERSON" @change="attrId = ''" /> Natural Person</label>
        <label><input v-model="rule.eidasPersonType" type="radio" value="LEGAL_PERSON" @change="attrId = ''" /> Legal Person</label>
      </fieldset>
      <div class="grid grid-cols-1 gap-2 md:grid-cols-3">
        <label><span class="label">eIDAS Attribute</span>
          <select v-model="attrId" class="field" data-testid="rule-eidas-attribute">
            <option value="" disabled>Select an attribute</option>
            <option v-for="a in attrOptions" :key="a.id" :value="a.id">{{ a.humanReadableName ?? a.friendlyName }}</option>
          </select></label>
        <label><span class="label">Condition</span>
          <select v-model="rule.eidasAttributeCondition" class="field" data-testid="rule-condition"><option value="IS_PRESENT">IS PRESENT</option><option value="CONTAINS">CONTAINS</option></select></label>
        <label><span class="label">Value</span>
          <input v-model="rule.eidasAttributeValue" class="field" maxlength="255" :disabled="rule.eidasAttributeCondition !== 'CONTAINS'" data-testid="rule-value" /></label>
      </div>
    </template>
    <div v-if="top" class="flex gap-4 text-sm">
      <label><input v-model="rule.active" type="checkbox" data-testid="rule-active" /> enabled</label>
      <label><input v-model="rule.forApproval" type="checkbox" data-testid="rule-autoapprove" /> Autoapprove</label>
      <label><input v-model="rule.required" type="checkbox" data-testid="rule-required" /> Required</label>
    </div>
    <ul v-if="ownErrors.length" class="text-xs text-red-700" data-testid="rule-errors"><li v-for="e in ownErrors" :key="e">{{ e }}</li></ul>
    <div v-if="rule.ruleType === 'COMPOSITE'" class="space-y-2 border-l-2 border-slate-200 pl-3" data-testid="rule-children">
      <RuleEditor v-for="(c, i) in rule.rules" :key="i" :rule="c" :depth="depth + 1" :docs="docs" :attrs="attrs" :eidas-enabled="eidasEnabled" @remove="childToRemove = i" />
      <div class="flex flex-wrap gap-2 text-sm">
        <span class="text-slate-500">Add child rule:</span>
        <button class="btn" :disabled="(rule.rules?.length ?? 0) >= 10" data-testid="child-presence" @click="addChild('DOCUMENT_PRESENCE_CHECK')">Presence check</button>
        <button class="btn" :disabled="(rule.rules?.length ?? 0) >= 10" data-testid="child-content" @click="addChild('DOCUMENT_CONTENT_CHECK')">Content check</button>
        <button class="btn" :disabled="(rule.rules?.length ?? 0) >= 10 || depth >= MAX_DEPTH" data-testid="child-composite" @click="addChild('COMPOSITE')">Composite</button>
      </div>
    </div>
    <ConfirmDialog :visible="childToRemove !== null" title="Remove child rule" confirm-label="Remove" danger @confirm="removeChild" @cancel="childToRemove = null">
      <p>Remove this child rule from the composite rule?</p>
    </ConfirmDialog>
  </div>
</template>
