<template>
  <div class="page">
    <h3 class="page__title">阈值参数配置</h3>
    <p class="page__desc">按栏舍与指标维护上下限，超出范围由预警子系统判定告警。</p>

    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-button type="primary" :disabled="!editRow" @click="save">保存修改</el-button>
      <el-tag v-if="editRow" type="warning" effect="plain">正在编辑：{{ editRow.barn }} / {{ editRow.metric }}</el-tag>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe highlight-current-row @current-change="pick">
      <el-table-column prop="barn" label="栏舍" width="130" />
      <el-table-column prop="metric" label="指标" width="130" />
      <el-table-column label="下限" width="140">
        <template #default="{ row }">
          <el-input-number v-model="row.min" :step="0.5" size="small" :disabled="editRow !== row" />
        </template>
      </el-table-column>
      <el-table-column label="上限" width="140">
        <template #default="{ row }">
          <el-input-number v-model="row.max" :step="0.5" size="small" :disabled="editRow !== row" />
        </template>
      </el-table-column>
      <el-table-column prop="unit" label="单位" width="90" />
      <el-table-column label="告警等级" width="140">
        <template #default="{ row }">
          <el-select v-model="row.level" size="small" :disabled="editRow !== row">
            <el-option label="一般" value="一般" />
            <el-option label="严重" value="严重" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" width="180" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="editRow = row">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchThresholds } from '../api/env'

const rows = ref([])
const loading = ref(false)
const editRow = ref(null)

async function load() {
  loading.value = true
  try {
    rows.value = await fetchThresholds()
  } finally {
    loading.value = false
  }
}

function pick(row) {
  if (row) editRow.value = row
}

function save() {
  if (!editRow.value) return
  if (editRow.value.min >= editRow.value.max) {
    ElMessage.warning('下限必须小于上限')
    return
  }
  editRow.value.updatedAt = new Date().toLocaleString('zh-CN', { hour12: false })
  editRow.value.updatedBy = 'kongyujn2005'
  ElMessage.success('阈值已保存')
  editRow.value = null
}

onMounted(load)
</script>
