<script setup lang="ts">
import { computed } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore, STORE_OPTIONS } from '@/stores/app'
import { ROLE_LABEL } from '@/types/auth'

const auth = useAuthStore()
const app = useAppStore()

const stores = computed(() => STORE_OPTIONS.filter((s) => !auth.user || auth.user.storeIds.includes(s.id)))
const today = new Date()
const dateText = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
const displayName = computed(() => auth.user?.displayName ?? '张伟')
const roleLabel = computed(() => ROLE_LABEL[auth.user?.role ?? 'MANAGER'])
const initial = computed(() => displayName.value.slice(0, 1))

function onStoreChange(e: Event) {
  const id = Number((e.target as HTMLSelectElement).value)
  const found = stores.value.find((s) => s.id === id)
  app.setStore(id, found?.name)
}
</script>

<template>
  <header class="topbar">
    <div class="tb">
      <span>门店</span>
      <select class="tb-select" :value="app.currentStoreId" @change="onStoreChange">
        <option v-for="s in stores" :key="s.id" :value="s.id">{{ s.name }}</option>
      </select>
    </div>
    <div class="divider"></div>
    <div class="tb"><span>业务日期</span><b>{{ dateText }}</b></div>
    <div class="sp"></div>
    <div class="icon-btn">
      <el-icon><Bell /></el-icon>
      <i class="dot"></i>
    </div>
    <div class="who"><span class="ava">{{ initial }}</span>{{ displayName }}　{{ roleLabel }}</div>
  </header>
</template>

<style scoped>
.topbar {
  height: var(--layout-top);
  flex: none;
  background: #fff;
  border-bottom: 1px solid var(--c-line);
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 0 24px;
}
.tb { display: flex; align-items: center; gap: 8px; }
.tb span { font-size: 11.5px; color: var(--c-muted); }
.tb b { font-weight: 600; font-size: 13px; }
.tb-select {
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
  border: 1px solid var(--c-line);
  border-radius: var(--r-ctl);
  background: #fff;
  padding: 4px 8px;
  outline: none;
}
.tb-select:focus { border-color: var(--c-pri); }
.divider { height: 20px; border-left: 1px solid var(--c-line); }
.sp { flex: 1; }
.icon-btn { position: relative; width: 28px; height: 28px; display: flex; align-items: center; justify-content: center; color: var(--c-muted); }
.icon-btn .el-icon { font-size: 17px; }
.icon-btn .dot { position: absolute; right: 5px; top: 5px; width: 6px; height: 6px; border-radius: 50%; background: var(--c-amber); border: 1.5px solid #fff; }
.who { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--c-text-2); }
.ava { width: 26px; height: 26px; border-radius: 50%; background: var(--c-pri); color: #fff; font-size: 12px; display: flex; align-items: center; justify-content: center; font-weight: 600; }
</style>
