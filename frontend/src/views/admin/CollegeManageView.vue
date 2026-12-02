<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>学院字典管理（t_college）</span>
        <div class="add-row">
          <el-input v-model="newName" placeholder="输入新增学院名称" style="width: 240px" clearable />
          <el-input-number v-model="newSort" :min="0" :max="9999" style="width: 120px" />
          <el-button type="primary" :loading="saving" @click="handleCreate">添加学院</el-button>
        </div>
      </div>
    </template>

    <el-table :data="colleges" v-loading="loading" stripe border>
      <el-table-column prop="id" label="编号" width="180" />
      <el-table-column prop="name" label="学院名称" min-width="240" />
      <el-table-column prop="sortOrder" label="排序号" width="100" align="center" />
      <el-table-column label="状态" width="140" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.enabled === 1"
            active-text="启用"
            inactive-text="停用"
            @change="(val) => handleToggle(row, val)"
          />
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createCollege, listAllColleges, toggleCollegeEnabled } from '../../api/auth'

const colleges = ref([])
const loading = ref(false)
const saving = ref(false)
const newName = ref('')
const newSort = ref(100)

async function loadData() {
  loading.value = true
  try {
    const res = await listAllColleges()
    colleges.value = res.data || []
  } catch (err) {
    ElMessage.error(err.message)
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  if (!newName.value.trim()) {
    ElMessage.warning('请输入学院名称')
    return
  }
  saving.value = true
  try {
    await createCollege({ name: newName.value.trim(), sortOrder: newSort.value })
    ElMessage.success('学院添加成功')
    newName.value = ''
    await loadData()
  } catch (err) {
    ElMessage.error(err.message)
  } finally {
    saving.value = false
  }
}

async function handleToggle(row, enabled) {
  try {
    await toggleCollegeEnabled(row.id, enabled)
    row.enabled = enabled ? 1 : 0
    ElMessage.success(enabled ? '已启用学院' : '已停用学院（历史报名关联不受影响）')
  } catch (err) {
    ElMessage.error(err.message)
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  font-weight: 600;
}
.add-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
</style>
