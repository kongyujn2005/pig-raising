<template>
  <div class="page">
    <h3 class="page__title">告警等级划分</h3>
    <p class="page__desc">维护一般、较重、严重、紧急四级告警的颜色标识、响应时限与升级条件。</p>

    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-button type="primary" @click="save">保存配置</el-button>
      <el-tag v-if="dirty" type="warning" effect="plain">存在未保存的修改</el-tag>
      <span class="page__desc" style="margin: 0">响应时限单位为分钟，超时未确认将按升级条件自动提级。</span>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="name" label="等级" width="110">
        <template #default="{ row }">
          <el-tag :color="row.color" effect="dark" size="small" style="border: none; color: #ffffff">{{ row.name }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标识颜色" width="140">
        <template #default="{ row }">
          <el-color-picker v-model="row.color" size="small" @change="dirty = true" />
        </template>
      </el-table-column>
      <el-table-column label="响应时限(分钟)" width="170">
        <template #default="{ row }">
          <el-input-number v-model="row.respondMinutes" :min="5" :step="10" size="small" @change="dirty = true" />
        </template>
      </el-table-column>
      <el-table-column label="推送渠道" min-width="210">
        <template #default="{ row }">
          <el-input v-model="row.channels" size="small" @input="dirty = true" />
        </template>
      </el-table-column>
      <el-table-column label="升级条件" min-width="280">
        <template #default="{ row }">
          <el-input v-model="row.escalate" size="small" @input="dirty = true" />
        </template>
      </el-table-column>
      <el-table-column label="启用" width="100">
        <template #default="{ row }">
          <el-switch v-model="row.enabled" @change="onSwitch(row)" />
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchAlarmLevels, saveAlarmLevels } from '../api/alert'

const rows = ref([])
const loading = ref(false)
const dirty = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = await fetchAlarmLevels()
    dirty.value = false
  } finally {
    loading.value = false
  }
}

function onSwitch(row) {
  dirty.value = true
  ElMessage.info(`${row.name} 等级已${row.enabled ? '启用' : '停用'}`)
}

async function save() {
  const invalid = rows.value.find((row) => !row.color || !row.respondMinutes)
  if (invalid) {
    ElMessage.warning(`${invalid.name} 等级的颜色与响应时限不能为空`)
    return
  }
  const result = await saveAlarmLevels(rows.value)
  dirty.value = false
  ElMessage.success(`已保存，共更新 ${result.updated} 个等级（${result.savedAt}）`)
}

onMounted(load)
</script>
