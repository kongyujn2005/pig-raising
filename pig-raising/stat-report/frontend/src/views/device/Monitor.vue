<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">设备监控（每 5 秒刷新，数据来自采集模拟器）</h3>
      <div class="page-toolbar">
        <el-tag type="success">运行中 {{ counts.RUNNING || 0 }}</el-tag>
        <el-tag type="info">待机 {{ counts.IDLE || 0 }}</el-tag>
        <el-tag type="danger">故障 {{ counts.FAULT || 0 }}</el-tag>
        <el-tag type="warning">离线 {{ counts.OFFLINE || 0 }}</el-tag>
        <div style="flex: 1" />
        <el-button :icon="Refresh" @click="load">立即刷新</el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading" @row-click="openHistory" style="cursor: pointer">
        <el-table-column prop="deviceCode" label="设备编码" width="110" />
        <el-table-column prop="deviceName" label="设备名称" min-width="140" />
        <el-table-column prop="devType" label="类型" width="110" />
        <el-table-column prop="lineName" label="产线" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status, true)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="温度(℃)" width="110">
          <template #default="{ row }">
            <span :style="{ color: Number(row.temperature) > 80 ? '#f5222d' : '#303133' }">
              {{ fmtNumber(row.temperature, 1) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="转速(rpm)" width="120">
          <template #default="{ row }">{{ fmtNumber(row.speed, 0) }}</template>
        </el-table-column>
        <el-table-column label="采集产量" width="100">
          <template #default="{ row }">{{ row.outputCount ?? '-' }}</template>
        </el-table-column>
        <el-table-column prop="collectTime" label="采集时间" width="170" />
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="openHistory(row)">曲线</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="`设备采集曲线 - ${currentName}`" width="760px">
      <div ref="chartRef" style="height: 340px" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { deviceApi } from '../../api'
import { fmtNumber, statusText, statusType } from '../../utils/format'
import { useChart } from '../../utils/useChart'

const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const currentName = ref('')
const chartRef = ref(null)
const chart = useChart(chartRef)
let timer = null

const counts = computed(() => {
  const result = {}
  rows.value.forEach((row) => {
    result[row.status] = (result[row.status] || 0) + 1
  })
  return result
})

async function load () {
  loading.value = true
  try {
    const res = await deviceApi.latest()
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function openHistory (row) {
  currentName.value = row.deviceName
  dialog.value = true
  const res = await deviceApi.history({ deviceId: row.deviceId, limit: 40 })
  const list = res.data || []
  await nextTick()
  chart.render({
    color: ['#f5222d', '#1f6feb'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['温度(℃)', '转速(rpm)'] },
    grid: { left: 50, right: 50, top: 40, bottom: 40 },
    xAxis: {
      type: 'category',
      data: list.map((item) => String(item.collectTime).slice(11, 19))
    },
    yAxis: [
      { type: 'value', name: '温度' },
      { type: 'value', name: '转速' }
    ],
    series: [
      { name: '温度(℃)', type: 'line', smooth: true, data: list.map((item) => item.temperature) },
      { name: '转速(rpm)', type: 'line', smooth: true, yAxisIndex: 1, data: list.map((item) => item.speed) }
    ]
  })
}

onMounted(() => {
  load()
  timer = setInterval(load, 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  chart.dispose()
})
</script>
