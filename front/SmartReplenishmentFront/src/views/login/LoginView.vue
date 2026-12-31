<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

const auth = useAuthStore()
const app = useAppStore()
const router = useRouter()
const route = useRoute()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

async function submit() {
  if (!form.username.trim() || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const res = await auth.login({ username: form.username.trim(), password: form.password })
    const firstStoreId = res.storeIds[0]
    if (firstStoreId !== undefined && !res.storeIds.includes(app.currentStoreId)) {
      app.setStore(firstStoreId)
    }
    const redirect = (route.query.redirect as string | undefined) || '/'
    await router.replace(redirect)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="brand-side">
      <div class="brand-top">
        <img class="mark" src="@/assets/logo.svg" alt="青禾" />
        <div class="bt">
          <b>青禾餐饮</b>
          <span>智能补货</span>
        </div>
      </div>
      <div class="pitch">
        <h2>让每一家门店的补货，<br />有数可依。</h2>
        <p>从 POS 销量到批次效期，把建议、订货、审批、收货与预警放在同一张单上。</p>
      </div>
      <div class="brand-foot">连锁餐饮门店订货与库存智能补货系统　v1.0</div>
    </section>

    <section class="form-side">
      <form class="card" @submit.prevent="submit">
        <h1>登录</h1>
        <p class="tip">使用门店账号登录（演示账号见 README）</p>

        <label class="field">
          <span>用户名</span>
          <input v-model="form.username" name="username" autocomplete="username" placeholder="例如 manager" />
        </label>
        <label class="field">
          <span>密码</span>
          <input v-model="form.password" name="password" type="password" autocomplete="current-password" placeholder="请输入密码" />
        </label>

        <p v-if="error" class="err">{{ error }}</p>

        <button class="submit" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
        <p class="hint">演示账号见根目录 README（例：manager / 123456）；登录后可访问的页面按角色权限控制。</p>
      </form>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  background: var(--c-bg);
}
.brand-side {
  width: 44%;
  background: var(--c-side);
  color: #dbe7e0;
  padding: 44px 48px;
  display: flex;
  flex-direction: column;
}
.brand-top { display: flex; align-items: center; gap: 12px; }
.mark { width: 40px; height: 40px; border-radius: 9px; }
.bt b { display: block; font-size: 18px; letter-spacing: 2px; color: #fff; }
.bt span { display: block; font-size: 11px; letter-spacing: 2px; color: var(--c-side-dim); }
.pitch { margin-top: auto; margin-bottom: 64px; }
.pitch h2 { font-size: 30px; line-height: 1.4; font-weight: 600; color: #fff; letter-spacing: 1px; }
.pitch p { margin-top: 16px; font-size: 13px; line-height: 1.9; color: var(--c-side-text); max-width: 330px; }
.brand-foot { font-size: 11px; color: var(--c-side-dim); letter-spacing: 0.5px; }
.form-side { flex: 1; display: flex; align-items: center; justify-content: center; }
.card {
  width: 340px;
  background: #fff;
  border: 1px solid var(--c-line);
  border-radius: 8px;
  padding: 28px 28px 22px;
}
.card h1 { font-size: 22px; font-weight: 600; }
.tip { margin-top: 6px; font-size: 12px; color: var(--c-muted); margin-bottom: 18px; }
.field { display: block; margin-bottom: 14px; }
.field span { display: block; font-size: 11.5px; color: var(--c-muted); margin-bottom: 5px; }
.field input {
  width: 100%;
  height: 36px;
  border: 1px solid var(--c-line);
  border-radius: var(--r-ctl);
  padding: 0 10px;
  font: inherit;
  font-size: 13px;
  color: var(--c-text);
  outline: none;
}
.field input:focus { border-color: var(--c-pri); box-shadow: 0 0 0 2px rgba(30, 122, 89, 0.12); }
.err { color: var(--c-red); font-size: 12px; margin-bottom: 10px; }
.submit {
  width: 100%;
  height: 38px;
  border: 0;
  border-radius: var(--r-ctl);
  background: var(--c-pri);
  color: #fff;
  font: inherit;
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: 2px;
  cursor: pointer;
}
.submit:hover { background: var(--c-pri-d); }
.submit:disabled { opacity: 0.7; cursor: default; }
.hint { margin-top: 14px; font-size: 11px; color: var(--c-muted); line-height: 1.6; }
</style>
