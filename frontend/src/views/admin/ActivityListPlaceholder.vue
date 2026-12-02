<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>Phase 0 基线就绪 · 活动生命周期模块（Phase 1 接入）</span>
        <el-tag type="success">JWT 鉴权已打通</el-tag>
      </div>
    </template>
    <p class="desc">
      当前已完成 Phase 0 脚手架：MySQL 8.4 九张表建库脚本、统一 Result 响应与 17 项错误码、无状态 JWT 登录鉴权、公开限流拦截器及学院字典管理模块。
    </p>
    <el-steps :active="1" finish-status="success" align-center style="margin-top: 24px">
      <el-step title="Phase 0" description="建库脚本 + JWT 脚手架" />
      <el-step title="Phase 1" description="活动 CRUD 与多条件筛选" />
      <el-step title="Phase 2" description="宣传页、附件与并发报名" />
      <el-step title="Phase 3" description="30秒动态码与定位签到" />
      <el-step title="Phase 4" description="压测与 HTTPS 手机演示" />
    </el-steps>
  </el-card>
</template>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}
.desc {
  color: #475569;
  line-height: 1.7;
  margin: 0;
}
</style>
