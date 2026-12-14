<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">饮水监测</h2>
        <p class="page-desc">接收饮水传感器数据，监控流量、水质、水温，超阈值自动生成异常告警</p>
      </div>
      <div>
        <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
        <el-button type="primary" :icon="Odometer" @click="simulate">模拟设备上报</el-button>
      </div>
    </div>

    <div class="table-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="实时监测" name="monitor">
          <div class="toolbar">
            <el-select v-model="monitorQuery.barnId" placeholder="全部栏舍" clearable style="width: 170px">
              <el-option v-for="b in barns" :key="b.id" :label="`${b.barnNo} ${b.name}`" :value="b.id" />
            </el-select>
            <el-input v-model="monitorQuery.deviceNo" placeholder="设备编号" clearable style="width: 160px" @keyup.enter="loadMonitor" />
            <el-select v-model="hours" style="width: 140px" @change="loadChart">
              <el-option label="近 6 小时" :value="6" />
              <el-option label="近 12 小时" :value="12" />
              <el-option label="近 24 小时" :value="24" />
              <el-option label="近 48 小时" :value="48" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="loadMonitor">查询</el-button>
            <el-button :icon="Refresh" @click="resetMonitor">重置</el-button>
          </div>

          <div class="chart-card" style="margin-bottom: 14px">
            <div class="chart-title">饮水趋势（流量 / 水温）</div>
            <div ref="chartRef" class="chart" style="height: 280px"></div>
          </div>

          <el-table :data="records" v-loading="monitorLoading" border stripe>
            <el-table-column prop="deviceNo" label="设备编号" width="120" />
            <el-table-column label="栏舍" min-width="140">
              <template #default="{ row }">{{ barnName(row.barnId) }}</template>
            </el-table-column>
            <el-table-column prop="flow" label="流量(L/min)" width="115" />
            <el-table-column prop="waterTemp" label="水温(℃)" width="100" />
            <el-table-column prop="quality" label="水质(mg/L)" width="115" />
            <el-table-column prop="recordTime" label="采集时间" width="170" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.warningFlag === 1 ? 'danger' : 'success'" effect="light">
                  {{ row.warningFlag === 1 ? '异常' : '正常' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="monitorQuery.current"
              v-model:page-size="monitorQuery.size"
              :total="monitorTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadMonitor"
              @size-change="loadMonitor"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="异常告警" name="alert">
          <div class="toolbar">
            <el-select v-model="alertQuery.status" placeholder="全部状态" clearable style="width: 150px" @change="searchAlerts">
              <el-option label="待处理" value="UNHANDLED" />
              <el-option label="已处理" value="HANDLED" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="searchAlerts">查询</el-button>
          </div>

          <el-table :data="alerts" v-loading="alertLoading" border stripe>
            <el-table-column prop="deviceNo" label="设备" width="110" />
            <el-table-column label="栏舍" min-width="140">
              <template #default="{ row }">{{ barnName(row.barnId) }}</template>
            </el-table-column>
            <el-table-column prop="alertType" label="异常类型" width="110">
              <template #default="{ row }">
                <el-tag type="danger" effect="plain">{{ row.alertType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="alertValue" label="异常值" width="120" />
            <el-table-column prop="thresholdDesc" label="阈值范围" width="150" />
            <el-table-column prop="alertTime" label="告警时间" width="170" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'HANDLED' ? 'success' : 'warning'" effect="light">
                  {{ row.status === 'HANDLED' ? '已处理' : '待处理' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleRemark" label="处理说明" min-width="140" show-overflow-tooltip />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :disabled="row.status === 'HANDLED'" @click="openHandle(row)">处理</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="alertQuery.current"
              v-model:page-size="alertQuery.size"
              :total="alertTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadAlerts"
              @size-change="loadAlerts"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="阈值设置" name="threshold">
          <div class="toolbar">
            <span class="muted">按栏舍配置饮水阈值，超限数据将自动写入异常记录并生成告警</span>
            <span class="spacer"></span>
            <el-button type="primary" :icon="Plus" @click="openThresholdCreate">新增阈值</el-button>
          </div>

          <el-table :data="thresholds" v-loading="thresholdLoading" border stripe>
            <el-table-column label="栏舍" min-width="170">
              <template #default="{ row }">{{ barnName(row.barnId) }}</template>
            </el-table-column>
            <el-table-column label="流量范围(L/min)" width="170">
              <template #default="{ row }">{{ rangeText(row.flowMin, row.flowMax) }}</template>
            </el-table-column>
            <el-table-column label="水温范围(℃)" width="160">
              <template #default="{ row }">{{ rangeText(row.tempMin, row.tempMax) }}</template>
            </el-table-column>
            <el-table-column label="水质范围(mg/L)" width="170">
              <template #default="{ row }">{{ rangeText(row.qualityMin, row.qualityMax) }}</template>
            </el-table-column>
            <el-table-column label="启用" width="90">
              <template #default="{ row }">
                <el-tag :type="row.enabled === 1 ? 'success' : 'info'" effect="light">
                  {{ row.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openThresholdEdit(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 告警处理 -->
    <el-dialog v-model="handleVisible" title="处理异常告警" width="460px" destroy-on-close>
      <el-alert
        v-if="handleRow"
        :title="`${handleRow.alertType}：${handleRow.alertValue}（阈值 ${handleRow.thresholdDesc}）`"
        type="warning"
        :closable="false"
        style="margin-bottom: 14px"
      />
      <el-form label-width="80px">
        <el-form-item label="处理说明" required>
          <el-input v-model="handleRemark" type="textarea" :rows="3" maxlength="255" placeholder="请填写处理措施与结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>

    <!-- 阈值配置 -->
    <el-dialog v-model="thresholdVisible" :title="thresholdForm.id ? '编辑阈值' : '新增阈值'" width="520px" destroy-on-close>
      <el-form :model="thresholdForm" label-width="105px">
        <el-form-item label="栏舍" required>
          <el-select v-model="thresholdForm.barnId" :disabled="!!thresholdForm.id" placeholder="请选择栏舍" style="width: 100%">
            <el-option v-for="b in barns" :key="b.id" :label="`${b.barnNo} ${b.name}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="流量下限/上限">
          <el-input-number v-model="thresholdForm.flowMin" :min="0" :precision="2" style="width: 45%" />
          <span style="margin: 0 8px">~</span>
          <el-input-number v-model="thresholdForm.flowMax" :min="0" :precision="2" style="width: 45%" />
        </el-form-item>
        <el-form-item label="水温下限/上限">
          <el-input-number v-model="thresholdForm.tempMin" :min="-20" :max="60" :precision="2" style="width: 45%" />
          <span style="margin: 0 8px">~</span>
          <el-input-number v-model="thresholdForm.tempMax" :min="-20" :max="60" :precision="2" style="width: 45%" />
        </el-form-item>
        <el-form-item label="水质下限/上限">
          <el-input-number v-model="thresholdForm.qualityMin" :min="0" :precision="2" style="width: 45%" />
          <span style="margin: 0 8px">~</span>
          <el-input-number v-model="thresholdForm.qualityMax" :min="0" :precision="2" style="width: 45%" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="thresholdForm.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="thresholdVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitThreshold">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Odometer, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  handleWaterAlert,
  listBarn,
  listThreshold,
  pageWaterAlert,
  pageWaterRecord,
  saveThreshold,
  simulateWater,
  waterTrend
} from '../../api'

const route = useRoute()
const activeTab = ref(route.query.tab === 'alert' ? 'alert' : 'monitor')
const barns = ref([])
const saving = ref(false)

const monitorQuery = reactive({ current: 1, size: 10, barnId: null, deviceNo: '' })
const records = ref([])
const monitorTotal = ref(0)
const monitorLoading = ref(false)
const hours = ref(24)
const chartRef = ref()
let chart = null

const alertQuery = reactive({ current: 1, size: 10, status: '' })
const alerts = ref([])
const alertTotal = ref(0)
const alertLoading = ref(false)
const handleVisible = ref(false)
const handleRow = ref(null)
const handleRemark = ref('')

const thresholds = ref([])
const thresholdLoading = ref(false)
const thresholdVisible = ref(false)
const thresholdForm = reactive({
  id: null,
  barnId: null,
  flowMin: 5,
  flowMax: 30,
  tempMin: 8,
  tempMax: 25,
  qualityMin: 0,
  qualityMax: 800,
  enabled: 1
})

const barnName = (id) => {
  const barn = barns.value.find((b) => b.id === id)
  return barn ? `${barn.barnNo} ${barn.name}` : '-'
}

const rangeText = (min, max) => `${min ?? '-'} ~ ${max ?? '-'}`

const loadChart = async () => {
  const data = await waterTrend({
    barnId: monitorQuery.barnId || undefined,
    deviceNo: monitorQuery.deviceNo || undefined,
    hours: hours.value
  })
  await nextTick()
  if (!chart && chartRef.value) chart = echarts.init(chartRef.value)
  if (!chart) return
  chart.setOption(
    {
      color: ['#2f9e5f', '#f0a85c'],
      tooltip: { trigger: 'axis' },
      legend: { data: ['流量(L/min)', '水温(℃)'], right: 10, top: 0 },
      grid: { left: 50, right: 55, top: 40, bottom: 36 },
      xAxis: {
        type: 'category',
        data: data.map((i) => (i.recordTime || '').substring(11, 16)),
        axisLabel: { color: '#7c8c82' },
        axisLine: { lineStyle: { color: '#d5ded8' } }
      },
      yAxis: [
        { type: 'value', name: 'L/min', splitLine: { lineStyle: { color: '#eef2ef' } } },
        { type: 'value', name: '℃', splitLine: { show: false } }
      ],
      series: [
        {
          name: '流量(L/min)',
          type: 'line',
          smooth: true,
          symbolSize: 6,
          areaStyle: { opacity: 0.08 },
          data: data.map((i) => i.flow)
        },
        {
          name: '水温(℃)',
          type: 'line',
          smooth: true,
          yAxisIndex: 1,
          symbolSize: 6,
          data: data.map((i) => i.waterTemp)
        }
      ]
    },
    true
  )
}

const loadMonitor = async () => {
  monitorLoading.value = true
  try {
    const [data] = await Promise.all([
      pageWaterRecord(monitorQuery),
      loadChart()
    ])
    records.value = data.records
    monitorTotal.value = data.total
  } finally {
    monitorLoading.value = false
  }
}

const resetMonitor = () => {
  monitorQuery.barnId = null
  monitorQuery.deviceNo = ''
  monitorQuery.current = 1
  loadMonitor()
}

const searchAlerts = () => {
  alertQuery.current = 1
  loadAlerts()
}

const loadAlerts = async () => {
  alertLoading.value = true
  try {
    const data = await pageWaterAlert(alertQuery)
    alerts.value = data.records
    alertTotal.value = data.total
  } finally {
    alertLoading.value = false
  }
}

const openHandle = (row) => {
  handleRow.value = row
  handleRemark.value = ''
  handleVisible.value = true
}

const submitHandle = async () => {
  if (!handleRemark.value.trim()) {
    ElMessage.warning('请填写处理说明')
    return
  }
  saving.value = true
  try {
    await handleWaterAlert(handleRow.value.id, { handleRemark: handleRemark.value })
    ElMessage.success('已处理')
    handleVisible.value = false
    loadAlerts()
    loadMonitor()
  } finally {
    saving.value = false
  }
}

const loadThresholds = async () => {
  thresholdLoading.value = true
  try {
    thresholds.value = await listThreshold()
  } finally {
    thresholdLoading.value = false
  }
}

const openThresholdCreate = () => {
  Object.assign(thresholdForm, {
    id: null,
    barnId: null,
    flowMin: 5,
    flowMax: 30,
    tempMin: 8,
    tempMax: 25,
    qualityMin: 0,
    qualityMax: 800,
    enabled: 1
  })
  thresholdVisible.value = true
}

const openThresholdEdit = (row) => {
  Object.assign(thresholdForm, row)
  thresholdVisible.value = true
}

const submitThreshold = async () => {
  if (!thresholdForm.barnId) {
    ElMessage.warning('请选择栏舍')
    return
  }
  saving.value = true
  try {
    await saveThreshold({ ...thresholdForm })
    ElMessage.success('保存成功')
    thresholdVisible.value = false
    loadThresholds()
  } finally {
    saving.value = false
  }
}

const simulate = async () => {
  const barnId = monitorQuery.barnId || barns.value[0]?.id
  if (!barnId) {
    ElMessage.warning('请先选择栏舍')
    return
  }
  try {
    await ElMessageBox.confirm('将模拟设备上报 24 条饮水数据（含少量超阈值数据），是否继续？', '模拟上报', {
      type: 'info'
    })
  } catch {
    return
  }
  await simulateWater({
    barnId,
    deviceNo: monitorQuery.deviceNo || 'DEV-001',
    count: 24
  })
  ElMessage.success('模拟上报完成')
  loadMonitor()
  loadAlerts()
}

const onTabChange = (name) => {
  if (name === 'monitor') {
    loadMonitor()
    nextTick(() => chart?.resize())
  } else if (name === 'alert') loadAlerts()
  else if (name === 'threshold') loadThresholds()
}

const refreshAll = () => {
  if (activeTab.value === 'monitor') loadMonitor()
  else if (activeTab.value === 'alert') loadAlerts()
  else loadThresholds()
}

const resize = () => chart?.resize()

onMounted(async () => {
  barns.value = await listBarn()
  await loadMonitor()
  loadAlerts()
  loadThresholds()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart?.dispose()
})
</script>
