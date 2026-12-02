<template>
  <el-drawer
    :model-value="visible"
    :title="activity ? `活动发布与管理 · ${activity.name}` : '活动发布与管理'"
    size="680px"
    @close="emit('update:visible', false)"
  >
    <el-tabs v-if="activity" v-model="activeTab">
      <!-- Tab 1: 宣传海报与二维码 -->
      <el-tab-pane label="宣传海报与二维码" name="poster">
        <div class="section-box">
          <div class="sub-title">设置宣传页有效期（留空默认取活动报名起止时间）</div>
          <div class="range-row">
            <el-date-picker
              v-model="validRange"
              type="datetimerange"
              range-separator="至"
              start-placeholder="有效开始时间"
              end-placeholder="有效截止时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="flex: 1"
            />
            <el-button type="primary" color="#1b4965" :loading="publishing" @click="handlePublish">
              {{ latestPoster ? '重新生成宣传页（保留报名）' : '首次发布宣传页' }}
            </el-button>
          </div>
        </div>

        <el-card v-if="latestPoster" shadow="never" class="poster-card">
          <div class="poster-flex">
            <div class="qr-box">
              <img :src="qrSrc" alt="报名二维码" class="qr-img" />
              <a :href="qrSrc" :download="`poster-v${latestPoster.versionNo}.png`" class="qr-link">
                下载二维码 PNG
              </a>
            </div>
            <div class="poster-meta">
              <div class="meta-line">
                <el-tag type="success" effect="dark">当前有效版本 v{{ latestPoster.versionNo }}</el-tag>
              </div>
              <div class="meta-line"><strong>公开标识：</strong>{{ latestPoster.publicCode }}</div>
              <div class="meta-line">
                <strong>有效时段：</strong>{{ fmt(latestPoster.validFrom) }} ~ {{ fmt(latestPoster.validUntil) }}
              </div>
              <div class="meta-line url-line">
                <strong>分享链接：</strong>
                <el-link type="primary" :href="localPreviewUrl" target="_blank">{{ latestPoster.shareUrl }}</el-link>
              </div>
              <div class="btn-row">
                <el-button size="small" type="primary" plain @click="copyShareUrl">复制分享链接</el-button>
                <el-button size="small" @click="openPublicPage">新窗口打开宣传页</el-button>
              </div>
            </div>
          </div>
        </el-card>
        <el-empty v-else description="尚未发布宣传页，点击上方按钮即可生成报名链接与二维码" />

        <div v-if="posterHistory.length > 0" style="margin-top: 16px">
          <div class="sub-title">历史宣传页版本记录</div>
          <el-table :data="posterHistory" size="small" border>
            <el-table-column prop="versionNo" label="版本" width="70" align="center">
              <template #default="{ row }">v{{ row.versionNo }}</template>
            </el-table-column>
            <el-table-column prop="publicCode" label="公开标识" min-width="160" />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.revoked ? 'info' : 'success'" size="small">
                  {{ row.revoked ? '已撤销' : '生效中' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="生成时间" width="155">
              <template #default="{ row }">{{ fmt(row.generatedAt) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <!-- Tab 2: 活动附件管理 -->
      <el-tab-pane label="活动附件管理" name="attachments">
        <div class="upload-bar">
          <el-upload
            :http-request="handleUpload"
            :show-file-list="false"
            accept=".pdf,.docx,.pptx,.png,.jpg,.jpeg"
          >
            <el-button type="primary" :loading="uploading">上传活动附件</el-button>
          </el-upload>
          <span class="upload-tip">仅支持 PDF / DOCX / PPTX / PNG / JPG，单文件 ≤ 10 MB</span>
        </div>

        <el-table :data="attachments" v-loading="loadingAtt" border empty-text="暂未上传附件">
          <el-table-column prop="originalName" label="文件名" min-width="220" />
          <el-table-column label="大小" width="100" align="center">
            <template #default="{ row }">{{ fmtSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column label="上传时间" width="155">
            <template #default="{ row }">{{ fmt(row.uploadedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center">
            <template #default="{ row }">
              <el-button link type="danger" @click="handleDeleteAtt(row)">移除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- Tab 3: 报名名单 -->
      <el-tab-pane label="报名名单" name="registrations">
        <div class="reg-toolbar">
          <span>当前已报名：<strong>{{ registrations.length }}</strong> / {{ activity.capacity }} 人</span>
          <div class="reg-actions">
            <el-switch
              v-model="revealFullPhone"
              active-text="显示完整手机号"
              inactive-text="脱敏展示"
              @change="loadRegistrations"
            />
            <el-button size="small" @click="loadRegistrations">刷新</el-button>
          </div>
        </div>

        <el-table :data="registrations" v-loading="loadingReg" border empty-text="暂无报名记录">
          <el-table-column prop="name" label="姓名" width="110" />
          <el-table-column prop="phoneDisplay" label="手机号" width="130" />
          <el-table-column prop="collegeName" label="所属学院" min-width="160" />
          <el-table-column label="报名时间" width="155">
            <template #default="{ row }">{{ fmt(row.registeredAt) }}</template>
          </el-table-column>
          <el-table-column label="签到" width="85" align="center">
            <template #default="{ row }">
              <el-tag :type="row.checkedIn ? 'success' : 'info'" size="small">
                {{ row.checkedIn ? '已签' : '未签' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteAttachment,
  getLatestPoster,
  listAttachments,
  listPosterHistory,
  listRegistrations,
  publishPoster,
  uploadAttachment
} from '../../api/phase2'

const props = defineProps({
  visible: { type: Boolean, default: false },
  activity: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'changed'])

const activeTab = ref('poster')
const validRange = ref(null)
const publishing = ref(false)
const latestPoster = ref(null)
const posterHistory = ref([])
const qrBust = ref(Date.now())

const attachments = ref([])
const loadingAtt = ref(false)
const uploading = ref(false)

const registrations = ref([])
const loadingReg = ref(false)
const revealFullPhone = ref(false)

const fmt = (v) => (v ? String(v).replace('T', ' ').slice(0, 16) : '—')
const fmtSize = (bytes) => {
  if (!bytes) return '0 B'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

const qrSrc = computed(() =>
  latestPoster.value ? `${latestPoster.value.qrImageUrl}?size=240&t=${qrBust.value}` : ''
)

const localPreviewUrl = computed(() =>
  latestPoster.value ? `${window.location.origin}/p/${latestPoster.value.publicCode}` : ''
)

watch(
  () => [props.visible, props.activity?.id],
  async ([vis, actId]) => {
    if (!vis || !actId) return
    activeTab.value = 'poster'
    validRange.value = null
    revealFullPhone.value = false
    await Promise.all([loadPosters(), loadAttachments(), loadRegistrations()])
  }
)

async function loadPosters() {
  if (!props.activity?.id) return
  try {
    const [latestRes, histRes] = await Promise.all([
      getLatestPoster(props.activity.id),
      listPosterHistory(props.activity.id)
    ])
    latestPoster.value = latestRes.data
    posterHistory.value = histRes.data || []
    qrBust.value = Date.now()
  } catch (err) {
    ElMessage.error(err.message)
  }
}

async function handlePublish() {
  if (!props.activity?.id) return
  publishing.value = true
  try {
    const payload = {}
    if (Array.isArray(validRange.value) && validRange.value.length === 2) {
      payload.validFrom = validRange.value[0]
      payload.validUntil = validRange.value[1]
    }
    const res = await publishPoster(props.activity.id, payload)
    ElMessage.success(res.message || '发布成功')
    await loadPosters()
    emit('changed')
  } catch (err) {
    ElMessage.error(err.message || '发布失败')
  } finally {
    publishing.value = false
  }
}

async function copyShareUrl() {
  if (!localPreviewUrl.value) return
  try {
    await navigator.clipboard.writeText(localPreviewUrl.value)
    ElMessage.success('已复制宣传页链接')
  } catch {
    ElMessage.info(localPreviewUrl.value)
  }
}

function openPublicPage() {
  if (localPreviewUrl.value) {
    window.open(localPreviewUrl.value, '_blank')
  }
}

async function loadAttachments() {
  if (!props.activity?.id) return
  loadingAtt.value = true
  try {
    const res = await listAttachments(props.activity.id)
    attachments.value = res.data || []
  } catch (err) {
    ElMessage.error(err.message)
  } finally {
    loadingAtt.value = false
  }
}

async function handleUpload(option) {
  if (!props.activity?.id) return
  uploading.value = true
  try {
    const res = await uploadAttachment(props.activity.id, option.file)
    ElMessage.success(res.message || '上传成功')
    await loadAttachments()
  } catch (err) {
    ElMessage.error(err.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

async function handleDeleteAtt(row) {
  try {
    await ElMessageBox.confirm(`确认移除附件「${row.originalName}」吗？`, '提示', { type: 'warning' })
    await deleteAttachment(props.activity.id, row.id)
    ElMessage.success('附件已移除')
    await loadAttachments()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(err.message)
  }
}

async function loadRegistrations() {
  if (!props.activity?.id) return
  loadingReg.value = true
  try {
    const res = await listRegistrations(props.activity.id, revealFullPhone.value)
    registrations.value = res.data || []
  } catch (err) {
    ElMessage.error(err.message)
  } finally {
    loadingReg.value = false
  }
}
</script>

<style scoped>
.section-box {
  margin-bottom: 16px;
}
.sub-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}
.range-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.poster-card {
  background: #f8fafc;
}
.poster-flex {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}
.qr-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}
.qr-img {
  width: 170px;
  height: 170px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  background: #ffffff;
}
.qr-link {
  font-size: 12px;
  color: #2b6cb0;
  text-decoration: none;
}
.poster-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
}
.url-line {
  word-break: break-all;
}
.btn-row {
  display: flex;
  gap: 8px;
  margin-top: 4px;
}
.upload-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}
.upload-tip {
  font-size: 12px;
  color: #64748b;
}
.reg-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 14px;
}
.reg-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>