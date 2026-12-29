<script setup>
import { computed } from 'vue'

import { ADJUSTMENT_STATUS, CONFIDENCE, SUGGESTION_STATUS } from '@/utils/constants'

const props = defineProps({
  value: { type: String, default: '' },
  kind: { type: String, default: 'suggestion' },
  label: { type: String, default: '' },
  tone: { type: String, default: '' },
  dot: { type: Boolean, default: true },
})

const dictionaries = {
  suggestion: SUGGESTION_STATUS,
  adjustment: ADJUSTMENT_STATUS,
  confidence: CONFIDENCE,
}

const meta = computed(() => dictionaries[props.kind]?.[props.value] || { label: props.label || props.value || '—', tone: 'neutral' })
const resolvedTone = computed(() => props.tone || meta.value.tone)
</script>

<template>
  <span class="cf-badge" :class="`cf-badge--${resolvedTone}`">
    <i v-if="dot" class="cf-badge__dot" aria-hidden="true"></i>
    {{ label || meta.label }}
  </span>
</template>
