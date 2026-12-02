<template>
  <div class="mobile-shell">
    <van-nav-bar title="活动宣传页" />
    <div class="mobile-body">
      <van-empty description="宣传海报与免注册报名页将于 Phase 2 接入">
        <p class="code-tip">公开访问标识：{{ route.params.publicCode }}</p>
      </van-empty>
    </div>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
const route = useRoute()
</script>

<style scoped>
.mobile-shell {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background: #ffffff;
}
.mobile-body {
  padding: 24px 16px;
}
.code-tip {
  color: #64748b;
  font-size: 13px;
}
</style>
