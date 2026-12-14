<template>
  <div class="page">
    <div class="card">
      <div class="monitor-head">
        <div>
          <div class="head-title">环境数据接入</div>
          <div class="muted">HTTP 接口接收传感器上报数据，模拟设备实时上报并自动触发预警判定</div>
        </div>
        <div class="head-actions">
          <el-select v-model="barnId" placeholder="全部圈舍" clearable style="width: 150px" @change="loadLatest">
            <el-option v-for="barn in barns" :key="barn.id" :label="barn.barnName" :value="barn.id" />
          </el-select>
          <el-button @click="refresh">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
          <el-button type="primary" :loading="simulating" @click="simulate(5)">
            <el-icon><VideoPlay /></el-icon>
            模拟上报 5 条
          </el-button>
          <el-button :loading="simulating" @click="simulate(20)">批量 20 条</el-button>
          <el-button @click="openReport()">
            <el-icon><EditPen /></el-icon>
            手动上报
          </el-button>
        </div>
      </div>

      <div class="summary-row">
        <div class="summary-item">
          <span class="summary-label">在线设备</span>
          <span class="summary-value">{{ devices.length }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">状态正常</span>
          <span class="summary-value green">{{ stateCount('正常') }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">偏高预警</span>
          <span class="summary-value red">{{ stateCount('偏高') }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">偏低预警</span>
          <span class="summary-value orange">{{ stateCount('偏低') }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-label">暂无数据</span>
          <span class="summary-value gray">{{ stateCount('暂无数据') }}</span>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>设备最新监测数据</span>
        <span class="sub">阈值来自启用的预警规则</span>
      </div>
      <el-table :data="devices" v-loading="loadingLatest" size="default">
        <el-table-column label="圈舍" width="130">
          <template #default="{ row }">{{ row.barnName }}</template>
        </el-table-column>
        <el-table-column prop="deviceName" label="设备名称" min-width="160" />
        <el-table-column prop="metricName" label="监测指标" width="120" />
        <el-table-column label="最新值" width="130">
          <template #default="{ row }">
            <span v-if="row.value !== null" class="metric-value">{{ formatNumber(row.value, 2) }}</span>
            <span v-else class="muted">--</span>
            <span class="unit">{{ row.unit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="正常范围" width="150">
          <template #default="{ row }">
            <span v-if="row.warnMin !== null" class="muted">
              {{ formatNumber(row.warnMin) }} ~ {{ formatNumber(row.warnMax) }} {{ row.unit }}
            </span>
            <span v-else class="muted">未配置规则</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="stateType(row.state)" effect="light" size="small">{{ row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="采集时间" width="170">
          <template #default="{ row }">{{ formatTime(row.collectTime, true) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openReport(row)">上报</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <div class="card-title">
        <span>设备数据趋势</span>
        <el-select v-model="trendDevice" size="small" style="width: 220px" @change="loadTrend">
          <el-option v-for="item in devices" :key="item.deviceCode"
                     :label="`${item.barnName} · ${item.deviceName}`" :value="item.deviceCode" />
        </el-select>
      </div>
      <ChartBox :option="trendOption" height="266px" />
    </div>

    <div class="card">
      <div class="card-title">
        <span>采集数据明细</span>
        <span class="sub">最近上报的传感器记录</span>
      </div>
      <div class="filter-bar">
        <el-select v-model="query.barnId" placeholder="全部圈舍" clearable style="width: 150px" @change="loadRecords(1)">
          <el-option v-for="barn in barns" :key="barn.id" :label="barn.barnName" :value="barn.id" />
        </el-select>
        <el-select v-model="query.metric" placeholder="全部指标" clearable style="width: 150px" @change="loadRecords(1)">
          <el-option v-for="metric in metricOptions" :key="metric.value" :label="metric.label" :value="metric.value" />
        </el-select>
      </div>
      <el-table :data="records" v-loading="loadingRecords" size="small">
        <el-table-column prop="deviceCode" label="设备编号" width="140" />
        <el-table-column prop="metricName" label="监测指标" width="120" />
        <el-table-column label="采集值" width="110">
          <template #default="{ row }">{{ formatNumber(row.value, 2) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column label="采集时间" width="180">
          <template #default="{ row }">{{ formatTime(row.collectTime, true) }}</template>
        </el-table-column>
        <el-table-column prop="barnId" label="圈舍ID" width="100" />
        <el-table-column />
      </el-table>
      <div class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="recordTotal"
                       :page-size="query.size" :current-page="query.page"
                       @current-change="loadRecords" />
      </div>
    </div>

    <el-dialog v-model="reportVisible" title="模拟设备上报" width="440px">
      <el-form :model="reportForm" label-width="86px">
        <el-form-item label="上报设备">
          <el-select v-model="reportForm.deviceCode" placeholder="请选择设备" style="width: 100%">
            <el-option v-for="item in devices" :key="item.deviceCode"
                       :label="`${item.barnName} · ${item.deviceName}`" :value="item.deviceCode" />
          </el-select>
        </el-form-item>
        <el-form-item label="采集数值">
          <el-input-number v-model="reportForm.value" :precision="2" :step="0.5" style="width: 100%" />
          <div class="muted" style="margin-top: 6px">
            参考正常范围：{{ reportHint }}
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" :loading="reporting" @click="submitReport">提交上报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import ChartBox from '../components/ChartBox.vue'
import { getBarns, getLatest, getSensorData, reportSensor, simulateSensor } from '../api'
import { formatNumber, formatTime } from '../utils/format'

const barns = ref([])
const barnId = ref(null)
const devices = ref([])
const loadingLatest = ref(false)
const simulating = ref(false)
const reporting = ref(false)
const reportVisible = ref(false)
const reportForm = reactive({ deviceCode: '', value: 20 })
const records = ref([])
const recordTotal = ref(0)
const loadingRecords = ref(false)
const trendDevice = ref('')
const trendData = ref([])
const query = reactive({ page: 1, size: 10, barnId: null, metric: null })

const metricOptions = computed(() => {
  const map = new Map()
  devices.value.forEach((item) => map.set(item.metric, item.metricName))
  return [...map.entries()].map(([value, label]) => ({ value, label }))
})

const reportHint = computed(() => {
  const device = devices.value.find((item) => item.deviceCode === reportForm.deviceCode)
  if (!device || device.warnMin === null) return '未配置预警规则'
  return `${formatNumber(device.warnMin)} ~ ${formatNumber(device.warnMax)} ${device.unit}`
})

const selectedTrendDevice = computed(() => devices.value.find((item) => item.deviceCode === trendDevice.value))

const trendOption = computed(() => {
  const device = selectedTrendDevice.value
  const points = [...trendData.value].reverse()
  return {
    color: ['#2f9e6e'],
    tooltip: { trigger: 'axis' },
    grid: { left: 12, right: 24, top: 30, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((item) => formatTime(item.collectTime).slice(5)),
      axisLine: { lineStyle: { color: '#e3eaee' } },
      axisLabel: { color: '#8a97a3', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      name: device ? device.unit : '',
      splitLine: { lineStyle: { color: '#eef3f5' } },
      axisLabel: { color: '#8a97a3' }
    },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: points.map((item) => item.value),
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(47,158,110,0.25)' },
              { offset: 1, color: 'rgba(47,158,110,0.02)' }
            ]
          }
        },
        markLine: device && device.warnMin !== null
          ? {
              silent: true,
              symbol: 'none',
              lineStyle: { type: 'dashed', color: '#e2662c' },
              label: { color: '#e2662c', fontSize: 11 },
              data: [
                { yAxis: device.warnMax, name: '上限' },
                { yAxis: device.warnMin, name: '下限' }
              ]
            }
          : undefined
      }
    ]
  }
})

const stateType = (state) => {
  if (state === '正常') return 'success'
  if (state === '偏高') return 'danger'
  if (state === '偏低') return 'warning'
  return 'info'
}

const stateCount = (state) => devices.value.filter((item) => item.state === state).length

const loadLatest = async () => {
  loadingLatest.value = true
  try {
    devices.value = (await getLatest(barnId.value)) || []
    if (!trendDevice.value && devices.value.length) {
      trendDevice.value = devices.value[0].deviceCode
      await loadTrend()
    }
  } finally {
    loadingLatest.value = false
  }
}

const loadTrend = async () => {
  if (!trendDevice.value) return
  const data = await getSensorData({ page: 1, size: 20, deviceCode: trendDevice.value })
  trendData.value = data.records || []
}

const loadRecords = async (page) => {
  if (page) query.page = page
  loadingRecords.value = true
  try {
    const data = await getSensorData({ ...query })
    records.value = data.records || []
    recordTotal.value = data.total || 0
  } finally {
    loadingRecords.value = false
  }
}

const refresh = async () => {
  await loadLatest()
  await loadRecords(query.page)
  if (trendDevice.value) await loadTrend()
}

const simulate = async (count) => {
  simulating.value = true
  try {
    const result = await simulateSensor({ count })
    ElMessage.success(`已模拟上报 ${result.count} 条数据，触发 ${result.alarmCount} 条新告警`)
    await refresh()
  } finally {
    simulating.value = false
  }
}

const openReport = (row) => {
  reportForm.deviceCode = row?.deviceCode || devices.value[0]?.deviceCode || ''
  reportForm.value = row?.value !== null && row?.value !== undefined ? Number(row.value) : 20
  reportVisible.value = true
}

const submitReport = async () => {
  if (!reportForm.deviceCode) {
    ElMessage.warning('请选择上报设备')
    return
  }
  reporting.value = true
  try {
    const result = await reportSensor({
      deviceCode: reportForm.deviceCode,
      value: reportForm.value
    })
    reportVisible.value = false
    ElMessage.success(result.alarmCount > 0
      ? `上报成功，触发 ${result.alarmCount} 条告警`
      : '上报成功，数据正常')
    await refresh()
  } finally {
    reporting.value = false
  }
}

onMounted(async () => {
  barns.value = (await getBarns()) || []
  await loadLatest()
  await loadRecords(1)
})
</script>

<style scoped>
.monitor-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
}

.head-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f382f;
  margin-bottom: 6px;
}

.head-actions {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.summary-row {
  display: flex;
  gap: 38px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed #e8eef0;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.summary-label {
  font-size: 12px;
  color: #8a97a3;
}

.summary-value {
  font-size: 22px;
  font-weight: 700;
  color: #1f382f;
  line-height: 1;
}

.summary-value.green {
  color: #2f9e6e;
}

.summary-value.red {
  color: #d63b3b;
}

.summary-value.orange {
  color: #e2662c;
}

.summary-value.gray {
  color: #9aa7b1;
}

.metric-value {
  font-weight: 600;
  color: #1f382f;
  font-size: 14px;
}

.unit {
  font-size: 11px;
  color: #96a3ad;
  margin-left: 3px;
}
</style>
