<script setup lang="ts">
withDefaults(
  defineProps<{
    text: string
    tone?: 'success' | 'warning' | 'danger' | 'info' | 'neutral'
  }>(),
  { tone: 'neutral' },
)
</script>

<template>
  <span class="sr-tag" :class="tone">{{ text }}</span>
</template>
