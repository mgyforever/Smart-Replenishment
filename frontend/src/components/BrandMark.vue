<script setup>
defineProps({
  size: { type: Number, default: 40 },
  inverse: { type: Boolean, default: false },
})
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 48 48"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    class="brand-mark"
    aria-hidden="true"
  >
    <rect width="48" height="48" rx="14" :fill="inverse ? '#F4EBDD' : '#173F35'" />
    <path
      d="M11.5 27.5C11.5 19.2 18 13 29 12.2C30 12.1 30.9 12.9 30.9 13.9C30.8 24.2 24.7 31.2 15.4 31.2C13.2 31.2 11.5 29.8 11.5 27.5Z"
      :fill="inverse ? '#173F35' : '#F4EBDD'"
    />
    <path
      d="M14 36C18.1 27.3 24 21.8 31.6 17.8"
      :stroke="inverse ? '#D66E48' : '#E08A62'"
      stroke-width="2.8"
      stroke-linecap="round"
    />
    <circle cx="38" cy="10" r="3" fill="#E6A777" />
  </svg>
</template>
