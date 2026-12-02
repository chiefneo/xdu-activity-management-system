<template>
  <div class="mobile-page">
    <van-nav-bar title="活动宣传与报名" />

    <div v-if="loading" class="center-box">
      <van-loading size="28px" vertical>加载活动信息中...</van-loading>
    </div>

    <!-- 宣传页失效 / 撤销 / 过期 / 活动已删除 -->
    <div v-else-if="errorMsg" class="center-box">
      <van-empty image="error" :description="errorMsg" />
    </div>

    <!-- 报名成功脱敏回执 -->
    <div v-else-if="receipt" class="receipt-wrap">
      <div class="receipt-hero">
        <van-icon name="checked" size="56" color="#16a34a" />
        <h2>报名成功！</h2>
        <p>名额已锁定，现场请凭报名手机号扫码签到</p>
      </div>

      <van-cell-group inset>
        <van-cell title="活动名称" :value="receipt.activityName" />
        <van-cell title="报名编号" :value="String(receipt.registrationId)" />
        <van-cell title="参与人" :value="receipt.name" />
        <van-cell title="脱敏手机号" :value="receipt.maskedPhone" />
        <van-cell title="所属学院" :value="receipt.collegeName" />
        <van-cell title="报名时间" :value="fmt(receipt.registeredAt)" />
      </van-cell-group>

      <div class="privacy-tip">
        隐私保护：公开页面仅展示本次脱敏回执，不泄露其他报名人员信息。
      </div>

      <div class="action-pad">
        <van-button block plain type="primary" round @click="backToPoster">返回活动宣传页</van-button>
      </div>
    </div>

    <!-- 正常宣传海报详情 + 免注册报名表单 -->
    <div v-else-if="poster" class="poster-body">
      <div class="hero-card">
        <div class="hero-tags">
          <van-tag color="#bae6fd" text-color="#1b4965">{{ typeLabel(poster.type) }}</van-tag>
          <van-tag :type="poster.isFull ? 'warning' : 'success'">
            {{ poster.isFull ? '名额已满' : `剩余 ${poster.remainingSeats} 名额` }}
          </van-tag>
        </div>
        <h1>{{ poster.name }}</h1>
        <p class="hero-sub">西安电子科技大学学生活动 · 无需注册即可报名</p>
      </div>

      <van-cell-group inset class="card-gap">
        <van-cell title="活动时间" :label="`${fmt(poster.startTime)} ~ ${fmt(poster.endTime)}`" />
        <van-cell title="活动地点" :label="poster.location" />
        <van-cell title="报名时段" :label="`${fmt(poster.registrationStart)} ~ ${fmt(poster.registrationDeadline)}`" />
        <van-cell title="当前名额" :value="`已报 ${poster.enrolledCount} / 限 ${poster.capacity} 人`" />
      </van-cell-group>

      <van-cell-group inset title="活动简介" class="card-gap">
        <div class="intro-text">{{ poster.intro }}</div>
      </van-cell-group>

      <van-cell-group v-if="poster.liveUrl" inset title="线上直播" class="card-gap">
        <van-cell title="进入活动直播间" is-link :url="poster.liveUrl" />
      </van-cell-group>

      <van-cell-group v-if="poster.attachments?.length" inset title="活动附件下载" class="card-gap">
        <van-cell
          v-for="att in poster.attachments"
          :key="att.id"
          :title="att.originalName"
          :label="fmtSize(att.fileSize)"
          is-link
          :url="`/api/public/attachments/${att.id}?publicCode=${encodeURIComponent(poster.publicCode)}`"
        />
      </van-cell-group>

      <!-- 免注册报名表单 -->
      <div class="form-section">
        <div class="form-title">填写个人信息报名</div>
        <van-notice-bar
          v-if="!poster.registrationOpen"
          color="#b45309"
          background="#fef3c7"
          left-icon="info-o"
          :text="poster.isFull ? '当前活动名额已满，暂无法报名' : '当前不在报名开放时段内'"
          style="margin: 0 16px 12px; border-radius: 8px"
        />

        <van-form @submit="handleRegister">
          <van-cell-group inset>
            <van-field
              v-model="form.name"
              label="姓名"
              placeholder="请输入真实姓名（2~50字）"
              required
              :rules="[{ required: true, message: '请输入姓名' }]"
            />
            <van-field
              v-model="form.phone"
              label="手机号"
              type="tel"
              maxlength="11"
              placeholder="11位大陆手机号（用于现场签到）"
              required
              :rules="[
                { required: true, message: '请输入手机号' },
                { pattern: /^1[3-9]\d{9}$/, message: '请输入合法的11位大陆手机号' }
              ]"
            />
            <van-field
              v-model="selectedCollegeName"
              is-link
              readonly
              label="所属学院"
              placeholder="点击选择所属学院"
              required
              :rules="[{ required: true, message: '请选择所属学院' }]"
              @click="showCollegePicker = true"
            />
          </van-cell-group>

          <div class="action-pad">
            <van-button
              round
              block
              type="primary"
              color="#1b4965"
              native-type="submit"
              :loading="submitting"
              :disabled="!poster.registrationOpen"
            >
              {{ poster.isFull ? '名额已满' : '立即免注册报名' }}
            </van-button>
          </div>
        </van-form>
      </div>
    </div>

    <van-popup v-model:show="showCollegePicker" position="bottom" round>
      <van-picker
        :columns="collegeColumns"
        @confirm="onCollegeConfirm"
        @cancel="showCollegePicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { getPublicPoster, submitPublicRegistration } from '../../api/phase2'

const route = useRoute()
const loading = ref(true)
const errorMsg = ref('')
const poster = ref(null)
const receipt = ref(null)
const submitting = ref(false)
const showCollegePicker = ref(false)
const selectedCollegeName = ref('')

const form = reactive({
  name: '',
  phone: '',
  collegeId: null
})

const TYPE_MAP = { LECTURE: '讲座', RECRUIT: '宣讲会', CAREER: '就业指导', OTHER: '其他活动' }
const typeLabel = (t) => TYPE_MAP[t] || t
const fmt = (v) => (v ? String(v).replace('T', ' ').slice(0, 16) : '—')
const fmtSize = (b) => (b < 1024 * 1024 ? `${(b / 1024).toFixed(1)} KB` : `${(b / 1024 / 1024).toFixed(2)} MB`)

const collegeColumns = computed(() =>
  (poster.value?.colleges || []).map((c) => ({ text: c.name, value: c.id }))
)

async function loadPoster() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await getPublicPoster(route.params.publicCode)
    poster.value = res.data
  } catch (err) {
    errorMsg.value = err.message || '宣传页已失效或不存在'
  } finally {
    loading.value = false
  }
}

function onCollegeConfirm({ selectedOptions }) {
  const pick = selectedOptions?.[0]
  if (pick) {
    form.collegeId = pick.value
    selectedCollegeName.value = pick.text
  }
  showCollegePicker.value = false
}

async function handleRegister() {
  submitting.value = true
  try {
    const res = await submitPublicRegistration(route.params.publicCode, {
      name: form.name,
      phone: form.phone,
      collegeId: form.collegeId
    })
    receipt.value = res.data
    showSuccessToast('报名成功')
  } catch (err) {
    // 失败时保留用户已填写表单内容，方便核对修正
    showFailToast(err.message || '报名失败')
  } finally {
    submitting.value = false
  }
}

function backToPoster() {
  receipt.value = null
  loadPoster()
}

onMounted(loadPoster)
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
  padding: 20px 18px;
  border-radius: 14px;
  background: linear-gradient(135deg, #12344d 0%, #1b4965 65%, #2b6cb0 100%);
  color: #ffffff;
}
.hero-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}
.hero-card h1 {
  margin: 0 0 8px;
  font-size: 20px;
  line-height: 1.35;
}
.hero-sub {
  margin: 0;
  font-size: 12px;
  color: #cbd5e1;
}
.card-gap {
  margin-bottom: 12px;
}
.intro-text {
  padding: 14px 16px;
  font-size: 14px;
  line-height: 1.7;
  color: #334155;
  white-space: pre-wrap;
}
.form-section {
  margin-top: 16px;
}
.form-title {
  padding: 0 20px 10px;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
}
.action-pad {
  padding: 18px 16px 8px;
}
.receipt-wrap {
  padding-top: 20px;
}
.receipt-hero {
  text-align: center;
  padding: 12px 16px 20px;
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
.privacy-tip {
  margin: 14px 16px 0;
  padding: 10px 14px;
  border-radius: 10px;
  background: #ebf4ff;
  color: #1b4965;
  font-size: 12px;
  line-height: 1.5;
}
</style>