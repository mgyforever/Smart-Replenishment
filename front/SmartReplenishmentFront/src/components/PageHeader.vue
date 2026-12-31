<script setup lang="ts">
defineProps<{
  title: string
  subtitle?: string
}>()
</script>

<template>
  <div class="page-head">
    <div>
      <h1>{{ title }}</h1>
      <p v-if="subtitle" class="sub">{{ subtitle }}</p>
    </div>
    <div class="actions">
      <slot name="actions" />
    </div>
  </div>
</template>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  flex: none;
}
h1 {
  font-size: 21px;
  font-weight: 600;
  letter-spacing: 0.4px;
  line-height: 1.2;
  color: var(--c-text);
}
.sub {
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--c-muted);
}
.actions {
  margin-left: auto;
  display: flex;
  gap: 8px;
  padding-top: 1px;
}
</style>
