<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ROLE_LABEL } from '@/types/auth'

const auth = useAuthStore()
const router = useRouter()
const roleLabel = computed(() => ROLE_LABEL[auth.user?.role ?? 'MANAGER'])
</script>

<template>
  <div class="forbidden">
    <div class="box">
      <div class="code">403 · 无权限</div>
      <p>当前账号角色（{{ roleLabel }}）不能访问该页面。</p>
      <p class="s">功能权限见编码规范 §2.3；如需访问请使用有权限的账号登录，或联系管理员。</p>
      <button class="btn" type="button" @click="router.replace('/')">返回首页</button>
    </div>
  </div>
</template>

<style scoped>
.forbidden { display: flex; align-items: center; justify-content: center; height: 100%; }
.box {
  background: var(--c-surface, #fff);
  border: 1px solid var(--c-line);
  border-radius: var(--r-card);
  padding: 32px 36px;
  max-width: 460px;
}
.code { font-size: 18px; font-weight: 600; margin-bottom: 10px; color: var(--c-amber); }
p { font-size: 12.5px; color: var(--c-text-2); line-height: 1.8; }
.s { margin-top: 8px; color: var(--c-muted); font-size: 11.5px; }
.btn {
  margin-top: 16px;
  height: 30px;
  padding: 0 14px;
  border-radius: var(--r-ctl);
  border: 0;
  background: var(--c-pri);
  color: #fff;
  font: inherit;
  font-size: 12.5px;
  cursor: pointer;
}
</style>
