<script setup lang="ts">
const links = [
  { to: '/master/stores', label: '门店' },
  { to: '/master/skus', label: 'SKU 与 BOM' },
  { to: '/master/suppliers', label: '供应商' },
  { to: '/master/calendar', label: '促销与团餐日历' },
  { to: '/master/import', label: 'POS 销售导入' },
]
</script>

<template>
  <nav class="master-nav" aria-label="F1 主数据导航">
    <router-link v-for="link in links" :key="link.to" :to="link.to">{{ link.label }}</router-link>
  </nav>
</template>
