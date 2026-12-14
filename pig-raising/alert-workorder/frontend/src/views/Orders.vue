<template>
  <div class="page">
    <div class="status-strip">
      <div v-for="item in statusTabs" :key="item.value"
           class="status-chip" :class="{ active: query.status === item.value }"
           @click="switchStatus(item.value)">
        <span class="chip-name">{{ item.label }}</span>
        <span class="chip-count">{{ item.count }}</span>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>预警工单</span>
        <span class="sub">告警自动建单 · 分派流转 · 验收闭环</span>
      </div>

      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="工单编号 / 标题 / 处置人" clearable style="width: 240px"
                  @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.level" placeholder="全部等级" clearable style="width: 120px" @change="load(1)">
          <el-option v-for="(name, level) in levelNames" :key="level" :label="name" :value="Number(level)" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="orderNo" label="工单编号" min-width="190" />
        <el-table-column prop="title" label="工单标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="等级" width="84">
          <template #default="{ row }">
            <span class="level-tag" :class="levelClass(row.level)">{{ levelNames[row.level] }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="light" :type="orderStatusType(row.status)">
              {{ orderStatusNames[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处置人" width="110">
          <template #default="{ row }">
            <span v-if="row.handlerName">{{ row.handlerName }}</span>
            <span v-else class="muted">未分派</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="处置时限" width="175">
          <template #default="{ row }">
            <span :class="{ overdue: isOverdue(row) }">{{ formatTime(row.deadline) }}</span>
            <el-tag v-if="isOverdue(row)" size="small" type="danger" effect="plain" style="margin-left: 6px">超时</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDetail(row.id)">处置详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       :page-size="query.size" :current-page="query.page" @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="detailVisible" size="660px" :title="detail.order ? detail.order.orderNo : '工单详情'">
      <template v-if="detail.order">
        <div class="order-head">
          <div>
            <div class="order-title">{{ detail.order.title }}</div>
            <div class="muted">{{ detail.order.orderNo }} · 创建人 {{ detail.order.creatorName }}</div>
          </div>
          <div class="order-head-right">
            <span class="level-tag" :class="levelClass(detail.order.level)">{{ levelNames[detail.order.level] }}</span>
            <el-tag size="small" effect="light" :type="orderStatusType(detail.order.status)">
              {{ orderStatusNames[detail.order.status] }}
            </el-tag>
          </div>
        </div>

        <el-steps :active="detail.order.status" finish-status="success" align-center class="order-steps">
          <el-step title="待分派" />
          <el-step title="处理中" />
          <el-step title="待验收" />
          <el-step title="已关闭" />
        </el-steps>

        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="告警编号">{{ detail.order.alarmNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处置人">{{ detail.order.handlerName || '未分派' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTime(detail.order.createTime, true) }}</el-descriptions-item>
          <el-descriptions-item label="处置时限">{{ formatTime(detail.order.deadline, true) }}</el-descriptions-item>
          <el-descriptions-item label="分派时间">{{ formatTime(detail.order.assignTime, true) }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ formatTime(detail.order.finishTime, true) }}</el-descriptions-item>
          <el-descriptions-item label="工单内容" :span="2">{{ detail.order.content || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处置结果" :span="2">{{ detail.order.handleResult || '-' }}</el-descriptions-item>
          <el-descriptions-item label="验收意见" :span="2">{{ detail.order.acceptRemark || '-' }}</el-descriptions-item>
          <el-descriptions-item label="满意度评分" :span="2">
            <el-rate v-if="detail.order.evaluateScore" :model-value="detail.order.evaluateScore" disabled size="small" />
            <span v-else class="muted">未评价</span>
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="detail.alarm" class="alarm-box">
          <div class="alarm-title">
            <el-icon><Warning /></el-icon>
            关联告警
          </div>
          <div class="alarm-text">
            {{ detail.alarm.barnName }} · {{ detail.alarm.metricName }}
            实测 {{ formatNumber(detail.alarm.actualValue, 2) }}，正常范围
            {{ formatNumber(detail.alarm.warnMin) }} ~ {{ formatNumber(detail.alarm.warnMax) }}，
            超限 {{ formatNumber(detail.alarm.deviationRatio, 2) }}%
          </div>
        </div>

        <div class="sub-title">处置流转记录</div>
        <el-timeline class="flow-timeline">
          <el-timeline-item v-for="flow in detail.flows" :key="flow.id"
                            :timestamp="formatTime(flow.createTime, true)"
                            :color="flow.action === '验收驳回' ? '#d63b3b' : '#2f9e6e'">
            <div class="flow-title">{{ flow.action }}</div>
            <div class="flow-meta">
              <span class="flow-operator">{{ flow.operator }}</span>
              <span v-if="flow.remark"> · {{ flow.remark }}</span>
            </div>
          </el-timeline-item>
        </el-timeline>

        <div class="drawer-actions">
          <el-button v-if="detail.order.status === 0" type="primary" @click="openAssign">分派工单</el-button>
          <el-button v-if="detail.order.status === 1" @click="openAssign">重新分派</el-button>
          <el-button v-if="detail.order.status === 1" type="primary" @click="openHandle">提交处置结果</el-button>
          <el-button v-if="detail.order.status === 2" type="primary" @click="openAccept">验收工单</el-button>
          <el-button v-if="detail.order.status === 3" disabled>工单已闭环</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="assignVisible" title="分派工单" width="460px">
      <el-form label-width="90px">
        <el-form-item label="处置人员">
          <el-select v-model="assignForm.handlerId" placeholder="请选择处置人员" style="width: 100%">
            <el-option v-for="staff in staffList" :key="staff.id"
                       :label="`${staff.staffName} · ${staff.role}`" :value="staff.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分派备注">
          <el-input v-model="assignForm.remark" type="textarea" :rows="3" placeholder="可填写处置要求或注意事项" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAssign">确认分派</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handleVisible" title="提交处置结果" width="500px">
      <el-form label-width="90px">
        <el-form-item label="处置结果" required>
          <el-input v-model="handleForm.result" type="textarea" :rows="4"
                    placeholder="请描述现场处置措施与复测结果，如：已开启通风设备，复测氨气 12ppm" />
        </el-form-item>
        <el-form-item label="处置人">
          <el-input v-model="handleForm.operator" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitHandle">提交验收</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="acceptVisible" title="工单验收" width="500px">
      <el-form label-width="90px">
        <el-form-item label="验收结果">
          <el-radio-group v-model="acceptForm.pass">
            <el-radio-button :value="true">验收通过</el-radio-button>
            <el-radio-button :value="false">驳回重处</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="acceptForm.pass" label="满意度">
          <el-rate v-model="acceptForm.score" />
        </el-form-item>
        <el-form-item label="验收意见">
          <el-input v-model="acceptForm.remark" type="textarea" :rows="3"
                    :placeholder="acceptForm.pass ? '可填写验收结论' : '请填写驳回原因'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="acceptVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAccept">
          {{ acceptForm.pass ? '通过并关闭' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  acceptOrder,
  assignOrder,
  getOrderDetail,
  getOrders,
  getStaff,
  handleOrder
} from '../api'
import {
  formatNumber,
  formatTime,
  levelClass,
  levelNames,
  orderStatusNames,
  orderStatusType
} from '../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const staffList = ref([])
const query = reactive({ page: 1, size: 10, status: null, level: null, keyword: '' })
const statusTabs = reactive([
  { value: null, label: '全部工单', count: 0 },
  { value: 0, label: '待分派', count: 0 },
  { value: 1, label: '处理中', count: 0 },
  { value: 2, label: '待验收', count: 0 },
  { value: 3, label: '已关闭', count: 0 }
])

const detailVisible = ref(false)
const detail = reactive({ order: null, flows: [], alarm: null })

const assignVisible = ref(false)
const assignForm = reactive({ handlerId: null, remark: '' })
const handleVisible = ref(false)
const handleForm = reactive({ result: '', operator: '李慧娜' })
const acceptVisible = ref(false)
const acceptForm = reactive({ pass: true, remark: '', score: 5 })
const submitting = ref(false)

const isOverdue = (row) => {
  if (row.status === 3 || !row.deadline) return false
  return new Date(String(row.deadline).replace(' ', 'T')) < new Date()
}

const load = async (page) => {
  if (page) query.page = page
  loading.value = true
  try {
    const data = await getOrders({ ...query })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const loadCounts = async () => {
  const results = await Promise.all(
    statusTabs.map((tab) => getOrders({ page: 1, size: 1, status: tab.value }))
  )
  statusTabs.forEach((tab, index) => {
    tab.count = results[index]?.total || 0
  })
}

const switchStatus = (value) => {
  query.status = value
  load(1)
}

const reset = () => {
  query.status = null
  query.level = null
  query.keyword = ''
  load(1)
}

const openDetail = async (id) => {
  const data = await getOrderDetail(id)
  detail.order = data.order
  detail.flows = data.flows || []
  detail.alarm = data.alarm
  detailVisible.value = true
}

const openAssign = () => {
  assignForm.handlerId = detail.order.handlerId
  assignForm.remark = ''
  assignVisible.value = true
}

const submitAssign = async () => {
  if (!assignForm.handlerId) {
    ElMessage.warning('请选择处置人员')
    return
  }
  submitting.value = true
  try {
    await assignOrder(detail.order.id, { ...assignForm, operator: '尹俊皓' })
    ElMessage.success('工单已分派')
    assignVisible.value = false
    await refresh()
  } finally {
    submitting.value = false
  }
}

const openHandle = () => {
  handleForm.result = ''
  handleForm.operator = detail.order.handlerName || '李慧娜'
  handleVisible.value = true
}

const submitHandle = async () => {
  if (!handleForm.result.trim()) {
    ElMessage.warning('请填写处置结果')
    return
  }
  submitting.value = true
  try {
    await handleOrder(detail.order.id, { ...handleForm })
    ElMessage.success('已提交，等待验收')
    handleVisible.value = false
    await refresh()
  } finally {
    submitting.value = false
  }
}

const openAccept = () => {
  acceptForm.pass = true
  acceptForm.remark = ''
  acceptForm.score = 5
  acceptVisible.value = true
}

const submitAccept = async () => {
  submitting.value = true
  try {
    await acceptOrder(detail.order.id, { ...acceptForm, operator: '尹俊皓' })
    ElMessage.success(acceptForm.pass ? '验收通过，工单已闭环' : '已驳回，工单退回处理中')
    acceptVisible.value = false
    await refresh()
  } finally {
    submitting.value = false
  }
}

const refresh = async () => {
  await openDetail(detail.order.id)
  await load(query.page)
  await loadCounts()
}

onMounted(async () => {
  staffList.value = (await getStaff()) || []
  await load(1)
  await loadCounts()
})
</script>

<style scoped>
.status-strip {
  display: flex;
  gap: 12px;
}

.status-chip {
  flex: 1;
  background: #fff;
  border-radius: 10px;
  padding: 14px 18px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  cursor: pointer;
  border: 1px solid transparent;
  box-shadow: 0 2px 10px rgba(31, 56, 47, 0.05);
  transition: all 0.2s;
}

.status-chip:hover {
  border-color: #bfe4d3;
}

.status-chip.active {
  border-color: #2f9e6e;
  background: #f2fbf7;
}

.chip-name {
  font-size: 13px;
  color: #5b6b7a;
}

.chip-count {
  font-size: 20px;
  font-weight: 700;
  color: #1f382f;
}

.overdue {
  color: #d63b3b;
  font-weight: 600;
}

.order-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 18px;
}

.order-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f382f;
  margin-bottom: 5px;
}

.order-head-right {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-shrink: 0;
}

.order-steps {
  margin-bottom: 18px;
}

.alarm-box {
  margin-top: 16px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #fdf6ec;
}

.alarm-title {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  font-weight: 600;
  color: #b9770e;
  margin-bottom: 6px;
}

.alarm-text {
  font-size: 12.5px;
  color: #7a6446;
  line-height: 1.6;
}

.sub-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f382f;
  margin: 22px 0 14px;
}

.flow-title {
  font-size: 13px;
  font-weight: 600;
  color: #29323c;
}

.flow-meta {
  font-size: 12px;
  color: #7d8b96;
  margin-top: 3px;
}

.flow-operator {
  color: #2f9e6e;
}

.drawer-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  padding-top: 18px;
  border-top: 1px solid #eef2f4;
  margin-top: 8px;
}
</style>
