<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  prefix: { type: String, default: '' },
  suffix: { type: String, default: '' },
  hint: { type: String, default: '' },
  icon: { type: [Object, Function], required: true },
  tone: { type: String, default: 'green' },
})
</script>

<template>
  <article class="metric-card" :class="`metric-card--${tone}`">
    <div class="metric-card__top">
      <span class="metric-card__label">{{ label }}</span>
      <span class="metric-card__icon"><component :is="icon" /></span>
    </div>
    <div class="metric-card__value">
      <span v-if="prefix" class="metric-card__affix">{{ prefix }}</span>
      <span>{{ value }}</span>
      <span v-if="suffix" class="metric-card__affix metric-card__affix--suffix">{{ suffix }}</span>
    </div>
    <p class="metric-card__hint">
      <slot name="hint">{{ hint }}</slot>
    </p>
  </article>
</template>

<style scoped>
.metric-card {
  position: relative;
  min-width: 0;
  padding: 18px 19px 16px;
  border-radius: 18px;
  background: #fff;
  border: 1px solid rgba(28, 62, 49, 0.055);
  box-shadow: var(--cf-shadow-card);
  transition: transform var(--cf-transition), box-shadow var(--cf-transition);
}

.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--cf-shadow-hover);
}

.metric-card__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.metric-card__label {
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.02em;
  color: #7d8a83;
}

.metric-card__icon {
  flex: none;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  font-size: 17px;
}

.metric-card__value {
  display: flex;
  align-items: baseline;
  min-width: 0;
  margin: 11px 0 9px;
  font-family: var(--cf-font-numeric);
  font-size: clamp(23px, 2.1vw, 31px);
  font-weight: 600;
  letter-spacing: 0.005em;
  line-height: 1.1;
  color: #1f3c30;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.metric-card__affix {
  margin-right: 2px;
  font-family: var(--cf-font-numeric);
  font-size: 15px;
  font-weight: 500;
  color: #4f6a5d;
}

.metric-card__affix--suffix {
  margin-right: 0;
  margin-left: 4px;
  font-family: var(--cf-font-body);
  font-size: 11px;
  font-weight: 500;
  color: #7c8d84;
}

.metric-card__hint {
  margin: 0;
  font-size: 11px;
  line-height: 1.6;
  color: #8f9b95;
}

.metric-card--green .metric-card__icon {
  color: #2f6e58;
  background: #e8f2ec;
}

.metric-card--blue .metric-card__icon {
  color: #537c91;
  background: #e8f0f4;
}

.metric-card--amber .metric-card__icon {
  color: #aa7835;
  background: #f7edda;
}

.metric-card--terracotta .metric-card__icon {
  color: #b86343;
  background: #f8e8de;
}
</style>
