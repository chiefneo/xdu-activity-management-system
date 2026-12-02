<template>
  <el-drawer
    :model-value="visible"
    :title="activity ? `签到策略与现场投屏 · ${activity.name}` : '签到策略与现场投屏'"
    size="700px"
    @close="handleClose"
  >
    <el-tabs v-if="activity" v-model="activeTab">
      <!-- Tab 1: 签到策略配置 -->
      <el-tab-pane label="签到策略配置" name="policy">
        <el-form ref="formRef" :model="form" label-position="top">
          <el-form-item label="防作弊签到模式">
            <el-radio-group v-model="form.mode">
              <el-radio-button value="BASIC">普通扫码</el-radio-button>
              <el-radio-button value="DYNAMIC">30秒动态码</el-radio-button>
              <el-radio-button value="GEO">手机定位围栏</el-radio-button>
              <el-radio-button value="BOTH">动态码 + 定位</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-row :gutter="14">
            <el-col :span="12">
              <el-form-item label="签到开放时间">
                <el-date-picker
                  v-model="form.openTime"
                  type="datetime"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DDTHH:mm:ss"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="签到结束时间">
                <el-date-picker
                  v-model="form.closeTime"
                  type="datetime"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DDTHH:mm:ss"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <div v-if="requiresGeo" class="geo-panel">
            <div class="geo-header">
              <span>会场 WGS84 定位围栏参数</span>
              <el-button size="small" type="primary" plain :loading="locating" @click="fillCurrentLocation">
                获取当前浏览器坐标
              </el-button>
            </div>
            <el-row :gutter="14">
              <el-col :span="12">
                <el-form-item label="会场中心纬度（-90 ~ 90）">
                  <el-input v-model="form.centerLat" placeholder="例如 34.1235800" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="会场中心经度（-180 ~ 180）">
                  <el-input v-model="form.centerLng" placeholder="例如 108.8312400" clearable />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="14">
              <el-col :span="12">
                <el-form-item label="允许围栏半径（米）">
                  <el-input v-model="form.radiusM" placeholder="例如 150" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="最大允许定位精度误差（米）">
                  <el-input v-model="form.maxAccuracyM" placeholder="例如 200" clearable />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <el-alert
            v-if="savedPolicy"
            type="success"
            :closable="false"
            show-icon
            style="margin-bottom: 12px"
            :title="savedPolicySummary"
          />

          <el-alert
            type="info"
            :closable="false"
            show-icon
            style="margin-bottom: 14px"
            title="保存策略后会自动撤销尚未到期的旧动态令牌；校验不通过时绝不静默降级为普通签到。"
          />

          <el-button type="primary" color="#1b4965" :loading="saving" @click="handleSavePolicy">
            保存签到策略
          </el-button>
        </el-form>
      </el-tab-pane>

      <!-- Tab 2: 现场二维码与实时统计 -->
      <el-tab-pane label="现场二维码与大屏投屏" name="screen">
        <div v-if="!savedPolicy">
          <el-empty description="尚未配置签到策略，请先在左侧标签页保存策略" />
        </div>

        <div v-else class="screen-wrap">
          <el-alert
            type="success"
            :closable="false"
            show-icon
            style="margin-bottom: 12px"
            :title="savedPolicySummary"
          />
          <!-- 实时统计看板 -->
          <div class="stats-row">
            <div class="stat-card">
              <div class="stat-label">已报名人数</div>
              <div class="stat-val blue">{{ stats.enrolledCount }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-label">已签到人数</div>
              <div class="stat-val green">{{ stats.checkedInCount }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-label">实时签到率</div>
              <div class="stat-val amber">
                {{ stats.checkinRatePercent === null ? '无数据' : `${stats.checkinRatePercent}%` }}
              </div>
            </div>
          </div>

          <!-- 普通 / 纯定位模式：静态签到码 -->
          <div v-if="!policyRequiresDynamic" class="static-card">
            <img :src="staticQrSrc" alt="现场签到二维码" class="qr-box-img" />
            <div class="qr-meta">
              <el-tag type="primary">{{ modeLabel(savedPolicy.mode) }}</el-tag>
              <p class="link-text">签到入口：{{ localStaticUrl }}</p>
              <div class="btn-group">
                <el-button size="small" type="primary" @click="openUrl(localStaticUrl)">测试打开签到页</el-button>
                <el-button size="small" @click="loadStats">刷新统计</el-button>
              </div>
            </div>
          </div>

          <!-- 动态码 / 组合模式：30秒自动刷新投屏 -->
          <div v-else class="dynamic-stage">
            <div class="stage-top">
              <span class="stage-title">{{ activity.name }}</span>
              <el-tag effect="dark" type="success">{{ modeLabel(savedPolicy.mode) }}</el-tag>
            </div>

            <div class="stage-qr-card">
              <div v-if="tokenError" class="expired-mask">
                <p>动态二维码刷新失败，已隐藏过期码</p>
                <el-button type="primary" size="small" @click="refreshDynamicToken">立即重试刷新</el-button>
              </div>
              <template v-else-if="dynamicToken">
                <img :src="dynamicToken.qrImageBase64" alt="30秒动态签到二维码" class="stage-qr-img" />
                <div class="countdown-label">每 30 秒自动刷新 · 剩余 {{ countdown }} 秒</div>
                <el-progress
                  :percentage="Math.round((countdown / 30) * 100)"
                  :stroke-width="10"
                  :show-text="false"
                  :status="countdown <= 5 ? 'exception' : undefined"
                />
                <div class="stage-actions">
                  <el-button size="small" type="primary" plain @click="openUrl(localDynamicUrl)">
                    本机模拟扫码打开
                  </el-button>
                  <el-button size="small" @click="refreshDynamicToken">立即手动刷新</el-button>
                </div>
              </template>
              <div v-else class="expired-mask">正在签发动态令牌...</div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </el-drawer>
</template>

<script setup>
import { computed, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getCheckinPolicy,
  getCheckinStats,
  issueDynamicCheckinToken,
  saveCheckinPolicy
} from '../../api/phase3'
import { getToken } from '../../api/http'

const props = defineProps({
  visible: { type: Boolean, default: false },
  activity: { type: Object, default: null }
})

const emit = defineEmits(['update:visible'])

const activeTab = ref('policy')
const saving = ref(false)
const locating = ref(false)
const savedPolicy = ref(null)

const form = reactive({
  mode: 'BASIC',
  openTime: '',
  closeTime: '',
  centerLat: '34.1235800',
  centerLng: '108.8312400',
  radiusM: '150',
  maxAccuracyM: '150'
})

const stats = reactive({
  enrolledCount: 0,
  checkedInCount: 0,
  checkinRatePercent: null
})

const dynamicToken = ref(null)
const tokenError = ref(false)
const countdown = ref(30)
const staticQrSrc = ref('')

let tickTimer = null
let statsTimer = null

const requiresGeo = computed(() => form.mode === 'GEO' || form.mode === 'BOTH')
const policyRequiresDynamic = computed(
  () => savedPolicy.value?.mode === 'DYNAMIC' || savedPolicy.value?.mode === 'BOTH'
)

const localStaticUrl = computed(() =>
  props.activity ? `${window.location.origin}/checkin/${props.activity.id}` : ''
)

const localDynamicUrl = computed(() =>
  props.activity && dynamicToken.value
    ? `${window.location.origin}/checkin/${props.activity.id}?t=${encodeURIComponent(dynamicToken.value.token)}`
    : ''
)

const MODE_LABELS = {
  BASIC: '普通扫码签到',
  DYNAMIC: '30秒动态码签到',
  GEO: '手机定位围栏签到',
  BOTH: '30秒动态码 + 手机定位'
}
const modeLabel = (m) => MODE_LABELS[m] || m

const savedPolicySummary = computed(() => {
  const p = savedPolicy.value
  if (!p) return ''
  const base = `当前已生效策略：${modeLabel(p.mode)}`
  if (p.mode === 'GEO' || p.mode === 'BOTH') {
    return `${base} · 会场(${p.centerLat}, ${p.centerLng}) · 半径 ${p.radiusM}m · 精度 ≤ ${p.maxAccuracyM}m`
  }
  return base
})

function clearTimers() {
  if (tickTimer) {
    clearInterval(tickTimer)
    tickTimer = null
  }
  if (statsTimer) {
    clearInterval(statsTimer)
    statsTimer = null
  }
}

watch(
  () => [props.visible, props.activity?.id],
  async ([vis, actId]) => {
    clearTimers()
    dynamicToken.value = null
    tokenError.value = false
    if (!vis || !actId) return
    activeTab.value = 'policy'
    await loadPolicyAndStats()
  }
)

watch(activeTab, async (tab) => {
  clearTimers()
  if (!props.visible || !props.activity?.id) return
  if (tab === 'screen' && savedPolicy.value) {
    await loadStats()
    statsTimer = setInterval(loadStats, 5000)
    if (policyRequiresDynamic.value) {
      await startDynamicLoop()
    } else {
      await loadStaticQrBlob()
    }
  }
})

async function loadPolicyAndStats() {
  const act = props.activity
  if (!act?.id) return
  try {
    const [polRes, statRes] = await Promise.all([
      getCheckinPolicy(act.id),
      getCheckinStats(act.id)
    ])
    savedPolicy.value = polRes.data
    if (polRes.data) {
      form.mode = polRes.data.mode
      form.openTime = polRes.data.openTime
      form.closeTime = polRes.data.closeTime
      form.centerLat = polRes.data.centerLat != null ? String(polRes.data.centerLat) : '34.1235800'
      form.centerLng = polRes.data.centerLng != null ? String(polRes.data.centerLng) : '108.8312400'
      form.radiusM = polRes.data.radiusM != null ? String(polRes.data.radiusM) : '150'
      form.maxAccuracyM = polRes.data.maxAccuracyM != null ? String(polRes.data.maxAccuracyM) : '150'
    } else {
      form.mode = 'BASIC'
      form.openTime = act.startTime || ''
      form.closeTime = act.endTime || ''
    }
    Object.assign(stats, statRes.data)
  } catch (err) {
    ElMessage.error(err.message)
  }
}

async function loadStats() {
  if (!props.activity?.id) return
  try {
    const res = await getCheckinStats(props.activity.id)
    Object.assign(stats, res.data)
  } catch {
    // keep previous stats on transient error
  }
}

async function loadStaticQrBlob() {
  if (!props.activity?.id) return
  try {
    const resp = await fetch(`/api/admin/activities/${props.activity.id}/checkin-qrcode?size=260`, {
      headers: { Authorization: `Bearer ${getToken()}` }
    })
    if (!resp.ok) return
    const blob = await resp.blob()
    if (staticQrSrc.value) URL.revokeObjectURL(staticQrSrc.value)
    staticQrSrc.value = URL.createObjectURL(blob)
  } catch {
    // ignore
  }
}

function fillCurrentLocation() {
  if (!navigator.geolocation) {
    ElMessage.warning('当前浏览器不支持定位接口')
    return
  }
  locating.value = true
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      form.centerLat = pos.coords.latitude.toFixed(7)
      form.centerLng = pos.coords.longitude.toFixed(7)
      ElMessage.success(`已填入当前位置（精度约 ${Math.round(pos.coords.accuracy)} 米）`)
      locating.value = false
    },
    (err) => {
      ElMessage.error(`获取定位失败（${err.message}），请确认使用 HTTPS/localhost 并允许位置权限`)
      locating.value = false
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

async function handleSavePolicy() {
  if (!form.openTime || !form.closeTime) {
    ElMessage.warning('请完整设置签到开放与结束时间')
    return
  }
  saving.value = true
  try {
    const latNum = requiresGeo.value ? Number(String(form.centerLat).trim()) : null
    const lngNum = requiresGeo.value ? Number(String(form.centerLng).trim()) : null
    const radiusNum = requiresGeo.value ? parseInt(String(form.radiusM).trim(), 10) : null
    const maxAccNum = requiresGeo.value ? parseInt(String(form.maxAccuracyM).trim(), 10) : null
    if (requiresGeo.value && (Number.isNaN(latNum) || Number.isNaN(lngNum) || Number.isNaN(radiusNum) || Number.isNaN(maxAccNum))) {
      ElMessage.warning('请输入合法的经纬度、围栏半径和精度阈值数字')
      saving.value = false
      return
    }
    const payload = {
      mode: form.mode,
      openTime: form.openTime,
      closeTime: form.closeTime,
      centerLat: latNum,
      centerLng: lngNum,
      radiusM: radiusNum,
      maxAccuracyM: maxAccNum
    }
    const res = await saveCheckinPolicy(props.activity.id, payload)
    savedPolicy.value = res.data
    if (res.data?.centerLat != null) form.centerLat = String(res.data.centerLat)
    if (res.data?.centerLng != null) form.centerLng = String(res.data.centerLng)
    if (res.data?.radiusM != null) form.radiusM = String(res.data.radiusM)
    if (res.data?.maxAccuracyM != null) form.maxAccuracyM = String(res.data.maxAccuracyM)
    ElMessage.success(res.message || '策略已保存')
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function refreshDynamicToken() {
  if (!props.activity?.id) return
  try {
    const res = await issueDynamicCheckinToken(props.activity.id)
    dynamicToken.value = res.data
    tokenError.value = false
    countdown.value = res.data.refreshSeconds || 30
  } catch (err) {
    // 刷新失败立即遮罩，禁止展示过期二维码
    tokenError.value = true
    dynamicToken.value = null
    ElMessage.error(err.message || '动态码刷新失败')
  }
}

async function startDynamicLoop() {
  await refreshDynamicToken()
  tickTimer = setInterval(async () => {
    if (tokenError.value) return
    countdown.value -= 1
    if (countdown.value <= 0) {
      await refreshDynamicToken()
    }
  }, 1000)
}

function openUrl(url) {
  if (url) window.open(url, '_blank')
}

function handleClose() {
  clearTimers()
  emit('update:visible', false)
}

onUnmounted(() => {
  clearTimers()
  if (staticQrSrc.value) URL.revokeObjectURL(staticQrSrc.value)
})
</script>

<style scoped>
.geo-panel {
  padding: 14px 16px 4px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  margin-bottom: 16px;
}
.geo-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  color: #1b4965;
  margin-bottom: 12px;
}
.stats-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}
.stat-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 14px;
  text-align: center;
}
.stat-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}
.stat-val {
  font-size: 26px;
  font-weight: 700;
}
.stat-val.blue { color: #2b6cb0; }
.stat-val.green { color: #16a34a; }
.stat-val.amber { color: #d97706; }

.static-card {
  display: flex;
  gap: 20px;
  align-items: center;
  padding: 20px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}
.qr-box-img {
  width: 190px;
  height: 190px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #cbd5e1;
}
.link-text {
  font-size: 13px;
  color: #475569;
  word-break: break-all;
}
.btn-group {
  display: flex;
  gap: 8px;
}

.dynamic-stage {
  background: #0f172a;
  color: #ffffff;
  border-radius: 16px;
  padding: 20px 24px 26px;
}
.stage-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}
.stage-title {
  font-size: 16px;
  font-weight: 700;
}
.stage-qr-card {
  background: #ffffff;
  color: #0f172a;
  border-radius: 14px;
  padding: 20px;
  max-width: 380px;
  margin: 0 auto;
  text-align: center;
}
.stage-qr-img {
  width: 260px;
  height: 260px;
}
.countdown-label {
  font-size: 14px;
  font-weight: 600;
  color: #1b4965;
  margin: 8px 0;
}
.stage-actions {
  margin-top: 14px;
  display: flex;
  justify-content: center;
  gap: 10px;
}
.expired-mask {
  padding: 50px 16px;
  color: #dc2626;
  font-weight: 600;
}
</style>
