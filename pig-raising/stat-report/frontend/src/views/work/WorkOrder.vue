<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">生产工单</h3>
      <div class="page-toolbar">
        <el-input
          v-model="query.orderNo"
          placeholder="工单号"
          clearable
          style="width: 180px"
          @keyup.enter="search"
        />
        <el-select v-model="query.status" placeholder="工单状态" clearable style="width: 150px" @change="search">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
        <div style="flex: 1" />
        <el-button type="primary" :icon="Plus" @click="openCreate">由销售订单生成工单</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="orderNo" label="工单号" width="150" fixed />
        <el-table-column label="产品" min-width="130">
          <template #default="{ row }">{{ dictStore.name('material', row.materialId) }}</template>
        </el-table-column>
        <el-table-column label="车间" width="110">
          <template #default="{ row }">{{ dictStore.name('workshop', row.workshopId) || '-' }}</template>
        </el-table-column>
        <el-table-column label="报工/计划" width="110">
          <template #default="{ row }">{{ row.doneQty || 0 }} / {{ row.planQty }}</template>
        </el-table-column>
        <el-table-column label="良品 / 不良" width="110">
          <template #default="{ row }">
            <span style="color: #00b96b">{{ row.goodQty || 0 }}</span> /
            <span style="color: #f5222d">{{ row.badQty || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="进度" min-width="130">
          <template #default="{ row }">
            <el-progress :percentage="Math.min(percent(row.doneQty, row.planQty), 100)" :stroke-width="10" />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.priority === 1 ? 'danger' : row.priority === 2 ? 'warning' : 'info'">
              {{ row.priority === 1 ? '高' : row.priority === 2 ? '中' : '低' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planEnd" label="计划完工" width="160" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              link
              type="warning"
              size="small"
              @click="doRelease(row)"
            >
              下达
            </el-button>
            <el-button
              v-if="row.status === 'RELEASED'"
              link
              type="success"
              size="small"
              @click="doStart(row)"
            >
              开工
            </el-button>
            <el-button
              v-if="row.status === 'RUNNING' || row.status === 'COMPLETED'"
              link
              size="small"
              @click="doClose(row)"
            >
              关闭
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              link
              type="danger"
              size="small"
              @click="doRemove(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 14px; justify-content: flex-end"
        @size-change="load"
        @current-change="load"
      />
    </div>

    <el-drawer v-model="drawer" title="工单执行详情" size="62%">
      <template v-if="current">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="工单号">{{ current.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="产品">
            {{ dictStore.name('material', current.materialId) }}
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="statusType(current.status)">{{ statusText(current.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ current.planQty }}</el-descriptions-item>
          <el-descriptions-item label="报工数量">{{ current.doneQty || 0 }}</el-descriptions-item>
          <el-descriptions-item label="良品/不良">
            {{ current.goodQty || 0 }} / {{ current.badQty || 0 }}
          </el-descriptions-item>
          <el-descriptions-item label="计划开工">{{ current.planStart || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划完工">{{ current.planEnd || '-' }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ current.remark || '-' }}</el-descriptions-item>
        </el-descriptions>

        <h4 class="sub-title">工序任务</h4>
        <el-table :data="tasks" border size="small">
          <el-table-column prop="seqNo" label="顺序" width="70" />
          <el-table-column prop="processName" label="工序" min-width="110" />
          <el-table-column prop="deviceName" label="设备" min-width="110" />
          <el-table-column prop="operator" label="操作工" width="100" />
          <el-table-column label="完成/计划" width="110">
            <template #default="{ row }">{{ row.doneQty || 0 }} / {{ row.planQty }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="计划时间" min-width="180">
            <template #default="{ row }">
              {{ fmtDateTime(row.planStart) }} ~ {{ fmtDateTime(row.planEnd) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openAssign(row)">派工</el-button>
              <el-button
                link
                type="success"
                size="small"
                :disabled="row.status === 'DONE' || current.status === 'DRAFT'"
                @click="openReport(row)"
              >
                报工
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <h4 class="sub-title">报工记录</h4>
        <el-table :data="reports" border size="small">
          <el-table-column prop="reportTime" label="报工时间" width="170" />
          <el-table-column prop="reportQty" label="报工数" width="90" />
          <el-table-column prop="goodQty" label="良品" width="80" />
          <el-table-column prop="badQty" label="不良" width="80" />
          <el-table-column prop="operator" label="报工人" width="100" />
          <el-table-column prop="remark" label="备注" min-width="140" />
        </el-table>

        <h4 class="sub-title">检验记录</h4>
        <el-table :data="inspections" border size="small">
          <el-table-column prop="inspectNo" label="检验单号" width="160" />
          <el-table-column prop="processName" label="工序" width="110" />
          <el-table-column prop="batchNo" label="批次" width="150" />
          <el-table-column prop="inspectQty" label="检验数" width="90" />
          <el-table-column prop="qualifiedQty" label="合格" width="80" />
          <el-table-column prop="defectQty" label="不良" width="80" />
          <el-table-column label="结论" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="row.result === 'PASS' ? 'success' : 'danger'">
                {{ statusText(row.result) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="inspector" label="检验员" width="100" />
          <el-table-column prop="inspectTime" label="检验时间" width="170" />
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="createVisible" title="由销售订单生成生产工单" width="560px">
      <el-form label-width="120px">
        <el-form-item label="销售订单" required>
          <el-select v-model="selectedSalesOrder" filterable placeholder="请选择待生产的销售订单" style="width: 100%">
            <el-option
              v-for="item in salesOrders"
              :key="item.id"
              :value="item.id"
              :label="`${item.orderNo} · ${dictStore.name('material', item.materialId)} · ${item.qty} 台`"
            />
          </el-select>
        </el-form-item>
        <el-alert
          type="info"
          :closable="false"
          title="生成后工单为草稿状态，需要点击「下达」按产品工艺路线生成工序任务。"
        />
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doCreate">生成工单</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignVisible" title="工序派工" width="480px">
      <el-form label-width="100px">
        <el-form-item label="工序">
          {{ assignForm.processName }}
        </el-form-item>
        <el-form-item label="设备">
          <el-select v-model="assignForm.deviceId" filterable style="width: 100%">
            <el-option
              v-for="item in dictStore.devices"
              :key="item.id"
              :label="`${item.code} ${item.name}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="操作工">
          <el-input v-model="assignForm.operator" placeholder="请输入操作工姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAssign">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportVisible" title="工序报工" width="480px">
      <el-form label-width="100px">
        <el-form-item label="工序">{{ reportForm.processName }}</el-form-item>
        <el-form-item label="良品数">
          <el-input-number v-model="reportForm.goodQty" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="不良数">
          <el-input-number v-model="reportForm.badQty" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="reportForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReport">提交报工</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { crud, inspectionApi, workOrderApi } from '../../api'
import { useDictStore } from '../../store/dict'
import { fmtDateTime, percent, statusText, statusType } from '../../utils/format'

const dictStore = useDictStore()
const salesOrderApi = crud('/sales-order')

const statusOptions = [
  { label: '草稿', value: 'DRAFT' },
  { label: '已下达', value: 'RELEASED' },
  { label: '生产中', value: 'RUNNING' },
  { label: '已完工', value: 'COMPLETED' },
  { label: '已关闭', value: 'CLOSED' }
]

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive({ page: 1, size: 10, orderNo: '', status: '' })

const drawer = ref(false)
const current = ref(null)
const tasks = ref([])
const reports = ref([])
const inspections = ref([])

const createVisible = ref(false)
const salesOrders = ref([])
const selectedSalesOrder = ref(null)

const assignVisible = ref(false)
const assignForm = reactive({ taskId: null, processName: '', deviceId: null, operator: '' })

const reportVisible = ref(false)
const reportForm = reactive({ taskId: null, processName: '', goodQty: 0, badQty: 0, remark: '' })

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.orderNo) params.orderNo = query.orderNo
    if (query.status) params.status = query.status
    const res = await workOrderApi.page(params)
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
  query.orderNo = ''
  query.status = ''
  search()
}

async function openDetail (row) {
  current.value = row
  drawer.value = true
  const res = await workOrderApi.detail(row.id)
  current.value = res.data.order
  tasks.value = res.data.tasks || []
  reports.value = res.data.reports || []
  const insRes = await inspectionApi.byOrder(row.id)
  inspections.value = insRes.data || []
}

async function refreshDetail () {
  if (current.value) {
    await openDetail(current.value)
  }
  load()
}

async function doRelease (row) {
  await ElMessageBox.confirm(`确定下达工单 ${row.orderNo}？系统将按工艺路线生成工序任务。`, '工单下达', {
    type: 'warning'
  }).catch(() => Promise.reject())
  const res = await workOrderApi.release(row.id)
  ElMessage.success(res.msg || '已下达')
  load()
}

async function doStart (row) {
  await workOrderApi.start(row.id)
  ElMessage.success('工单已开工')
  load()
}

async function doClose (row) {
  await ElMessageBox.confirm(`确定关闭工单 ${row.orderNo}？`, '关闭工单', { type: 'warning' })
    .catch(() => Promise.reject())
  await workOrderApi.close(row.id)
  ElMessage.success('工单已关闭')
  load()
}

async function doRemove (row) {
  await ElMessageBox.confirm(`确定删除草稿工单 ${row.orderNo}？`, '删除工单', { type: 'warning' })
    .catch(() => Promise.reject())
  await workOrderApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
}

async function openCreate () {
  const res = await salesOrderApi.page({ page: 1, size: 100 })
  salesOrders.value = (res.data.records || []).filter((item) => item.status !== 'DONE')
  selectedSalesOrder.value = salesOrders.value.length ? salesOrders.value[0].id : null
  createVisible.value = true
}

async function doCreate () {
  if (!selectedSalesOrder.value) {
    ElMessage.warning('请选择销售订单')
    return
  }
  saving.value = true
  try {
    const res = await workOrderApi.fromSalesOrder(selectedSalesOrder.value)
    ElMessage.success('已生成工单 ' + res.data.orderNo)
    createVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openAssign (task) {
  assignForm.taskId = task.id
  assignForm.processName = task.processName
  assignForm.deviceId = task.deviceId
  assignForm.operator = task.operator || ''
  assignVisible.value = true
}

async function doAssign () {
  saving.value = true
  try {
    await workOrderApi.assign(assignForm.taskId, {
      deviceId: assignForm.deviceId,
      operator: assignForm.operator
    })
    ElMessage.success('派工成功')
    assignVisible.value = false
    await refreshDetail()
  } finally {
    saving.value = false
  }
}

function openReport (task) {
  reportForm.taskId = task.id
  reportForm.processName = task.processName
  reportForm.goodQty = 0
  reportForm.badQty = 0
  reportForm.remark = ''
  reportVisible.value = true
}

async function doReport () {
  if (!reportForm.goodQty && !reportForm.badQty) {
    ElMessage.warning('请填写报工数量')
    return
  }
  saving.value = true
  try {
    await workOrderApi.report(reportForm.taskId, {
      goodQty: reportForm.goodQty,
      badQty: reportForm.badQty,
      remark: reportForm.remark
    })
    ElMessage.success('报工成功')
    reportVisible.value = false
    await refreshDetail()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  color: #303133;
  border-left: 3px solid #1f6feb;
  padding-left: 8px;
}
</style>
