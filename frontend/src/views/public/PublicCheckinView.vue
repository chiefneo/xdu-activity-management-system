<template>
  <div class="mobile-page">
    <van-nav-bar title="现场扫码签到" />

    <div v-if="loading" class="center-box">
      <van-loading size="28px" vertical>加载签到策略中...</van-loading>
    </div>

    <div v-else-if="loadError" class="center-box">
      <van-empty image="error" :description="loadError" />
    </div>

    <!-- 签到成功凭证 -->
    <div v-else-if="receipt" class="receipt-wrap">
      <div class="receipt-hero">
        <van-icon name="checked" size="56" color="#16a34a" />
        <h2>现场签到已完成</h2>
        <p>已通过「{{ modeLabel(receipt.method) }}」防作弊校验</p>
      </div>

      <van-cell-group inset>
        <van-cell title="活动名称" :value="receipt.activityName" />
        <van-cell title="参与人" :value="`${receipt.name}（${receipt.maskedPhone}）`" />
        <van-cell title="签到时间" :value="fmt(receipt.checkedAt)" />
        <van-cell title="校验方式" :value="modeLabel(receipt.method)" />
        <van-cell v-if="receipt.distanceM !== null" title="距会场距离" :value="`${receipt.distanceM} 米`" />
        <van-cell v-if="receipt.accuracyM !== null" title="定位精度" :value="`${receipt.accuracyM} 米`" />
      </van-cell-group>

      <div class="ok-tip">重复签到已自动锁定拦截，无需再次提交。</div>
    </div>

    <!-- 签到主界面 -->
    <div v-else-if="info" class="checkin-body">
      <div class="hero-card">
        <h1>{{ info.activityName }}</h1>
        <p class="hero-loc">{{ info.location }}</p>
        <div class="hero-tags">
          <van-tag color="#38bdf8" text-color="#0f172a">{{ modeLabel(info.mode) }}</van-tag>
          <van-tag :type="info.checkinOpen ? 'success' : 'warning'">
            {{ info.checkinOpen ? '签到进行中' : '当前非签到时段' }}
          </van-tag>
        </div>
        <p class="hero-time">签到时段：{{ fmt(info.openTime) }} ~ {{ fmt(info.closeTime) }}</p>
      </div>

      <!-- 动态二维码状态提示 -->
      <div v-if="info.requiresDynamic" class="status-banner" :class="urlToken ? 'ok' : 'warn'">
        <div class="banner-title">
          {{ urlToken ? '动态二维码令牌已捕获（30 秒内有效）' : '未检测到现场动态令牌' }}
        </div>
        <div class="banner-desc">
          {{ urlToken ? '请尽快输入报名手机号提交，超 30 秒需重新扫描大屏最新二维码。' : '本活动启用了 30 秒动态码防作弊，请扫描会场大屏当前二维码进入。' }}
        </div>
      </div>

      <!-- 手机定位状态卡片 -->
      <div v-if="info.requiresGeo" class="geo-card">
        <div class="geo-top">
          <strong>手机定位校验（围栏 ≤ {{ info.radiusM }}m · 精度 ≤ {{ info.maxAccuracyM }}m）</strong>
          <van-button size="mini" type="primary" plain :loading="geoLoading" @click="requestLocation">
            刷新定位
          </van-button>
        </div>

        <div v-if="geoError" class="geo-err">
          {{ geoError }}
        </div>
        <div v-else-if="geoState.latitude !== null" class="geo-ok">
          <div>已获取定位：{{ geoState.latitude.toFixed(6) }}, {{ geoState.longitude.toFixed(6) }}</div>
          <div>当前上报精度：{{ geoState.accuracyM }} 米 · 采集时间：{{ geoState.displayTime }}</div>
        </div>
        <div v-else class="geo-wait">
          正在请求浏览器定位权限，请点击允许...
        </div>
      </div>

      <!-- 错误拦截反馈（保留已填手机号，严禁静默降级） -->
      <div v-if="submitError" class="reject-card">
        <div class="reject-title">签到未通过（未降级放行）</div>
        <div class="reject-desc">{{ submitError }}</div>
      </div>

      <van-form @submit="handleSubmit" style="margin-top: 12px">
        <van-cell-group inset>
          <van-field
            v-model="phone"
            label="报名手机号"
            type="tel"
            maxlength="11"
            placeholder="请输入报名时填写的11位手机号"
            required
            :rules="[
              { required: true, message: '请输入报名手机号' },
              { pattern: /^1[3-9]\d{9}$/, message: '请输入合法的11位大陆手机号' }
            ]"
          />
        </van-cell-group>

        <div class="action-pad">
          <van-button
            round
            block
            type="primary"
            color="#15803d"
            native-type="submit"
            :loading="submitting"
            :disabled="!info.checkinOpen"
          >
            {{ info.checkinOpen ? '确认现场签到' : '当前不在签到时段' }}
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showSuccessToast } from 'vant'
import { getPublicCheckinInfo, submitPublicCheckin } from '../../api/phase3'

const route = useRoute()
const loading = ref(true)
const loadError = ref('')
const info = ref(null)
const receipt = ref(null)

const phone = ref('')
const submitting = ref(false)
const submitError = ref('')

const geoLoading = ref(false)
const geoError = ref('')
const geoState = reactive({
  latitude: null,
  longitude: null,
  accuracyM: null,
  capturedAt: null,
  displayTime: ''
})

const urlToken = computed(() => (typeof route.query.t === 'string' ? route.query.t.trim() : ''))

const MODE_LABELS = {
  BASIC: '普通扫码签到',
  DYNAMIC: '30秒动态码',
  GEO: '手机定位围栏',
  BOTH: '30秒动态码 + 定位围栏'
}
const modeLabel = (m) => MODE_LABELS[m] || m
const fmt = (v) => (v ? String(v).replace('T', ' ').slice(0, 19) : '—')

async function loadInfo() {
  loading.value = true
  loadError.value = ''
  try {
    const res = await getPublicCheckinInfo(route.params.activityId)
    info.value = res.data
    if (info.value?.requiresGeo) {
      requestLocation()
    }
  } catch (err) {
    loadError.value = err.message || '无法加载签到信息'
  } finally {
    loading.value = false
  }
}

function requestLocation() {
  if (!navigator.geolocation) {
    geoError.value = '当前浏览器不支持定位接口，请使用主流手机浏览器并在 HTTPS 环境下访问。'
    return
  }
  geoLoading.value = true
  geoError.value = ''
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      const now = new Date()
      geoState.latitude = Number(pos.coords.latitude.toFixed(7))
      geoState.longitude = Number(pos.coords.longitude.toFixed(7))
      geoState.accuracyM = Number(pos.coords.accuracy.toFixed(2))
      geoState.capturedAt = now.toISOString()
      geoState.displayTime = now.toTimeString().slice(0, 8)
      geoLoading.value = false
    },
    (err) => {
      geoState.latitude = null
      geoState.longitude = null
      geoState.accuracyM = null
      geoState.capturedAt = null
      geoError.value = `定位获取失败（${err.message}）。请确认在 HTTPS 页面打开并允许位置授权，然后点击“刷新定位”重试。`
      geoLoading.value = false
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

async function handleSubmit() {
  submitError.value = ''
  if (info.value?.requiresDynamic && !urlToken.value) {
    submitError.value = '缺少动态签到令牌，请重新扫描会场大屏当前展示的动态二维码。'
    return
  }
  if (info.value?.requiresGeo && geoState.latitude === null) {
    submitError.value = '尚未获取到有效手机定位，请先允许定位授权并点击“刷新定位”。'
    return
  }

  submitting.value = true
  try {
    const payload = {
      phone: phone.value.trim(),
      token: info.value?.requiresDynamic ? urlToken.value : null,
      latitude: info.value?.requiresGeo ? geoState.latitude : null,
      longitude: info.value?.requiresGeo ? geoState.longitude : null,
      accuracyM: info.value?.requiresGeo ? geoState.accuracyM : null,
      capturedAt: info.value?.requiresGeo ? geoState.capturedAt : null
    }
    const res = await submitPublicCheckin(route.params.activityId, payload)
    receipt.value = res.data
    showSuccessToast('现场签到成功')
  } catch (err) {
    submitError.value = err.message || '签到失败，请核对后重试'
  } finally {
    submitting.value = false
  }
}

onMounted(loadInfo)
</script>

<style scoped>
.mobile-page {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background: #f1f5f9;
  padding-bottom: 32px;
}
.center-box {
  padding: 80px 20px;
  text-align: center;
}
.hero-card {
  margin: 14px 16px;
  padding: 18px;
  border-radius: 14px;
  background: linear-gradient(135deg, #0f2940 0%, #1b4965 70%, #2b6cb0 100%);
  color: #ffffff;
}
.hero-card h1 {
  margin: 0 0 6px;
  font-size: 19px;
}
.hero-loc {
  margin: 0 0 10px;
  font-size: 13px;
  color: #cbd5e1;
}
.hero-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}
.hero-time {
  margin: 0;
  font-size: 12px;
  color: #bae6fd;
}
.status-banner {
  margin: 0 16px 12px;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 13px;
}
.status-banner.ok {
  background: #dcfce7;
  border: 1px solid #86efac;
  color: #166534;
}
.status-banner.warn {
  background: #fee2e2;
  border: 1px solid #fca5a5;
  color: #991b1b;
}
.banner-title {
  font-weight: 700;
  margin-bottom: 4px;
}
.banner-desc {
  font-size: 12px;
  line-height: 1.5;
}
.geo-card {
  margin: 0 16px 12px;
  padding: 14px;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  font-size: 13px;
}
.geo-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  color: #0f172a;
}
.geo-ok {
  color: #15803d;
  line-height: 1.6;
  font-size: 12px;
}
.geo-err {
  color: #b45309;
  line-height: 1.5;
  font-size: 12px;
}
.geo-wait {
  color: #64748b;
  font-size: 12px;
}
.reject-card {
  margin: 0 16px 12px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #fef2f2;
  border: 1px solid #f87171;
  color: #991b1b;
}
.reject-title {
  font-weight: 700;
  font-size: 14px;
  margin-bottom: 4px;
}
.reject-desc {
  font-size: 13px;
  line-height: 1.5;
}
.action-pad {
  padding: 18px 16px 8px;
}
.receipt-wrap {
  padding-top: 24px;
}
.receipt-hero {
  text-align: center;
  padding: 10px 16px 20px;
}
.receipt-hero h2 {
  margin: 10px 0 6px;
  color: #15803d;
}
.receipt-hero p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
.ok-tip {
  margin: 14px 16px 0;
  padding: 10px 14px;
  border-radius: 10px;
  background: #dcfce7;
  color: #166534;
  font-size: 12px;
  text-align: center;
  font-weight: 600;
}
</style>
