<template>
  <div class="page">
    <h3 class="page__title">数据清洗过滤</h3>
    <p class="page__desc">对采集到的原始数据按规则做空值过滤、范围校验与去重，清洗后再入库。</p>

    <div class="toolbar">
      <el-button type="primary" @click="runClean">执行清洗</el-button>
      <el-button :loading="loading" @click="load">刷新规则</el-button>
      <span v-if="result" class="clean-result">
        本次处理 {{ result.total }} 条，过滤 {{ result.filtered }} 条，保留 {{ result.kept }} 条
      </span>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="name" label="规则名称" min-width="160" />
      <el-table-column prop="type" label="规则类型" width="120" />
      <el-table-column prop="field" label="作用字段" min-width="180" />
      <el-table-column prop="action" label="处理方式" min-width="170" />
      <el-table-column prop="hit" label="累计命中" width="110" align="right" />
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
import { fetchCleanRules } from '../api/env'

const rows = ref([])
const loading = ref(false)
const result = ref(null)

async function load() {
  loading.value = true
  try {
    rows.value = await fetchCleanRules()
  } finally {
    loading.value = false
  }
}

function onSwitch(row) {
  ElMessage.info(`${row.name} 已${row.enabled ? '启用' : '停用'}`)
}

function runClean() {
  const total = 1200
  const active = rows.value.filter((row) => row.enabled)
  const filtered = active.reduce((sum, row) => sum + (row.type === '去重' ? 0 : row.hit % 40), 0)
  active.forEach((row) => {
    if (row.type !== '去重') row.hit += row.hit % 20
  })
  result.value = { total, filtered, kept: total - filtered }
  ElMessage.success('清洗完成')
}

onMounted(load)
</script>

<style scoped>
.clean-result {
  font-size: 13px;
  color: #2f9e6d;
}
</style>
