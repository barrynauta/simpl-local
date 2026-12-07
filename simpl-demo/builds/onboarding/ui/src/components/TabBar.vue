<script setup lang="ts">
const props = defineProps<{
  tabs: { key: string; label: string; disabled?: boolean }[];
  idPrefix: string;
  label: string;
}>();
const active = defineModel<string>({ required: true });

function onKey(ev: KeyboardEvent, index: number): void {
  const enabled = props.tabs.filter((t) => !t.disabled);
  if (ev.key !== 'ArrowRight' && ev.key !== 'ArrowLeft') return;
  const current = enabled.findIndex((t) => t.key === props.tabs[index]?.key);
  const next = enabled[(current + (ev.key === 'ArrowRight' ? 1 : enabled.length - 1)) % enabled.length];
  if (next) {
    active.value = next.key;
    document.getElementById(`${props.idPrefix}-tab-${next.key}`)?.focus();
  }
}
</script>

<template>
  <div role="tablist" :aria-label="label" class="flex gap-1 border-b border-slate-300 mb-4">
    <button
      v-for="(t, i) in tabs"
      :id="`${idPrefix}-tab-${t.key}`"
      :key="t.key"
      type="button"
      role="tab"
      :aria-selected="active === t.key"
      :aria-controls="`${idPrefix}-panel-${t.key}`"
      :tabindex="active === t.key ? 0 : -1"
      :disabled="t.disabled"
      :data-testid="`${idPrefix}-tab-${t.key}`"
      :class="[
        'px-4 py-2 text-sm font-medium -mb-px border-b-2',
        active === t.key
          ? 'border-blue-700 text-blue-800'
          : 'border-transparent text-slate-600 hover:text-slate-900',
      ]"
      @click="active = t.key"
      @keydown="onKey($event, i)"
    >
      {{ t.label }}
    </button>
  </div>
</template>
