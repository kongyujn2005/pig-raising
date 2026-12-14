<template>
  <div class="page">
    <h3 class="page__title">工单分派流转</h3>
    <p class="page__desc">把待分派工单指派给处理人并设定完成时限，右侧记录该工单的流转过程。</p>

    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新待分派</el-button>
      <el-tag type="warning" effect="plain">待分派 {{ rows.length }} 单</el-tag>
      <span class="page__desc" style="margin: 0">点击表格行可查看该工单的流转记录</span>
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      border
      stripe
      size="small"
      highlight-current-row
      @current-change="pick"
    >
      <el-table-column prop="orderNo" label="工单号" width="170" />
      <el-table-column prop="barn" label="栏舍" width="100" />
      <el-table-column prop="sourceAlarm" label="来源告警" width="170" />
      <el-table-column prop="desc" label="问题描述" min-width="230" />
      <el-table-column label="告警等级" width="110">
        <template #default="{ row }">
          <el-tag :type="levelType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="优先级" width="100">
        <template #default="{ row }">
          <el-tag :type="priorityType(row.priority)" size="small" effect="plain">{{ row.priority }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="已等待" width="100" align="right">
        <template #default="{ row }">{{ row.waitMinutes }} 分钟</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170" />
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openAssign(row)">分派</el-button>
        </template>
      </el-table-column>
    </el-table>

    <h4 class="sub-title">
      流转记录
      <el-tag v-if="currentOrder" size="small" effect="plain" style="margin-left: 8px">{{ currentOrder }}</el-tag>
    </h4>
    <el-timeline v-if="flow.length" class="flow">
      <el-timeline-item v-for="(item, index) in flow" :key="index" :timestamp="item.time" :type="item.type" placement="top">
        <div class="flow__title">{{ item.title }}</div>
        <div class="flow__desc">{{ item.desc }}</div>
      </el-timeline-item>
    </el-timeline>
    <el-empty v-else description="点击上方工单行查看流转记录" :image-size="70" />

    <el-dialog v-model="dialogVisible" title="分派工单" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="工单号">
          <span>{{ target ? target.orderNo : '—' }}</span>
        </el-form-item>
        <el-form-item label="处理人">
          <el-select v-model="form.handler" placeholder="请选择处理人" style="width: 100%">
            <el-option
              v-for="item in handlers"
              :key="item.name"
              :label="`${item.name}（${item.role}，进行中 ${item.open} 单）`"
              :value="item.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="完成时限">
          <el-select v-model="form.limitHours" style="width: 100%">
            <el-option v-for="hour in limitOptions" :key="hour" :label="`${hour} 小时内完成`" :value="hour" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可填写现场注意事项" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确认分派</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { assignWorkorder, fetchDispatchOrders, fetchFlowRecords, fetchHandlers } from '../api/alert'

const rows = ref([])
const handlers = ref([])
const flow = ref([])
const currentOrder = ref('')
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const target = ref(null)
const limitOptions = [2, 4, 8, 24]

const emptyForm = () => ({ handler: '', limitHours: 4, remark: '' })
const form = ref(emptyForm())

function levelType(value) {
  if (value === '紧急' || value === '严重') return 'danger'
  if (value === '较重') return 'warning'
  return 'info'
}

function priorityType(value) {
  if (value === '紧急' || value === '高') return 'danger'
  if (value === '中') return 'warning'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchDispatchOrders()
    if (rows.value.length) {
      currentOrder.value = rows.value[0].orderNo
      await loadFlow(currentOrder.value)
    }
  } finally {
    loading.value = false
  }
}

async function loadFlow(orderNo) {
  flow.value = await fetchFlowRecords(orderNo)
}

async function pick(row) {
  if (!row) return
  currentOrder.value = row.orderNo
  await loadFlow(row.orderNo)
}

function openAssign(row) {
  target.value = row
  form.value = emptyForm()
  dialogVisible.value = true
}

async function submit() {
  if (!target.value) return
  if (!form.value.handler) {
    ElMessage.warning('请选择处理人')
    return
  }
  submitting.value = true
  try {
    const result = await assignWorkorder(target.value.orderNo, {
      handler: form.value.handler,
      limitHours: form.value.limitHours,
      remark: form.value.remark
    })
    currentOrder.value = target.value.orderNo
    await loadFlow(target.value.orderNo)
    rows.value = rows.value.filter((item) => item.orderNo !== target.value.orderNo)
    dialogVisible.value = false
    ElMessage.success(`${result.orderNo} 已分派给 ${result.handler}，限 ${result.limitHours} 小时内完成`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  handlers.value = await fetchHandlers()
  await load()
})
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.flow {
  padding: 4px 0 0 6px;
}

.flow__title {
  font-size: 13px;
  font-weight: 600;
}

.flow__desc {
  font-size: 12px;
  color: #6b7280;
}
</style>
