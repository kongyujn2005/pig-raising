<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">饲喂管理</h2>
        <p class="page-desc">饲喂计划制定与执行，支持人工录入及自动饲喂设备记录</p>
      </div>
      <el-button v-if="activeTab === 'plan'" type="primary" :icon="Plus" @click="openPlanCreate">新增计划</el-button>
      <el-button v-else-if="activeTab === 'record'" type="primary" :icon="Plus" @click="openRecordCreate">新增饲喂记录</el-button>
    </div>

    <div class="table-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="饲喂计划" name="plan">
          <div class="toolbar">
            <el-select v-model="planQuery.zoneId" placeholder="全部分区" clearable filterable style="width: 190px">
              <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
            </el-select>
            <el-select v-model="planQuery.status" placeholder="全部状态" clearable style="width: 140px">
              <el-option label="待执行" value="PENDING" />
              <el-option label="已执行" value="EXECUTED" />
            </el-select>
            <el-input v-model="planQuery.keyword" placeholder="计划编号 / 批次 / 饲料" clearable style="width: 220px" @keyup.enter="searchPlan" />
            <el-button type="primary" :icon="Search" @click="searchPlan">查询</el-button>
            <el-button :icon="Refresh" @click="resetPlan">重置</el-button>
          </div>

          <el-table :data="plans" v-loading="planLoading" border stripe>
            <el-table-column prop="planNo" label="计划编号" width="170" />
            <el-table-column label="适用分区" min-width="160">
              <template #default="{ row }">{{ zoneLabel(row.zoneId) }}</template>
            </el-table-column>
            <el-table-column prop="batchNo" label="适用批次" width="145" />
            <el-table-column prop="feedName" label="饲料" min-width="150" />
            <el-table-column prop="feedAmount" label="饲喂量(kg)" width="110" />
            <el-table-column prop="feedTime" label="饲喂时间" width="170" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'EXECUTED' ? 'success' : 'warning'" effect="light">
                  {{ row.status === 'EXECUTED' ? '已执行' : '待执行' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            <el-table-column label="操作" width="190" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :disabled="row.status === 'EXECUTED'" @click="execute(row)">执行</el-button>
                <el-button link type="primary" @click="openPlanEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="removePlan(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="planQuery.current"
              v-model:page-size="planQuery.size"
              :total="planTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadPlans"
              @size-change="loadPlans"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="饲喂记录" name="record">
          <div class="toolbar">
            <el-select v-model="recordQuery.zoneId" placeholder="全部分区" clearable filterable style="width: 190px">
              <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
            </el-select>
            <el-select v-model="recordQuery.source" placeholder="全部来源" clearable style="width: 140px">
              <el-option label="人工录入" value="MANUAL" />
              <el-option label="自动设备" value="DEVICE" />
            </el-select>
            <el-date-picker
              v-model="recordRange"
              type="datetimerange"
              value-format="YYYY-MM-DD HH:mm:ss"
              range-separator="至"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              style="width: 340px"
            />
            <el-button type="primary" :icon="Search" @click="searchRecords">查询</el-button>
            <el-button :icon="Refresh" @click="resetRecords">重置</el-button>
          </div>

          <el-table :data="records" v-loading="recordLoading" border stripe>
            <el-table-column prop="feedTime" label="饲喂时间" width="170" />
            <el-table-column label="分区" min-width="160">
              <template #default="{ row }">{{ zoneLabel(row.zoneId) }}</template>
            </el-table-column>
            <el-table-column prop="batchNo" label="批次号" width="145" />
            <el-table-column prop="feedName" label="饲料" min-width="150" />
            <el-table-column prop="feedAmount" label="饲喂量(kg)" width="110" />
            <el-table-column label="来源" width="120">
              <template #default="{ row }">
                <el-tag :type="row.source === 'DEVICE' ? 'success' : 'info'" effect="plain">
                  {{ row.source === 'DEVICE' ? '自动设备' : '人工录入' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="operator" label="操作人/设备" width="130" />
            <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" @click="removeRecord(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="recordQuery.current"
              v-model:page-size="recordQuery.size"
              :total="recordTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="loadRecords"
              @size-change="loadRecords"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane name="anomaly">
          <template #label>
            <span>采食异常告警</span>
            <el-badge v-if="anomalyList.length" :value="anomalyList.length" style="margin-left: 6px" />
          </template>
          <div style="margin-bottom: 12px">
            <el-alert
              v-if="anomalyList.length"
              :title="`检测到 ${anomalyList.length} 个分区最近一次投喂量较近 7 天均值降幅 > 50%，请及时排查`"
              type="warning"
              show-icon
              :closable="false"
              style="margin-bottom: 10px"
            />
            <el-button type="primary" plain :icon="Refresh" :loading="anomalyLoading" @click="loadAnomaly">重新检测</el-button>
          </div>
          <el-empty v-if="!anomalyLoading && !anomalyList.length" description="近 7 天无采食异常分区" />
          <el-table v-else :data="anomalyList" v-loading="anomalyLoading" border stripe>
            <el-table-column label="分区" min-width="140">
              <template #default="{ row }">{{ zoneLabel(row.zoneId) }}</template>
            </el-table-column>
            <el-table-column prop="latestAmount" label="最近投喂量(kg)" width="150" />
            <el-table-column prop="avgAmount" label="近7日均值(kg)" width="150" />
            <el-table-column label="降幅" width="130">
              <template #default="{ row }">
                <el-tag type="danger">{{ row.dropPct }}%</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="latestTime" label="最近投喂时间" width="180" />
            <el-table-column label="操作" width="190" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openAnomalyDetail(row)">详情</el-button>
                <el-button link type="primary" @click="linkFeeding(row)">查看饲喂记录</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 采食异常详情 -->
    <el-dialog v-model="anomalyDetailVisible" title="采食异常详情" width="640px">
      <div v-if="anomalyDetailRow" style="margin-bottom: 12px; color: #4d5f53; line-height: 1.9">
        <div>分区：<b>{{ zoneLabel(anomalyDetailRow.zoneId) }}</b></div>
        <div>
          最近投喂量：<b>{{ anomalyDetailRow.latestAmount }}</b> kg ｜ 近7日均值：<b>{{ anomalyDetailRow.avgAmount }}</b> kg ｜
          降幅：<el-tag type="danger">{{ anomalyDetailRow.dropPct }}%</el-tag>
        </div>
        <div>最近投喂时间：{{ anomalyDetailRow.latestTime }}</div>
      </div>
      <el-table :data="anomalyDetailRecords" v-loading="anomalyDetailLoading" border stripe size="small" max-height="320">
        <el-table-column prop="feedTime" label="饲喂时间" width="170" />
        <el-table-column prop="feedName" label="饲料" min-width="140" />
        <el-table-column prop="feedAmount" label="饲喂量(kg)" width="110" />
        <el-table-column label="来源" width="100">
          <template #default="{ row }">{{ row.source === 'DEVICE' ? '自动设备' : '人工录入' }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="anomalyDetailVisible = false">关闭</el-button>
        <el-button type="primary" @click="linkFeeding(anomalyDetailRow)">查看该分区饲喂记录</el-button>
      </template>
    </el-dialog>

    <!-- 计划表单 -->
    <el-dialog v-model="planDialog" :title="planForm.id ? '编辑饲喂计划' : '新增饲喂计划'" width="560px" destroy-on-close>
      <el-form ref="planFormRef" :model="planForm" :rules="planRules" label-width="95px">
        <el-form-item label="适用分区" prop="zoneId">
          <el-select v-model="planForm.zoneId" placeholder="请选择分区" filterable style="width: 100%">
            <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用批次">
          <el-input v-model="planForm.batchNo" maxlength="50" placeholder="可选" />
        </el-form-item>
        <el-form-item label="饲料名称" prop="feedName">
          <el-input v-model="planForm.feedName" maxlength="100" placeholder="如 育肥猪配合饲料" />
        </el-form-item>
        <el-form-item label="饲喂量(kg)" prop="feedAmount">
          <el-input-number v-model="planForm.feedAmount" :min="0" :max="99999" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="饲喂时间" prop="feedTime">
          <el-date-picker v-model="planForm.feedTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="planForm.remark" type="textarea" :rows="2" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="planDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPlan">保存</el-button>
      </template>
    </el-dialog>

    <!-- 记录表单 -->
    <el-dialog v-model="recordDialog" title="新增饲喂记录" width="560px" destroy-on-close>
      <el-form ref="recordFormRef" :model="recordForm" :rules="recordRules" label-width="95px">
        <el-form-item label="分区" prop="zoneId">
          <el-select v-model="recordForm.zoneId" placeholder="请选择分区" filterable style="width: 100%">
            <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="recordForm.batchNo" maxlength="50" />
        </el-form-item>
        <el-form-item label="饲料名称" prop="feedName">
          <el-input v-model="recordForm.feedName" maxlength="100" />
        </el-form-item>
        <el-form-item label="饲喂量(kg)" prop="feedAmount">
          <el-input-number v-model="recordForm.feedAmount" :min="0" :max="99999" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="饲喂时间" prop="feedTime">
          <el-date-picker v-model="recordForm.feedTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="来源">
          <el-radio-group v-model="recordForm.source">
            <el-radio value="MANUAL">人工录入</el-radio>
            <el-radio value="DEVICE">自动设备</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="recordForm.operator" maxlength="50" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="recordForm.remark" type="textarea" :rows="2" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="recordDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRecord">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createFeedingPlan,
  createFeedingRecord,
  deleteFeedingPlan,
  deleteFeedingRecord,
  executeFeedingPlan,
  feedingAnomaly,
  listBarn,
  listZone,
  pageFeedingPlan,
  pageFeedingRecord,
  updateFeedingPlan
} from '../../api'

const activeTab = ref('plan')
const zones = ref([])
const barns = ref([])
const saving = ref(false)
const anomalyList = ref([])
const anomalyLoading = ref(false)
const anomalyDetailVisible = ref(false)
const anomalyDetailRow = ref(null)
const anomalyDetailRecords = ref([])
const anomalyDetailLoading = ref(false)

const plans = ref([])
const planTotal = ref(0)
const planLoading = ref(false)
const planQuery = reactive({ current: 1, size: 10, zoneId: null, status: '', keyword: '' })
const planDialog = ref(false)
const planFormRef = ref()
const planForm = reactive({
  id: null,
  zoneId: null,
  batchNo: '',
  feedName: '',
  feedAmount: null,
  feedTime: '',
  remark: ''
})
const planRules = {
  zoneId: [{ required: true, message: '请选择适用分区', trigger: 'change' }],
  feedName: [{ required: true, message: '请输入饲料名称', trigger: 'blur' }],
  feedAmount: [{ required: true, message: '请输入饲喂量', trigger: 'change' }],
  feedTime: [{ required: true, message: '请选择饲喂时间', trigger: 'change' }]
}

const records = ref([])
const recordTotal = ref(0)
const recordLoading = ref(false)
const recordRange = ref(null)
const recordQuery = reactive({ current: 1, size: 10, zoneId: null, source: '' })
const recordDialog = ref(false)
const recordFormRef = ref()
const recordForm = reactive({
  zoneId: null,
  batchNo: '',
  feedName: '',
  feedAmount: null,
  feedTime: '',
  source: 'MANUAL',
  operator: '管理员',
  remark: ''
})
const recordRules = {
  zoneId: [{ required: true, message: '请选择分区', trigger: 'change' }],
  feedName: [{ required: true, message: '请输入饲料名称', trigger: 'blur' }],
  feedAmount: [{ required: true, message: '请输入饲喂量', trigger: 'change' }],
  feedTime: [{ required: true, message: '请选择饲喂时间', trigger: 'change' }]
}

const zoneLabel = (zoneId) => {
  const zone = zones.value.find((z) => z.id === zoneId)
  if (!zone) return '-'
  const barn = barns.value.find((b) => b.id === zone.barnId)
  return barn ? `${barn.name}-${zone.zoneNo}` : zone.zoneNo
}

const loadPlans = async () => {
  planLoading.value = true
  try {
    const data = await pageFeedingPlan(planQuery)
    plans.value = data.records
    planTotal.value = data.total
  } finally {
    planLoading.value = false
  }
}

const loadRecords = async () => {
  recordLoading.value = true
  try {
    const params = { ...recordQuery }
    if (recordRange.value) {
      params.start = recordRange.value[0]
      params.end = recordRange.value[1]
    }
    const data = await pageFeedingRecord(params)
    records.value = data.records
    recordTotal.value = data.total
  } finally {
    recordLoading.value = false
  }
}

const loadAnomaly = async () => {
  anomalyLoading.value = true
  try {
    anomalyList.value = (await feedingAnomaly()) || []
  } finally {
    anomalyLoading.value = false
  }
}

const openAnomalyDetail = async (row) => {
  anomalyDetailRow.value = row
  anomalyDetailVisible.value = true
  anomalyDetailLoading.value = true
  anomalyDetailRecords.value = []
  try {
    const data = await pageFeedingRecord({ current: 1, size: 50, zoneId: row.zoneId })
    anomalyDetailRecords.value = data.records || []
  } finally {
    anomalyDetailLoading.value = false
  }
}

const linkFeeding = (row) => {
  if (!row) return
  anomalyDetailVisible.value = false
  anomalyDetailRow.value = null
  activeTab.value = 'record'
  recordQuery.zoneId = row.zoneId
  recordQuery.current = 1
  loadRecords()
}

const onTabChange = () => {
  if (activeTab.value === 'plan') loadPlans()
  else if (activeTab.value === 'record') loadRecords()
  else if (activeTab.value === 'anomaly') loadAnomaly()
}

const searchPlan = () => {
  planQuery.current = 1
  loadPlans()
}

const resetPlan = () => {
  Object.assign(planQuery, { current: 1, size: 10, zoneId: null, status: '', keyword: '' })
  loadPlans()
}

const searchRecords = () => {
  recordQuery.current = 1
  loadRecords()
}

const resetRecords = () => {
  recordRange.value = null
  Object.assign(recordQuery, { current: 1, size: 10, zoneId: null, source: '' })
  loadRecords()
}

const openPlanCreate = () => {
  Object.assign(planForm, {
    id: null,
    zoneId: null,
    batchNo: '',
    feedName: '',
    feedAmount: null,
    feedTime: '',
    remark: ''
  })
  planDialog.value = true
}

const openPlanEdit = (row) => {
  Object.assign(planForm, row)
  planDialog.value = true
}

const submitPlan = () => {
  planFormRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (planForm.id) await updateFeedingPlan({ ...planForm })
      else await createFeedingPlan({ ...planForm })
      ElMessage.success('保存成功')
      planDialog.value = false
      loadPlans()
    } finally {
      saving.value = false
    }
  })
}

const execute = async (row) => {
  try {
    await ElMessageBox.confirm(`确认执行计划「${row.planNo}」并生成饲喂记录吗？`, '执行确认', { type: 'info' })
  } catch {
    return
  }
  await executeFeedingPlan(row.id, '管理员')
  ElMessage.success('已执行并生成饲喂记录')
  loadPlans()
  if (activeTab.value === 'record') loadRecords()
}

const removePlan = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除计划「${row.planNo}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await deleteFeedingPlan(row.id)
  ElMessage.success('删除成功')
  loadPlans()
}

const openRecordCreate = () => {
  Object.assign(recordForm, {
    zoneId: null,
    batchNo: '',
    feedName: '',
    feedAmount: null,
    feedTime: '',
    source: 'MANUAL',
    operator: '管理员',
    remark: ''
  })
  recordDialog.value = true
}

const submitRecord = () => {
  recordFormRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await createFeedingRecord({ ...recordForm })
      ElMessage.success('保存成功')
      recordDialog.value = false
      loadRecords()
    } finally {
      saving.value = false
    }
  })
}

const removeRecord = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该饲喂记录吗？', '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await deleteFeedingRecord(row.id)
  ElMessage.success('删除成功')
  loadRecords()
}

onMounted(async () => {
  const [zoneList, barnList] = await Promise.all([listZone(), listBarn()])
  zones.value = zoneList
  barns.value = barnList
  loadPlans()
  loadRecords()
  loadAnomaly()
})
</script>
