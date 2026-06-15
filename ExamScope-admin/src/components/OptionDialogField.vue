<template>
  <button type="button" class="option-dialog-trigger" @click="open">
    <span v-if="displayValue" class="option-dialog-value">{{ displayValue }}</span>
    <span v-else class="option-dialog-placeholder">请选择{{ field.label }}</span>
    <span class="option-dialog-action">选择</span>
  </button>

  <el-dialog
    v-model="visible"
    :title="`选择${field.label}`"
    width="680px"
    class="option-dialog"
    append-to-body
  >
    <div v-if="field.multiple" class="option-grid">
      <label
        v-for="option in field.options"
        :key="option"
        :class="['option-card', { active: draftValue.includes(option) }]"
      >
        <input v-model="draftValue" type="checkbox" :value="option" />
        <span>{{ option }}</span>
      </label>
    </div>
    <div v-else class="option-grid">
      <label
        v-for="option in field.options"
        :key="option"
        :class="['option-card', { active: draftValue === option }]"
      >
        <input v-model="draftValue" type="radio" :value="option" />
        <span>{{ option }}</span>
      </label>
    </div>

    <template #footer>
      <el-button @click="clear">清空</el-button>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  field: { type: Object, required: true },
  modelValue: { type: [String, Number, Array], default: '' }
})

const emit = defineEmits(['update:modelValue'])

const visible = ref(false)
const draftValue = ref(props.field.multiple ? [] : '')

const displayValue = computed(() => {
  if (Array.isArray(props.modelValue)) return props.modelValue.join(' ')
  return props.modelValue || ''
})

function open() {
  draftValue.value = props.field.multiple
    ? (Array.isArray(props.modelValue) ? [...props.modelValue] : normalizeMultiValue(props.modelValue))
    : (props.modelValue || '')
  visible.value = true
}

function clear() {
  draftValue.value = props.field.multiple ? [] : ''
}

function confirm() {
  emit('update:modelValue', props.field.multiple ? [...draftValue.value] : draftValue.value)
  visible.value = false
}

function normalizeMultiValue(value) {
  if (value === null || value === undefined || value === '') return []
  return String(value).split(/\s+/).filter(Boolean)
}
</script>
