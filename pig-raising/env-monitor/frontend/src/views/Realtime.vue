<template>
  <div class="page">
    <h3 class="page__title">实时数据展示</h3>
    <p class="page__desc">展示各栏舍当前环境指标，越界指标标红提示。</p>

    <div class="toolbar">
      <el-switch v-model="autoRefresh" active-text="自动刷新（3s）" />
      <el-button :loading="loading" @click="load">立即刷新</el-button>
      <span class="page__desc" style="margin: 0">最近刷新：{{ updatedAt || '—' }}</span>
    </div>

    <div class="card-grid" v-loading="loading">
      <el-card v-for="item in metrics" :key="item.key" shadow="never">
        <div class="metric">
          <span class="metric__label">{{ item.label }}</span>
          <div class="metric__value" :class="{ 'metric__value--alarm': isAlarm(item) }">
            {{ item.value }}<small>{{ item.unit }}</small>
          </div>
          <span class="metric__range">正常范围 {{ item.min }} ~ {{ item.max }}{{ item.unit }}</span>
          <el-tag v-if="isAlarm(item)" type="danger" size="small" effect="dark">超出阈值</el-tag>
          <el-tag v-else type="success" size="small" effect="plain">正常</el-tag>
        </div>
      </el-card>
    </div>

    <h4 class="sub-title">最新上报记录</h4>
    <el-table :data="rows" border stripe size="small">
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
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { fetchRealtimeMetrics, fetchRealtimeRows } from '../api/env'

const metrics = ref([])
const rows = ref([])
const loading = ref(false)
const autoRefresh = ref(true)
const updatedAt = ref('')
let timer = null

function isAlarm(item) {
  return item.value < item.min || item.value > item.max
}

async function load() {
  loading.value = true
  try {
    const [metricData, rowData] = await Promise.all([fetchRealtimeMetrics(), fetchRealtimeRows()])
    metrics.value = metricData
    rows.value = rowData
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  } finally {
    loading.value = false
  }
}

function startTimer() {
  stopTimer()
  timer = window.setInterval(load, 3000)
}

function stopTimer() {
  if (timer) {
    window.clearInterval(timer)
    timer = null
  }
}

watch(autoRefresh, (value) => (value ? startTimer() : stopTimer()))

onMounted(() => {
  load()
  if (autoRefresh.value) startTimer()
})

onBeforeUnmount(stopTimer)
</script>

<style scoped>
.metric {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.metric__label {
  font-size: 13px;
  color: #6b7280;
}

.metric__value {
  font-size: 26px;
  font-weight: 600;
  color: #1f2937;
}

.metric__value--alarm {
  color: #d9534f;
}

.metric__value small {
  font-size: 13px;
  font-weight: 400;
  margin-left: 2px;
  color: #6b7280;
}

.metric__range {
  font-size: 12px;
  color: #9ca3af;
}

.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}
</style>
