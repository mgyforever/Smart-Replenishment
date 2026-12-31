<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string
    value: string | number
    unit?: string
    note?: string
    tone?: 'default' | 'warn'
  }>(),
  { tone: 'default' },
)
</script>

<template>
  <div class="stat-card" :class="tone">
    <div class="txt">
      <div class="lb">{{ label }}</div>
      <div class="vl num">{{ value }}<u v-if="unit">{{ unit }}</u></div>
      <div v-if="note" class="note">{{ note }}</div>
    </div>
    <div v-if="$slots.default" class="viz"><slot /></div>
  </div>
</template>

<style scoped>
.stat-card {
  background: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: var(--r-card);
  height: 74px;
  padding: 9px 14px;
  display: flex;
  align-items: center;
  gap: 10px;
}
.lb {
  font-size: 11.5px;
  color: var(--c-muted);
  white-space: nowrap;
}
.vl {
  font-size: 25px;
  font-weight: 600;
  line-height: 1.25;
  margin-top: 1px;
  white-space: nowrap;
}
.vl u {
  text-decoration: none;
  font-family: var(--font-sans);
  font-size: 11.5px;
  font-weight: 400;
  color: var(--c-muted);
  margin-left: 3px;
}
.note {
  font-size: 11px;
  color: var(--c-muted);
  white-space: nowrap;
}
.stat-card.warn .vl { color: var(--c-amber); }
.viz {
  flex: 1;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  min-width: 0;
}
</style>
