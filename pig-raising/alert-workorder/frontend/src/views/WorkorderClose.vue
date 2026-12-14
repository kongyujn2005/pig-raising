<template>
  <div class="page">
    <h3 class="page__title">工单闭环处置</h3>
    <p class="page__desc">对处理中的工单填写处置措施与结果，确认后工单转为已闭环并归档。</p>

    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新工单</el-button>
      <el-tag type="warning" effect="plain">处理中 {{ processingCount }} 单</el-tag>
      <el-tag type="danger" effect="plain">已超期 {{ overdueCount }} 单</el-tag>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small">
      <el-table-column prop="orderNo" label="工单号" width="170" />
      <el-table-column prop="barn" label="栏舍" width="100" />
      <el-table-column prop="desc" label="问题描述" min-width="230" />
      <el-table-column label="告警等级" width="110">
        <template #default="{ row }">
          <el-tag :type="levelType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="handler" label="处理人" width="100" />
      <el-table-column prop="assignedAt" label="分派时间" width="170" />
      <el-table-column prop="deadline" label="完成时限" width="170" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === '已超期' ? 'danger' : 'warning'" size="small" effect="plain">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openClose(row)">处置</el-button>
        </template>
      </el-table-column>
    </el-table>

    <h4 class="sub-title" v-if="closed.length">本次已闭环（{{ closed.length }} 单）</h4>
    <el-table v-if="closed.length" :data="closed" border stripe size="small">
      <el-table-column prop="orderNo" label="工单号" width="170" />
      <el-table-column prop="barn" label="栏舍" width="100" />
      <el-table-column prop="handler" label="处理人" width="100" />
      <el-table-column prop="measure" label="处置措施" min-width="240" />
      <el-table-column prop="result" label="处置结果" width="150" />
      <el-table-column label="耗时" width="100" align="right">
        <template #default="{ row }">{{ row.hours }} 小时</template>
      </el-table-column>
      <el-table-column prop="closedAt" label="闭环时间" width="170" />
    </el-table>

    <el-dialog v-model="dialogVisible" title="工单处置" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="工单号">
          <span>{{ target ? target.orderNo : '—' }}</span>
        </el-form-item>
        <el-form-item label="处置措施">
          <el-input v-model="form.measure" type="textarea" :rows="3" placeholder="如 开启纵向通风 30 分钟并清理粪污" />
        </el-form-item>
        <el-form-item label="处置结果">
          <el-select v-model="form.result" style="width: 100%">
            <el-option label="指标已恢复正常" value="指标已恢复正常" />
            <el-option label="需持续观察" value="需持续观察" />
            <el-option label="已转设备维修" value="已转设备维修" />
          </el-select>
        </el-form-item>
        <el-form-item label="处置耗时">
          <el-input-number v-model="form.hours" :min="0.5" :step="0.5" :precision="1" />
          <span class="hint">单位：小时</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">闭环</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { closeWorkorder, fetchProcessingOrders } from '../api/alert'

const rows = ref([])
const closed = ref([])
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const target = ref(null)

const emptyForm = () => ({ measure: '', result: '指标已恢复正常', hours: 1 })
const form = ref(emptyForm())

const processingCount = computed(() => rows.value.length)
const overdueCount = computed(() => rows.value.filter((row) => row.status === '已超期').length)

function levelType(value) {
  if (value === '紧急' || value === '严重') return 'danger'
  if (value === '较重') return 'warning'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchProcessingOrders()
  } finally {
    loading.value = false
  }
}

function openClose(row) {
  target.value = row
  form.value = emptyForm()
  dialogVisible.value = true
}

async function submit() {
  if (!target.value) return
  if (!form.value.measure.trim()) {
    ElMessage.warning('处置措施不能为空')
    return
  }
  submitting.value = true
  try {
    const result = await closeWorkorder(target.value.orderNo, {
      measure: form.value.measure,
      result: form.value.result,
      hours: form.value.hours
    })
    closed.value.unshift({
      ...target.value,
      status: result.status,
      measure: form.value.measure,
      result: form.value.result,
      hours: form.value.hours,
      closedAt: result.closedAt
    })
    rows.value = rows.value.filter((item) => item.orderNo !== target.value.orderNo)
    dialogVisible.value = false
    ElMessage.success(`${result.orderNo} 已闭环（${form.value.result}，耗时 ${form.value.hours} 小时）`)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.hint {
  margin-left: 8px;
  font-size: 12px;
  color: #9ca3af;
}
</style>
