<template>
  <div class="page">
    <h3 class="page__title">告警日志记录</h3>
    <p class="page__desc">记录每次判定的告警明细，可按时间与等级筛选，支持导出为 CSV 归档。</p>

    <div class="toolbar">
      <el-date-picker
        v-model="range"
        type="datetimerange"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        value-format="YYYY-MM-DD HH:mm:ss"
        style="width: 340px"
      />
      <el-select v-model="level" placeholder="全部等级" clearable style="width: 140px">
        <el-option v-for="name in levelOptions" :key="name" :label="name" :value="name" />
      </el-select>
      <el-select v-model="barn" placeholder="全部栏舍" clearable style="width: 140px">
        <el-option v-for="name in barnOptions" :key="name" :label="name" :value="name" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="search">查询</el-button>
      <el-button @click="exportCsv">导出 CSV</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small">
      <el-table-column prop="alarmNo" label="告警编号" width="170" />
      <el-table-column prop="time" label="告警时间" width="180" />
      <el-table-column prop="barn" label="栏舍" width="110" />
      <el-table-column prop="metric" label="指标" width="100" />
      <el-table-column prop="value" label="实测值" width="120" />
      <el-table-column prop="threshold" label="阈值条件" width="130" />
      <el-table-column label="等级" width="100">
        <template #default="{ row }">
          <el-tag :type="levelType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small" effect="plain">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handle(row)">标记已处理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="footer">
      <span class="page__desc" style="margin: 0">共 {{ total }} 条，已按告警时间倒序</span>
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
import { fetchAlarmLogs } from '../api/alert'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref(null)
const level = ref('')
const barn = ref('')
const page = ref(1)
const pageSize = 10
const levelOptions = ['一般', '较重', '严重', '紧急']
const barnOptions = ['1号栏舍', '2号栏舍', '3号栏舍', '4号栏舍']

function levelType(value) {
  if (value === '紧急' || value === '严重') return 'danger'
  if (value === '较重') return 'warning'
  return 'info'
}

function statusType(value) {
  if (value === '已闭环' || value === '已恢复') return 'success'
  if (value === '未处理') return 'danger'
  return 'warning'
}

async function search() {
  loading.value = true
  try {
    const data = await fetchAlarmLogs({ range: range.value, level: level.value, barn: barn.value })
    total.value = data.total
    rows.value = data.rows.slice((page.value - 1) * pageSize, page.value * pageSize)
  } finally {
    loading.value = false
  }
}

function handle(row) {
  row.status = '已处理'
  ElMessage.success(`告警 ${row.alarmNo} 已标记为已处理`)
}

function exportCsv() {
  if (!rows.value.length) {
    ElMessage.warning('当前没有可导出的数据')
    return
  }
  const header = '告警编号,告警时间,栏舍,指标,实测值,阈值,等级,状态'
  const body = rows.value
    .map((row) => [row.alarmNo, row.time, row.barn, row.metric, row.value, row.threshold, row.level, row.status].join(','))
    .join('\n')
  const blob = new Blob([`\ufeff${header}\n${body}`], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `alarm-log-${Date.now()}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
  ElMessage.success('已导出当前页告警日志')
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
