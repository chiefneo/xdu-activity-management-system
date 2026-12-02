<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="sidebar-brand">
        <h2>XDU 活动管理</h2>
        <span>全流程管理平台 · Phase 0</span>
      </div>
      <nav class="sidebar-nav">
        <router-link to="/admin/activities" class="nav-item" active-class="active">活动列表管理</router-link>
        <router-link to="/admin/colleges" class="nav-item" active-class="active">学院字典维护</router-link>
      </nav>
      <div class="sidebar-footer">
        <div>架构：Vue 3 + Spring Boot 3</div>
        <div>数据库：MySQL 8.4 (InnoDB)</div>
      </div>
    </aside>

    <div class="main-wrap">
      <header class="topbar">
        <div class="page-title">{{ route.meta?.title || '管理控制台' }}</div>
        <div class="admin-actions">
          <el-tag type="info" effect="light">管理员：{{ adminName }}</el-tag>
          <el-button size="small" type="danger" plain @click="handleLogout">退出登录</el-button>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchAdminMe } from '../../api/auth'
import { clearAuthSession, getAdminProfile, setAuthSession, getToken } from '../../api/http'

const route = useRoute()
const router = useRouter()
const profile = ref(getAdminProfile())

const adminName = computed(() => profile.value?.displayName || profile.value?.username || '管理员')

onMounted(async () => {
  try {
    const res = await fetchAdminMe()
    profile.value = res.data
    setAuthSession(getToken(), res.data)
  } catch {
    // 401 handled by http interceptor
  }
})

function handleLogout() {
  clearAuthSession()
  ElMessage.success('已安全退出')
  router.replace('/admin/login')
}
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
}
.sidebar {
  width: 232px;
  background: #1b4965;
  color: #ffffff;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}
.sidebar-brand {
  padding: 24px 20px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.14);
}
.sidebar-brand h2 {
  margin: 0 0 4px;
  font-size: 20px;
}
.sidebar-brand span {
  font-size: 12px;
  color: #93c5fd;
}
.sidebar-nav {
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}
.nav-item {
  display: block;
  padding: 11px 16px;
  border-radius: 8px;
  color: #dbeafe;
  text-decoration: none;
  font-size: 14px;
  transition: background 0.15s;
}
.nav-item:hover {
  background: rgba(255, 255, 255, 0.12);
}
.nav-item.active {
  background: #2b6cb0;
  color: #ffffff;
  font-weight: 600;
}
.sidebar-footer {
  padding: 14px 18px;
  font-size: 12px;
  color: #93c5fd;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  line-height: 1.6;
}
.main-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.topbar {
  height: 60px;
  background: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.page-title {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}
.admin-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.content {
  padding: 24px;
  flex: 1;
}
</style>
