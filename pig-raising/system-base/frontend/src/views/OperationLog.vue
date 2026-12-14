<template>
  <div class="page">
    <h3 class="page__title">操作日志审计</h3>
    <p class="page__desc">记录人员对平台的关键操作，可按时间范围、操作人与操作类型筛选，并导出留档。</p>

    <div class="toolbar">
      <el-date-picker
        v-model="range"
        type="datetimerange"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        value-format="YYYY-MM-DD HH:mm:ss"
        style="width: 340px"
      />
      <el-input v-model="operator" placeholder="操作人" clearable style="width: 140px" />
      <el-select v-model="actionType" placeholder="全部操作类型" clearable style="width: 150px">
        <el-option v-for="name in actionOptions" :key="name" :label="name" :value="name" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="search">查询</el-button>
      <el-button @click="exportCsv">导出 CSV</el-button>
    </div>

    <el-table v-loading="loading" :data="pageRows" border stripe size="small">
      <el-table-column prop="createdAt" label="操作时间" width="180" />
      <el-table-column prop="operator" label="操作人" width="110" />
      <el-table-column prop="module" label="模块" width="150" />
      <el-table-column label="操作类型" width="110">
        <template #default="{ row }">
          <el-tag :type="actionTypeOf(row.actionType)" size="small" effect="plain">{{ row.actionType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" width="130" />
      <el-table-column label="耗时" width="100">
        <template #default="{ row }">{{ row.costMs }} ms</template>
      </el-table-column>
      <el-table-column label="结果" width="90">
        <template #default="{ row }">
          <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small">{{ row.result }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="footer">
      <span class="page__desc" style="margin: 0">共 {{ total }} 条，已按操作时间倒序</span>
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
      />
    </div>

    <el-drawer v-model="detailVisible" title="操作日志详情" size="420px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="操作时间">{{ detail.createdAt }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ detail.operator }}</el-descriptions-item>
        <el-descriptions-item label="模块">{{ detail.module }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">{{ detail.actionType }}</el-descriptions-item>
        <el-descriptions-item label="来源 IP">{{ detail.ip }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detail.costMs }} ms</el-descriptions-item>
        <el-descriptions-item label="结果">
          <el-tag :type="detail.result === '成功' ? 'success' : 'danger'" size="small">{{ detail.result }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="详细内容">{{ detail.detail }}</el-descriptions-item>
      </el-descriptions>
      <p class="page__desc" style="margin-top: 16px">
        日志由后端统一拦截写入，仅供查询与导出，审计期内不允许修改。
      </p>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchLogs } from '../api/system'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref(null)
const operator = ref('')
const actionType = ref('')
const page = ref(1)
const pageSize = 10
const detailVisible = ref(false)
const detail = ref({})
const actionOptions = ['新增', '修改', '删除', '查询', '登录', '备份', '导出', '停用']

const pageRows = computed(() => rows.value.slice((page.value - 1) * pageSize, page.value * pageSize))

function actionTypeOf(value) {
  if (value === '删除' || value === '停用') return 'danger'
  if (value === '修改' || value === '备份') return 'warning'
  if (value === '新增') return 'success'
  return 'info'
}

async function search() {
  loading.value = true
  try {
    const data = await fetchLogs({ range: range.value, operator: operator.value, actionType: actionType.value })
    total.value = data.total
    rows.value = data.rows
    page.value = 1
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  detail.value = row
  detailVisible.value = true
}

function exportCsv() {
  if (!rows.value.length) {
    ElMessage.warning('当前没有可导出的数据')
    return
  }
  const header = '操作时间,操作人,模块,操作类型,IP,耗时(ms),结果,详细内容'
  const body = rows.value
    .map((row) => [row.createdAt, row.operator, row.module, row.actionType, row.ip, row.costMs, row.result, row.detail].join(','))
    .join('\n')
  const blob = new Blob([`\ufeff${header}\n${body}`], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `operation-log-${Date.now()}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
  ElMessage.success(`已导出 ${rows.value.length} 条操作日志`)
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
