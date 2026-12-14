<template>
  <div class="page">
    <h3 class="page__title">环境数据采集</h3>
    <p class="page__desc">按采集任务定时拉取各传感器数据，记录任务运行状态与累计采集量。</p>

    <div class="toolbar">
      <el-button type="primary" @click="collectNow">立即采集一次</el-button>
      <el-button :loading="loading" @click="load">刷新任务</el-button>
      <el-tag type="info" effect="plain">本次采集入库：{{ lastCollected }} 条</el-tag>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="name" label="任务名称" min-width="170" />
      <el-table-column prop="sensorCode" label="传感器" width="120" />
      <el-table-column prop="cron" label="采集周期" width="150" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === '运行中' ? 'success' : 'info'" effect="plain">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastRun" label="最近执行时间" width="170" />
      <el-table-column prop="rows" label="累计采集条数" width="130" align="right" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="toggle(row)">{{ row.status === '运行中' ? '暂停' : '启动' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchCollectTasks } from '../api/env'

const rows = ref([])
const loading = ref(false)
const lastCollected = ref(0)

async function load() {
  loading.value = true
  try {
    rows.value = await fetchCollectTasks()
  } finally {
    loading.value = false
  }
}

function collectNow() {
  const running = rows.value.filter((row) => row.status === '运行中')
  if (!running.length) {
    ElMessage.warning('当前没有运行中的采集任务')
    return
  }
  const count = running.length * 12
  running.forEach((row) => {
    row.lastRun = new Date().toLocaleString('zh-CN', { hour12: false })
    row.rows += 12
  })
  lastCollected.value = count
  ElMessage.success(`已触发 ${running.length} 个任务，入库 ${count} 条数据`)
}

function toggle(row) {
  row.status = row.status === '运行中' ? '已暂停' : '运行中'
  ElMessage.info(`${row.name}：${row.status}`)
}

onMounted(load)
</script>
