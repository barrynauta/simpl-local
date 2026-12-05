<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import AppDialog from './AppDialog.vue';

const props = defineProps<{ catalogue: string[] | null; present: string[] }>();
const visible = defineModel<boolean>('visible', { required: true });
const emit = defineEmits<{ add: [codes: string[]] }>();
const chosen = ref<string[]>([]);
const freeText = ref('');

const available = computed(() => (props.catalogue ?? []).filter((c) => !props.present.includes(c)));

watch(visible, (v) => {
  if (v) {
    chosen.value = [];
    freeText.value = '';
  }
});

function add(): void {
  const codes = props.catalogue
    ? chosen.value
    : freeText.value
        .split(',')
        .map((c) => c.trim())
        .filter((c) => c.length > 0 && !props.present.includes(c));
  emit('add', codes);
  visible.value = false;
}
const canAdd = computed(() => (props.catalogue ? chosen.value.length > 0 : freeText.value.trim().length > 0));
</script>

<template>
  <AppDialog v-model:visible="visible" header="Add Attribute" testid="attribute-picker">
    <fieldset v-if="catalogue">
      <legend class="label">Identity attributes of the data space</legend>
      <p v-if="available.length === 0" class="text-sm text-slate-600">
        All identity attributes are already selected.
      </p>
      <label v-for="c in available" :key="c" class="flex items-center gap-2 py-1">
        <input v-model="chosen" type="checkbox" :value="c" :data-testid="'attribute-option-' + c" />
        <span>{{ c }}</span>
      </label>
    </fieldset>
    <div v-else>
      <label for="attribute-code" class="label">Identity attribute code</label>
      <input id="attribute-code" v-model="freeText" class="input" type="text" data-testid="attribute-code" />
      <p class="text-xs text-slate-500 mt-1">
        The catalogue of the data space is not available. Separate several codes with a comma.
      </p>
    </div>
    <template #footer>
      <button type="button" class="btn-secondary" data-testid="dialog-cancel" @click="visible = false">
        Cancel
      </button>
      <button type="button" class="btn-primary" :disabled="!canAdd" data-testid="attribute-add" @click="add">
        Add
      </button>
    </template>
  </AppDialog>
</template>
