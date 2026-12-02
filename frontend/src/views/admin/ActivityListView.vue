<template>
  <div class="activity-page">
    <!-- 多条件组合筛选栏 -->
    <el-card shadow="never" class="filter-card">
      <div class="filter-bar">
        <el-select v-model="filters.type" placeholder="活动类型：全部" clearable style="width: 155px">
          <el-option label="讲座" value="LECTURE" />
          <el-option label="宣讲会" value="RECRUIT" />
          <el-option label="就业指导" value="CAREER" />
          <el-option label="其他" value="OTHER" />
        </el-select>

        <el-select v-model="filters.status" placeholder="活动状态：全部" clearable style="width: 155px">
          <el-option label="未发布" value="UNPUBLISHED" />
          <el-option label="报名中" value="REGISTERING" />
          <el-option label="已截止" value="CLOSED" />
          <el-option label="已结束" value="ENDED" />
        </el-select>

        <el-date-picker
          v-model="filters.dateRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="活动开始起"
          end-placeholder="活动开始止"
          format="YYYY-MM-DD HH:mm"
          value-format="YYYY-MM-DDTHH:mm:ss"
          style="width: 340px"
        />

        <el-input
          v-model="filters.keyword"
          placeholder="按活动名称关键词搜索"
          clearable
          style="width: 210px"
          @keyup.enter="handleSearch"
        />

        <el-button type="primary" @click="handleSearch">筛 选</el-button>
        <el-button @click="handleReset">重 置</el-button>

        <div class="spacer"></div>
        <el-button type="primary" color="#1b4965" @click="openCreate">+ 创建活动</el-button>
      </div>
    </el-card>

    <!-- 活动列表主表 -->
    <el-card shadow="never">
      <template #header>
        <div class="table-header">
          <span>活动列表（共 {{ total }} 场，按开始时间与活动编号稳定分页）</span>
          <el-button size="small" @click="loadData">刷新数据</el-button>
        </div>
      </template>

      <el-table :data="records" v-loading="loading" stripe border empty-text="暂无符合条件的活动">
        <el-table-column label="活动名称与地点" min-width="260">
          <template #default="{ row }">
            <div class="act-name">
              <span>{{ row.name }}</span>
              <el-tag v-if="row.liveUrl" size="small" type="primary" effect="plain" style="margin-left: 6px">
                含直播
              </el-tag>
            </div>
            <div class="act-loc">{{ row.location }}</div>
          </template>
        </el-table-column>

        <el-table-column label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag effect="light">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="实时状态" width="145" align="center">
          <template #default="{ row }">
            <div class="status-group">
              <el-tag :type="statusTagType(row.status)" effect="light">
                {{ statusLabel(row.status) }}
              </el-tag>
              <el-tag v-if="row.notOpenYet" size="small" type="warning" effect="plain">未开放</el-tag>
              <el-tag v-if="row.isFull" size="small" type="danger" effect="plain">满额</el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="活动时间" width="175">
          <template #default="{ row }">
            <div class="time-cell">{{ fmtTime(row.startTime) }}</div>
            <div class="time-sub">至 {{ fmtTime(row.endTime) }}</div>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="155" align="center">
          <template #default="{ row }">
            <span>{{ row.publishedAt ? fmtTime(row.publishedAt) : '—' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="已报名 / 上限" width="165">
          <template #default="{ row }">
            <div class="cap-text">{{ row.enrolledCount }} / {{ row.capacity }} 人</div>
            <el-progress
              :percentage="calcPercent(row.enrolledCount, row.capacity)"
              :status="row.isFull ? 'warning' : undefined"
              :stroke-width="7"
              :show-text="false"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="305" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="success" @click="openPublish(row)">宣传/名单</el-button>
            <el-button link type="warning" @click="openCheckin(row)">签到</el-button>
            <el-button link type="info" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[5, 10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <!-- 创建 / 编辑活动弹窗 -->
    <ActivityFormDialog
      v-model:visible="formVisible"
      :activity="editingActivity"
      @saved="loadData"
    />

    <!-- 宣传页 / 附件 / 报名名单抽屉 -->
    <ActivityPublishDrawer
      v-model:visible="publishVisible"
      :activity="publishActivity"
      @changed="loadData"
    />

    <!-- 签到策略与现场大屏投屏抽屉 -->
    <ActivityCheckinDrawer
      v-model:visible="checkinVisible"
      :activity="checkinActivity"
    />

    <!-- 活动详情抽屉 -->
    <el-drawer v-model="detailVisible" title="活动详情" size="460px">
      <template v-if="detailActivity">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="活动编号">{{ detailActivity.id }}</el-descriptions-item>
          <el-descriptions-item label="活动名称">{{ detailActivity.name }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ typeLabel(detailActivity.type) }}</el-descriptions-item>
          <el-descriptions-item label="实时状态">
            {{ statusLabel(detailActivity.status) }}
            <span v-if="detailActivity.notOpenYet">（未开放）</span>
            <span v-if="detailActivity.isFull">（满额）</span>
          </el-descriptions-item>
          <el-descriptions-item label="活动时间">
            {{ fmtTime(detailActivity.startTime) }} ~ {{ fmtTime(detailActivity.endTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="报名时段">
            {{ fmtTime(detailActivity.registrationStart) }} ~ {{ fmtTime(detailActivity.registrationDeadline) }}
          </el-descriptions-item>
          <el-descriptions-item label="活动地点">{{ detailActivity.location }}</el-descriptions-item>
          <el-descriptions-item label="名额统计">
            已报名 {{ detailActivity.enrolledCount }} / 上限 {{ detailActivity.capacity }}（剩余 {{ detailActivity.remainingSeats }}）
          </el-descriptions-item>
          <el-descriptions-item label="宣传页版本">
            v{{ detailActivity.posterVersion }} · 并发版本 version={{ detailActivity.version }}
          </el-descriptions-item>
          <el-descriptions-item label="直播链接">
            <a v-if="detailActivity.liveUrl" :href="detailActivity.liveUrl" target="_blank" rel="noopener">
              {{ detailActivity.liveUrl }}
            </a>
            <span v-else>未配置</span>
          </el-descriptions-item>
          <el-descriptions-item label="活动简介">
            <div class="intro-box">{{ detailActivity.intro }}</div>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteActivity, getActivityDetail, queryActivities } from '../../api/activity'
import ActivityFormDialog from './ActivityFormDialog.vue'
import ActivityPublishDrawer from './ActivityPublishDrawer.vue'
import ActivityCheckinDrawer from './ActivityCheckinDrawer.vue'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const filters = reactive({
  type: '',
  status: '',
  dateRange: null,
  keyword: ''
})

const formVisible = ref(false)
const editingActivity = ref(null)
const detailVisible = ref(false)
const detailActivity = ref(null)
const publishVisible = ref(false)
const publishActivity = ref(null)
const checkinVisible = ref(false)
const checkinActivity = ref(null)

const TYPE_MAP = {
  LECTURE: '讲座',
  RECRUIT: '宣讲会',
  CAREER: '就业指导',
  OTHER: '其他'
}

const STATUS_MAP = {
  UNPUBLISHED: { label: '未发布', tag: 'info' },
  REGISTERING: { label: '报名中', tag: 'success' },
  CLOSED: { label: '已截止', tag: 'warning' },
  ENDED: { label: '已结束', tag: 'info' }
}

const typeLabel = (t) => TYPE_MAP[t] || t
const statusLabel = (s) => STATUS_MAP[s]?.label || s
const statusTagType = (s) => STATUS_MAP[s]?.tag || 'info'
const fmtTime = (val) => (val ? String(val).replace('T', ' ').slice(0, 16) : '—')
const calcPercent = (enrolled, cap) => (!cap ? 0 : Math.min(100, Math.round((enrolled / cap) * 100)))

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (filters.type) params.type = filters.type
    if (filters.status) params.status = filters.status
    if (filters.keyword?.trim()) params.keyword = filters.keyword.trim()
    if (Array.isArray(filters.dateRange) && filters.dateRange.length === 2) {
      params.startFrom = filters.dateRange[0]
      params.startTo = filters.dateRange[1]
    }
    const res = await queryActivities(params)
    records.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (err) {
    ElMessage.error(err.message || '加载活动列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadData()
}

function handleReset() {
  filters.type = ''
  filters.status = ''
  filters.dateRange = null
  filters.keyword = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function openCreate() {
  editingActivity.value = null
  formVisible.value = true
}

function openPublish(row) {
  publishActivity.value = row
  publishVisible.value = true
}

function openCheckin(row) {
  checkinActivity.value = row
  checkinVisible.value = true
}

async function openEdit(row) {
  try {
    const res = await getActivityDetail(row.id)
    editingActivity.value = res.data
    formVisible.value = true
  } catch (err) {
    ElMessage.error(err.message || '获取活动最新信息失败')
  }
}

async function openDetail(row) {
  try {
    const res = await getActivityDetail(row.id)
    detailActivity.value = res.data
    detailVisible.value = true
  } catch (err) {
    ElMessage.error(err.message || '获取活动详情失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除活动「${row.name}」吗？删除后将立即关闭公开报名与签到入口，但已有报名记录会保留供管理审计。`,
      '二次确认删除',
      {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      }
    )
    const res = await deleteActivity(row.id)
    ElMessage.success(res.message || '删除成功')
    if (records.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    loadData()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') {
      ElMessage.error(err.message || '删除失败')
    }
  }
}

onMounted(loadData)
</script>

<style scoped>
.activity-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}
.spacer {
  flex: 1;
}
.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}
.act-name {
  font-weight: 600;
  color: #0f172a;
  margin-bottom: 4px;
}
.act-loc {
  font-size: 12px;
  color: #64748b;
}
.status-group {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 4px;
}
.time-cell {
  font-size: 13px;
  color: #1e293b;
}
.time-sub {
  font-size: 12px;
  color: #64748b;
}
.cap-text {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 5px;
}
.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
.intro-box {
  white-space: pre-wrap;
  line-height: 1.6;
}
</style>