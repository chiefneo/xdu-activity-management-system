<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑活动（保留历史报名）' : '创建新活动'"
    width="760px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-alert
      v-if="isEdit"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
      :title="`当前版本 version = ${form.version} · 已报名 ${enrolledCount} 人（修改人数上限不得低于 ${enrolledCount} 人）`"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-row :gutter="16">
        <el-col :span="16">
          <el-form-item label="活动名称" prop="name">
            <el-input v-model="form.name" placeholder="2~100 字符，如：2026年西电春季名企软件工程宣讲会" maxlength="100" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="活动类型" prop="type">
            <el-select v-model="form.type" placeholder="请选择类型" style="width: 100%">
              <el-option label="讲座（LECTURE）" value="LECTURE" />
              <el-option label="宣讲会（RECRUIT）" value="RECRUIT" />
              <el-option label="就业指导（CAREER）" value="CAREER" />
              <el-option label="其他活动（OTHER）" value="OTHER" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="报名开始时间" prop="registrationStart">
            <el-date-picker
              v-model="form.registrationStart"
              type="datetime"
              placeholder="选择报名开始时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="报名截止时间（左闭右开）" prop="registrationDeadline">
            <el-date-picker
              v-model="form.registrationDeadline"
              type="datetime"
              placeholder="选择报名截止时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="活动开始时间" prop="startTime">
            <el-date-picker
              v-model="form.startTime"
              type="datetime"
              placeholder="选择活动开始时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="活动结束时间" prop="endTime">
            <el-date-picker
              v-model="form.endTime"
              type="datetime"
              placeholder="选择活动结束时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="16">
          <el-form-item label="活动地点" prop="location">
            <el-input v-model="form.location" placeholder="如：西安电子科技大学南校区大学生活动中心报告厅" maxlength="200" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="人数上限" prop="capacity">
            <el-input-number
              v-model="form.capacity"
              :min="Math.max(1, enrolledCount)"
              :max="100000"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="线上直播链接（可选，仅支持 HTTPS）" prop="liveUrl">
        <el-input v-model="form.liveUrl" placeholder="https://live.xdu.edu.cn/room/..." clearable />
      </el-form-item>

      <el-form-item label="活动简介（保存前自动执行安全清洗）" prop="intro">
        <el-input
          v-model="form.intro"
          type="textarea"
          :rows="4"
          placeholder="介绍活动主讲人、内容安排与注意事项"
          maxlength="20000"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取 消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存修改' : '确认创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createActivity, updateActivity } from '../../api/activity'

const props = defineProps({
  visible: { type: Boolean, default: false },
  activity: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref(null)
const submitting = ref(false)
const isEdit = computed(() => Boolean(props.activity?.id))
const enrolledCount = computed(() => props.activity?.enrolledCount || 0)

const emptyForm = () => ({
  version: 0,
  name: '',
  type: 'LECTURE',
  intro: '',
  registrationStart: '',
  registrationDeadline: '',
  startTime: '',
  endTime: '',
  location: '',
  capacity: 100,
  liveUrl: ''
})

const form = reactive(emptyForm())

watch(
  () => [props.visible, props.activity],
  ([vis, act]) => {
    if (!vis) return
    if (act && act.id) {
      Object.assign(form, {
        version: act.version ?? 0,
        name: act.name || '',
        type: act.type || 'LECTURE',
        intro: act.intro || '',
        registrationStart: act.registrationStart || '',
        registrationDeadline: act.registrationDeadline || '',
        startTime: act.startTime || '',
        endTime: act.endTime || '',
        location: act.location || '',
        capacity: act.capacity || 100,
        liveUrl: act.liveUrl || ''
      })
    } else {
      Object.assign(form, emptyForm())
    }
    formRef.value?.clearValidate()
  },
  { immediate: true }
)

const validateLiveUrl = (_rule, value, callback) => {
  if (!value || !value.trim()) {
    callback()
    return
  }
  if (!/^https:\/\/[^\s]+$/i.test(value.trim())) {
    callback(new Error('直播链接必须以 https:// 开头'))
    return
  }
  callback()
}

const rules = {
  name: [
    { required: true, message: '请输入活动名称', trigger: 'blur' },
    { min: 2, max: 100, message: '活动名称须为 2 至 100 个字符', trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
  registrationStart: [{ required: true, message: '请选择报名开始时间', trigger: 'change' }],
  registrationDeadline: [{ required: true, message: '请选择报名截止时间', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择活动开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择活动结束时间', trigger: 'change' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入正整数人数上限', trigger: 'change' }],
  liveUrl: [{ validator: validateLiveUrl, trigger: 'blur' }],
  intro: [{ required: true, message: '请输入活动简介', trigger: 'blur' }]
}

function handleClose() {
  emit('update:visible', false)
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  if (
    !(form.registrationStart < form.registrationDeadline
      && form.registrationDeadline <= form.startTime
      && form.startTime < form.endTime)
  ) {
    ElMessage.warning('时间顺序有误：须满足 报名开始 < 报名截止 <= 活动开始 < 活动结束')
    return
  }

  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      type: form.type,
      intro: form.intro,
      registrationStart: form.registrationStart,
      registrationDeadline: form.registrationDeadline,
      startTime: form.startTime,
      endTime: form.endTime,
      location: form.location.trim(),
      capacity: form.capacity,
      liveUrl: form.liveUrl ? form.liveUrl.trim() : null
    }
    if (isEdit.value) {
      const res = await updateActivity(props.activity.id, { ...payload, version: form.version })
      ElMessage.success(res.message || '活动更新成功')
    } else {
      const res = await createActivity(payload)
      ElMessage.success(res.message || '活动创建成功')
    }
    emit('saved')
    emit('update:visible', false)
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    submitting.value = false
  }
}
</script>