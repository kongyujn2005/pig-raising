<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">环境监测</h2>
        <p class="page-desc">覆盖畜禽 / 水产 / 设施种植三大品类，按传感器指标采集、超阈值自动告警</p>
      </div>
      <div>
        <el-radio-group v-model="category" size="default" @change="onCategoryChange" style="margin-right: 12px">
          <el-radio-button label="LIVESTOCK">畜禽养殖</el-radio-button>
          <el-radio-button label="AQUATIC">水产养殖</el-radio-button>
          <el-radio-button label="GREENHOUSE">设施种植</el-radio-button>
        </el-radio-group>
        <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
        <el-button type="primary" :icon="Odometer" @click="simulate">模拟上报</el-button>
      </div>
    </div>

    <div class="table-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- 实时监测 -->
        <el-tab-pane label="实时监测" name="monitor">
          <div class="toolbar">
            <el-select v-model="monitorQuery.deviceNo" placeholder="全部设备" clearable style="width: 200px" @change="loadMonitor">
              <el-option v-for="d in devices" :key="d.deviceNo" :label="`${d.deviceNo} ${d.name || ''}`" :value="d.deviceNo" />
            </el-select>
            <el-select v-model="monitorQuery.metricCode" placeholder="选择指标" style="width: 180px" @change="loadMonitor">
              <el-option v-for="m in metrics" :key="m.code" :label="m.name" :value="m.code" />
            </el-select>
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
            <div class="chart-title">{{ currentMetricName }} 趋势（{{ currentMetricUnit }}）</div>
            <div ref="chartRef" class="chart" style="height: 300px"></div>
          </div>

          <el-table :data="records" v-loading="monitorLoading" border stripe>
            <el-table-column prop="deviceNo" label="设备编号" width="120" />
            <el-table-column label="栏舍" min-width="150">
              <template #default="{ row }">{{ barnName(row.barnId) }}</template>
            </el-table-column>
            <el-table-column prop="metricName" label="指标" width="110" />
            <el-table-column label="测量值" width="130">
              <template #default="{ row }">
                <span :style="{ color: row.warningFlag === 1 ? '#e45656' : '#2c3d33', fontWeight: 600 }">
                  {{ row.metricValue }} {{ row.unit }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="recordTime" label="采集时间" width="170" />
            <el-table-column label="状态" width="90">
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

        <!-- 异常告警 -->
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
            <el-table-column prop="metricName" label="指标" width="100" />
            <el-table-column prop="alertType" label="异常类型" width="100">
              <template #default="{ row }"><el-tag type="danger" effect="plain">{{ row.alertType }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="alertValue" label="异常值" width="120" />
            <el-table-column prop="thresholdDesc" label="阈值范围" width="150" />
            <el-table-column prop="alertTime" label="告警时间" width="170" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 'HANDLED' ? 'success' : 'warning'" effect="light">
                  {{ row.status === 'HANDLED' ? '已处理' : '待处理' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleRemark" label="处理说明" min-width="140" show-overflow-tooltip />
            <el-table-column label="操作" width="90" fixed="right">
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

        <!-- 阈值设置 -->
        <el-tab-pane label="阈值设置" name="threshold">
          <div class="toolbar">
            <span class="muted">按「品类 × 指标」配置阈值（barnId 为空表示品类默认），超限自动生成告警</span>
            <span class="spacer"></span>
            <el-button type="primary" :icon="Plus" @click="openThresholdCreate">新增阈值</el-button>
          </div>

          <el-table :data="thresholds" v-loading="thresholdLoading" border stripe>
            <el-table-column label="指标" min-width="130">
              <template #default="{ row }">{{ metricName(row.metricCode) }}</template>
            </el-table-column>
            <el-table-column label="适用栏舍" min-width="150">
              <template #default="{ row }">{{ row.barnId ? barnName(row.barnId) : '品类默认' }}</template>
            </el-table-column>
            <el-table-column label="阈值范围" min-width="170">
              <template #default="{ row }">{{ rangeText(row.minValue, row.maxValue) }} {{ metricUnit(row.metricCode) }}</template>
            </el-table-column>
            <el-table-column label="启用" width="90">
              <template #default="{ row }">
                <el-tag :type="row.enabled === 1 ? 'success' : 'info'" effect="light">
                  {{ row.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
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
        :title="`${handleRow.metricName} ${handleRow.alertType}：${handleRow.alertValue}（阈值 ${handleRow.thresholdDesc}）`"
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
        <el-form-item label="指标" required>
          <el-select v-model="thresholdForm.metricCode" :disabled="!!thresholdForm.id" placeholder="请选择指标" style="width: 100%">
            <el-option v-for="m in metrics" :key="m.code" :label="`${m.name}（${m.unit}）`" :value="m.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用栏舍">
          <el-select v-model="thresholdForm.barnId" placeholder="不选则为品类默认" clearable style="width: 100%">
            <el-option v-for="b in categoryBarns" :key="b.id" :label="`${b.barnNo} ${b.name}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="下限 / 上限">
          <el-input-number v-model="thresholdForm.minValue" :precision="3" style="width: 45%" />
          <span style="margin: 0 8px">~</span>
          <el-input-number v-model="thresholdForm.maxValue" :precision="3" style="width: 45%" />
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
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Odometer, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  handleIotAlert,
  iotDeviceList,
  iotMetricList,
  iotTrend,
  listBarn,
  listIotThreshold,
  pageIotAlert,
  pageIotRecord,
  saveIotThreshold,
  simulateIot
} from '../../api'

const category = ref('LIVESTOCK')
const activeTab = ref('monitor')
const barns = ref([])
const metrics = ref([])
const devices = ref([])
const saving = ref(false)

const monitorQuery = reactive({ current: 1, size: 10, deviceNo: '', metricCode: '' })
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
const thresholdForm = reactive({ id: null, category: 'LIVESTOCK', metricCode: '', barnId: null, minValue: null, maxValue: null, enabled: 1 })

const categoryBarns = computed(() => barns.value.filter((b) => b.category === category.value))
const currentMetricName = computed(() => metricName(monitorQuery.metricCode) || '指标')
const currentMetricUnit = computed(() => metricUnit(monitorQuery.metricCode))

const barnName = (id) => {
  const barn = barns.value.find((b) => b.id === id)
  return barn ? `${barn.barnNo} ${barn.name}` : '-'
}
const metricName = (code) => {
  const m = metrics.value.find((x) => x.code === code)
  return m ? m.name : code
}
const metricUnit = (code) => {
  const m = metrics.value.find((x) => x.code === code)
  return m ? m.unit : ''
}
const rangeText = (min, max) => `${min ?? '-'} ~ ${max ?? '-'}`

const loadCategoryData = async () => {
  const [m, d] = await Promise.all([
    iotMetricList(category.value),
    iotDeviceList({ category: category.value })
  ])
  metrics.value = m
  devices.value = d
  if (!monitorQuery.metricCode && metrics.value.length) {
    monitorQuery.metricCode = metrics.value[0].code
  }
  if (!metrics.value.find((x) => x.code === monitorQuery.metricCode)) {
    monitorQuery.metricCode = metrics.value[0]?.code || ''
  }
}

const loadChart = async () => {
  if (!monitorQuery.metricCode) return
  const data = await iotTrend({
    category: category.value,
    deviceNo: monitorQuery.deviceNo || undefined,
    metricCode: monitorQuery.metricCode,
    hours: hours.value
  })
  await nextTick()
  if (!chart && chartRef.value) chart = echarts.init(chartRef.value)
  if (!chart) return
  const unit = currentMetricUnit.value
  chart.setOption(
    {
      color: ['#2f9e5f'],
      tooltip: { trigger: 'axis', valueFormatter: (v) => (v == null ? '-' : `${v} ${unit}`) },
      grid: { left: 55, right: 24, top: 30, bottom: 36 },
      xAxis: {
        type: 'category',
        data: data.map((i) => (i.recordTime || '').substring(11, 16)),
        axisLabel: { color: '#7c8c82' },
        axisLine: { lineStyle: { color: '#d5ded8' } }
      },
      yAxis: { type: 'value', name: unit, splitLine: { lineStyle: { color: '#eef2ef' } } },
      series: [
        {
          name: currentMetricName.value,
          type: 'line',
          smooth: true,
          symbolSize: 6,
          areaStyle: { opacity: 0.1 },
          markPoint: { data: data.filter((i) => i.warningFlag === 1).map((i) => ({ name: '异常', coord: [(i.recordTime || '').substring(11, 16), i.metricValue], value: '异常' })) },
          data: data.map((i) => i.metricValue)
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
      pageIotRecord({ ...monitorQuery, category: category.value }),
      loadChart()
    ])
    records.value = data.records
    monitorTotal.value = data.total
  } finally {
    monitorLoading.value = false
  }
}

const resetMonitor = () => {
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
    const data = await pageIotAlert({ ...alertQuery, category: category.value })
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
    await handleIotAlert(handleRow.value.id, { handleRemark: handleRemark.value })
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
    thresholds.value = await listIotThreshold({ category: category.value })
  } finally {
    thresholdLoading.value = false
  }
}

const openThresholdCreate = () => {
  Object.assign(thresholdForm, {
    id: null,
    category: category.value,
    metricCode: metrics.value[0]?.code || '',
    barnId: null,
    minValue: null,
    maxValue: null,
    enabled: 1
  })
  thresholdVisible.value = true
}

const openThresholdEdit = (row) => {
  Object.assign(thresholdForm, row)
  thresholdVisible.value = true
}

const submitThreshold = async () => {
  if (!thresholdForm.metricCode) {
    ElMessage.warning('请选择指标')
    return
  }
  saving.value = true
  try {
    await saveIotThreshold({ ...thresholdForm })
    ElMessage.success('保存成功')
    thresholdVisible.value = false
    loadThresholds()
  } finally {
    saving.value = false
  }
}

const simulate = async () => {
  try {
    await ElMessageBox.confirm(`将为「${category.value}」品类模拟设备上报 12 条数据（含少量超阈值），是否继续？`, '模拟上报', { type: 'info' })
  } catch {
    return
  }
  const deviceNo = monitorQuery.deviceNo || devices.value[0]?.deviceNo
  await simulateIot({ deviceNo, category: category.value, count: 12 })
  ElMessage.success('模拟上报完成')
  loadMonitor()
  loadAlerts()
}

const onCategoryChange = async () => {
  monitorQuery.current = 1
  alertQuery.current = 1
  await loadCategoryData()
  refreshAll()
}

const onTabChange = (name) => {
  if (name === 'monitor') loadMonitor()
  else if (name === 'alert') loadAlerts()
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
  await loadCategoryData()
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
