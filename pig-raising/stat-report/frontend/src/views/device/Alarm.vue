<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">设备异常报警</h3>
      <div class="page-toolbar">
        <el-select v-model="query.handled" placeholder="处理状态" clearable style="width: 150px" @change="search">
          <el-option label="未处理" :value="0" />
          <el-option label="已处理" :value="1" />
        </el-select>
        <el-select v-model="query.alarmLevel" placeholder="报警等级" clearable style="width: 140px" @change="search">
          <el-option label="高" value="HIGH" />
          <el-option label="中" value="MEDIUM" />
          <el-option label="低" value="LOW" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="alarmTime" label="报警时间" width="170" />
        <el-table-column label="设备" min-width="160">
          <template #default="{ row }">{{ dictStore.name('device', row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="alarmCode" label="报警代码" width="150" />
        <el-table-column prop="message" label="报警内容" min-width="260" show-overflow-tooltip />
        <el-table-column label="等级" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.alarmLevel)">{{ statusText(row.alarmLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.handled === 1 ? 'success' : 'danger'">
              {{ row.handled === 1 ? '已处理' : '未处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handler" label="处理人" width="110" />
        <el-table-column prop="handleTime" label="处理时间" width="170" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.handled !== 1"
              link
              type="primary"
              size="small"
              @click="handle(row)"
            >
              处理
            </el-button>
            <span v-else class="text-muted">已完成</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 14px; justify-content: flex-end"
        @size-change="load"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { deviceApi } from '../../api'
import { useDictStore } from '../../store/dict'
import { statusText, statusType } from '../../utils/format'

const dictStore = useDictStore()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, handled: '', alarmLevel: '' })

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.handled !== '' && query.handled !== null) params.handled = query.handled
    if (query.alarmLevel) params.alarmLevel = query.alarmLevel
    const res = await deviceApi.alarmPage(params)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function search () {
  query.page = 1
  load()
}

function reset () {
  query.handled = ''
  query.alarmLevel = ''
  search()
}

async function handle (row) {
  const result = await ElMessageBox.prompt('请输入处理说明（可留空）', '处理报警', {
    inputPlaceholder: '例如：已更换模具并复测',
    confirmButtonText: '确认处理',
    cancelButtonText: '取消'
  }).catch(() => null)
  if (!result) return
  await deviceApi.handleAlarm(row.id, { remark: result.value || '' })
  ElMessage.success('报警已处理')
  load()
}

onMounted(load)
</script>
