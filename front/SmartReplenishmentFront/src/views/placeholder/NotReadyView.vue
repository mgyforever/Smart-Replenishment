<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div class="not-ready">
    <div class="box">
      <div class="code">页面建设中</div>
      <p>「{{ route.path }}」所属模块的路由还没登记。</p>
      <p class="s">各模块负责人在 <code>src/router/modules/&lt;模块&gt;.ts</code> 里登记页面路由后，这里就会显示真实页面（见 docs/CODING_GUIDE.md §11.3）。</p>
    </div>
  </div>
</template>

<style scoped>
.not-ready { display: flex; align-items: center; justify-content: center; height: 100%; }
.box {
  background: #fff;
  border: 1px solid var(--c-line);
  border-radius: var(--r-card);
  padding: 32px 36px;
  max-width: 480px;
}
.code { font-size: 18px; font-weight: 600; margin-bottom: 10px; }
p { font-size: 12.5px; color: var(--c-text-2); line-height: 1.8; }
.s { margin-top: 8px; color: var(--c-muted); font-size: 11.5px; }
code { background: var(--c-bg); padding: 1px 4px; border-radius: 3px; }
</style>
