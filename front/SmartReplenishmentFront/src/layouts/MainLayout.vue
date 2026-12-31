<script setup lang="ts">
import AppSidebar from '@/components/AppSidebar.vue'
import AppTopbar from '@/components/AppTopbar.vue'
</script>

<template>
  <div class="layout">
    <AppSidebar />
    <div class="layout-main">
      <AppTopbar />
      <main class="layout-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  background: var(--c-bg);
}
.layout-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.layout-content {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 16px 24px 20px;
}
</style>
