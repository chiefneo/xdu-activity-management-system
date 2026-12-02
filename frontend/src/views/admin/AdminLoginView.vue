<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand-header">
        <div class="brand-tag">XDU 2026</div>
        <h1>高校学生活动全流程管理系统</h1>
        <p>活动管理员后台 · 无状态 JWT 安全认证</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleSubmit">
        <el-form-item label="管理员账号" prop="username">
          <el-input v-model="form.username" placeholder="请输入管理员账号（默认 admin）" size="large" clearable />
        </el-form-item>
        <el-form-item label="登录密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="请输入密码"
            size="large"
            @keyup.enter="handleSubmit"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="handleSubmit">
          安全登录
        </el-button>
      </el-form>

      <div class="health-bar">
        <span class="dot" :class="backendOnline ? 'up' : 'down'"></span>
        <span>{{ backendStatusText }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminLogin, checkHealth } from '../../api/auth'
import { setAuthSession } from '../../api/http'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const submitting = ref(false)
const backendOnline = ref(false)
const backendStatusText = ref('正在检查后端服务状态...')

const form = reactive({
  username: 'admin',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

onMounted(async () => {
  try {
    const res = await checkHealth()
    backendOnline.value = true
    backendStatusText.value = `后端在线 · 服务器时间 ${res.data?.serverTime?.slice(0, 19).replace('T', ' ')}`
  } catch {
    backendOnline.value = false
    backendStatusText.value = '后端未连接（请先启动 backend Spring Boot 服务）'
  }
})

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const res = await adminLogin({ username: form.username.trim(), password: form.password })
    setAuthSession(res.data.token, res.data.admin)
    ElMessage.success(`欢迎回来，${res.data.admin?.displayName || form.username}`)
    const target = typeof route.query.redirect === 'string' ? route.query.redirect : '/admin/activities'
    router.replace(target)
  } catch (err) {
    ElMessage.error(err.message || '登录失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f2940 0%, #1b4965 55%, #2b6cb0 100%);
  padding: 24px;
}
.login-card {
  width: 100%;
  max-width: 430px;
  background: #ffffff;
  border-radius: 16px;
  padding: 36px 32px 28px;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.28);
}
.brand-header {
  text-align: center;
  margin-bottom: 28px;
}
.brand-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: #ebf4ff;
  color: #1b4965;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 10px;
}
.brand-header h1 {
  margin: 0 0 6px;
  font-size: 22px;
  color: #0f172a;
}
.brand-header p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
.submit-btn {
  width: 100%;
  margin-top: 8px;
  background: #1b4965;
  border-color: #1b4965;
}
.submit-btn:hover {
  background: #2b6cb0;
  border-color: #2b6cb0;
}
.health-bar {
  margin-top: 22px;
  padding-top: 14px;
  border-top: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #64748b;
}
.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.dot.up {
  background: #16a34a;
}
.dot.down {
  background: #dc2626;
}
</style>
