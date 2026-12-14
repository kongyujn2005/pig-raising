<template>
  <div class="page">
    <h3 class="page__title">系统备份与恢复</h3>
    <p class="page__desc">每日 02:00 自动全量备份一次，也可手动立即备份；恢复会用所选备份覆盖当前数据，请谨慎操作。</p>

    <div class="toolbar">
      <el-button type="primary" :loading="creating" @click="backupNow">立即备份</el-button>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-tag type="info" effect="plain">备份文件存放于备份服务器 /data/backup/system_base/</el-tag>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="fileName" label="备份文件名" min-width="270" show-overflow-tooltip />
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.backupType === '自动' ? 'info' : 'warning'" size="small" effect="plain">{{ row.backupType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="最近恢复" width="180">
        <template #default="{ row }">{{ row.restoredAt || '—' }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
      <el-table-column label="操作" width="210" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="row.status !== '成功'" @click="restore(row)">恢复</el-button>
          <el-button link type="success" @click="download(row)">下载</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <p class="page__desc" style="margin: 12px 0 0">共 {{ rows.length }} 份备份，建议保留最近 7 份自动备份与重要变更前的手动备份。</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createBackup, deleteBackup, fetchBackups, restoreBackup } from '../api/system'

const rows = ref([])
const loading = ref(false)
const creating = ref(false)

function formatSize(bytes) {
  if (!bytes) return '—'
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

function statusType(value) {
  if (value === '成功') return 'success'
  if (value === '进行中') return 'warning'
  return 'danger'
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchBackups()
  } finally {
    loading.value = false
  }
}

async function backupNow() {
  creating.value = true
  try {
    const data = await createBackup()
    ElMessage.success(`备份完成：${data.fileName}（${formatSize(data.fileSize)}）`)
    await load()
  } finally {
    creating.value = false
  }
}

async function restore(row) {
  await ElMessageBox.confirm(
    `确认使用 ${row.fileName} 恢复系统数据？当前数据将被该备份覆盖。`,
    '恢复备份',
    { type: 'warning' }
  )
  await restoreBackup(row.id)
  ElMessage.success(`已使用 ${row.fileName} 完成恢复`)
  await load()
}

function download(row) {
  const sql = `-- system_base 备份文件（演示内容）\n-- 文件：${row.fileName}\n-- 创建时间：${row.createdAt}\n`
  const blob = new Blob([sql], { type: 'text/plain;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = row.fileName.replace(/\.sql$/, '.txt')
  link.click()
  URL.revokeObjectURL(link.href)
  ElMessage.success(`已下载 ${row.fileName}`)
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除备份 ${row.fileName}？删除后不可恢复。`, '删除备份', { type: 'warning' })
  await deleteBackup(row.id)
  ElMessage.success('备份已删除')
  await load()
}

onMounted(load)
</script>
