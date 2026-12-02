<template>
  <div class="mobile-shell">
    <van-nav-bar title="现场扫码签到" />
    <div class="mobile-body">
      <van-empty description="现场扫码、30秒动态码与手机定位签到将于 Phase 3 接入">
        <p class="code-tip">活动编号：{{ route.params.activityId }}</p>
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
