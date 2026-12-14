<template>
  <div class="page">
    <h3 class="page__title">历史数据存储</h3>
    <p class="page__desc">按时间与传感器查询清洗后的历史数据，支持导出与归档清理。</p>

    <div class="toolbar">
      <el-date-picker
        v-model="range"
        type="datetimerange"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        value-format="YYYY-MM-DD HH:mm:ss"
        style="width: 340px"
      />
      <el-select v-model="sensorCode" placeholder="全部传感器" clearable style="width: 180px">
        <el-option v-for="code in sensorOptions" :key="code" :label="code" :value="code" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="search">查询</el-button>
      <el-button @click="exportCsv">导出 CSV</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small">
      <el-table-column prop="collectTime" label="采集时间" width="180" />
      <el-table-column prop="sensorCode" label="传感器" width="120" />
      <el-table-column label="温度(℃)" width="110">
        <template #default="{ row }">{{ row.temperature ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="湿度(%)" width="110">
        <template #default="{ row }">{{ row.humidity ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="氨气(ppm)" width="120">
        <template #default="{ row }">{{ row.ammonia ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="二氧化碳(ppm)">
        <template #default="{ row }">{{ row.co2 ?? '—' }}</template>
      </el-table-column>
    </el-table>

    <div class="footer">
      <span class="page__desc" style="margin: 0">共 {{ total }} 条，已按采集时间倒序</span>
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="search"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchHistory } from '../api/env'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref(null)
const sensorCode = ref('')
const page = ref(1)
const pageSize = 10
const sensorOptions = ['TH-001', 'TH-002', 'NH3-001', 'CO2-001', 'LI-001']

async function search() {
  loading.value = true
  try {
    const data = await fetchHistory({ range: range.value, sensorCode: sensorCode.value })
    total.value = data.total
    rows.value = data.rows.slice((page.value - 1) * pageSize, page.value * pageSize)
  } finally {
    loading.value = false
  }
}

function exportCsv() {
  if (!rows.value.length) {
    ElMessage.warning('当前没有可导出的数据')
    return
  }
  const header = '采集时间,传感器,温度,湿度,氨气,二氧化碳'
  const body = rows.value
    .map((row) => [row.collectTime, row.sensorCode, row.temperature, row.humidity, row.ammonia, row.co2].join(','))
    .join('\n')
  const blob = new Blob([`\ufeff${header}\n${body}`], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `env-history-${Date.now()}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
  ElMessage.success('已导出当前页数据')
}

onMounted(search)
</script>

<style scoped>
.footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}
</style>
