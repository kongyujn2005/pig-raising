<template>
  <div class="page">
    <div class="card">
      <div class="card-title">
        <span>预警规则配置</span>
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          新增规则
        </el-button>
      </div>

      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="搜索规则名称 / 指标" clearable style="width: 230px"
                  @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.livestockType" placeholder="全部养殖分类" clearable style="width: 150px" @change="load(1)">
          <el-option v-for="type in livestockTypes" :key="type" :label="type" :value="type" />
        </el-select>
        <el-select v-model="query.enabled" placeholder="全部状态" clearable style="width: 130px" @change="load(1)">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="ruleName" label="规则名称" min-width="190" />
        <el-table-column label="养殖分类" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.livestockType || '全部分类' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="适用圈舍" width="130">
          <template #default="{ row }">
            {{ row.barnId ? barnName(row.barnId) : '全部圈舍' }}
          </template>
        </el-table-column>
        <el-table-column prop="metricName" label="监测指标" width="120" />
        <el-table-column label="正常范围" width="150">
          <template #default="{ row }">
            {{ formatNumber(row.warnMin) }} ~ {{ formatNumber(row.warnMax) }} {{ row.unit }}
          </template>
        </el-table-column>
        <el-table-column label="告警等级划分（超限百分比）" min-width="280">
          <template #default="{ row }">
            <div class="grade-line">
              <span class="grade-item level-1">一般 ≤ {{ formatNumber(row.gradeMinorRatio) }}%</span>
              <span class="grade-item level-2">较重 ≤ {{ formatNumber(row.gradeMajorRatio) }}%</span>
              <span class="grade-item level-3">严重 ≤ {{ formatNumber(row.gradeCriticalRatio) }}%</span>
              <span class="grade-item level-4">紧急 &gt; {{ formatNumber(row.gradeCriticalRatio) }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled === 1" @change="(val) => toggle(row, val)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       :page-size="query.size" :current-page="query.page" @current-change="load" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑预警规则' : '新增预警规则'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="form.ruleName" placeholder="如：1号育肥舍空气温度预警" />
        </el-form-item>
        <el-form-item label="养殖分类">
          <el-select v-model="form.livestockType" placeholder="全部分类" clearable style="width: 100%"
                     @change="onLivestockTypeChange">
            <el-option v-for="type in livestockTypes" :key="type" :label="type" :value="type" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用圈舍">
          <el-select v-model="form.barnId" :placeholder="form.livestockType ? '全部该分类圈舍' : '全部圈舍'" clearable style="width: 100%">
            <el-option v-for="barn in barnOptions" :key="barn.id" :label="barn.barnName" :value="barn.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="监测指标" prop="metric">
          <el-select v-model="form.metric" placeholder="请选择监测指标" style="width: 100%" @change="onMetricChange">
            <el-option v-for="item in metricCatalog" :key="item.metric"
                       :label="`${item.name}（${item.metric}）`" :value="item.metric" />
          </el-select>
        </el-form-item>
        <el-form-item label="指标名称">
          <el-input v-model="form.metricName" readonly />
        </el-form-item>
        <el-form-item label="单位">
          <el-input v-model="form.unit" readonly style="width: 130px" />
        </el-form-item>
        <el-form-item label="正常范围" required>
          <div class="range-line">
            <el-input-number v-model="form.warnMin" :precision="2" :step="0.5" controls-position="right" />
            <span class="range-sep">~</span>
            <el-input-number v-model="form.warnMax" :precision="2" :step="0.5" controls-position="right" />
            <span class="muted">{{ form.unit }}</span>
          </div>
        </el-form-item>
        <el-form-item label="等级划分阈值">
          <div class="grade-form">
            <div class="grade-form-row">
              <span class="level-tag level-1">一般 ≤</span>
              <el-input-number v-model="form.gradeMinorRatio" :precision="1" :min="1" :max="99" size="small" />
              <span>%</span>
            </div>
            <div class="grade-form-row">
              <span class="level-tag level-2">较重 ≤</span>
              <el-input-number v-model="form.gradeMajorRatio" :precision="1" :min="1" :max="200" size="small" />
              <span>%</span>
            </div>
            <div class="grade-form-row">
              <span class="level-tag level-3">严重 ≤</span>
              <el-input-number v-model="form.gradeCriticalRatio" :precision="1" :min="1" :max="500" size="small" />
              <span>%</span>
            </div>
            <div class="grade-form-row">
              <span class="level-tag level-4">紧急 &gt;</span>
              <span class="muted">超过“严重”阈值即判定为紧急</span>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="启用状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可填写阈值依据，如：育肥猪适宜温度 16~28℃" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createRule, deleteRule, getBarns, getRules, toggleRule, updateRule } from '../api'
import { formatNumber } from '../utils/format'

const metricCatalog = [
  { metric: 'temperature', name: '空气温度', unit: '℃' },
  { metric: 'humidity', name: '空气湿度', unit: '%RH' },
  { metric: 'nh3', name: '氨气浓度', unit: 'ppm' },
  { metric: 'co2', name: '二氧化碳浓度', unit: 'ppm' },
  { metric: 'ph', name: '饮水PH', unit: '' },
  { metric: 'water_temp', name: '饮水温度', unit: '℃' },
  { metric: 'light', name: '光照强度', unit: 'lux' }
]

const barns = ref([])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const query = reactive({ page: 1, size: 10, keyword: '', enabled: null, livestockType: null })
const form = reactive({
  id: null,
  ruleName: '',
  barnId: null,
  livestockType: null,
  metric: '',
  metricName: '',
  unit: '',
  warnMin: 0,
  warnMax: 10,
  gradeMinorRatio: 10,
  gradeMajorRatio: 25,
  gradeCriticalRatio: 50,
  enabled: 1,
  remark: ''
})

const rules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  metric: [{ required: true, message: '请选择监测指标', trigger: 'change' }]
}

const livestockTypes = computed(() => [...new Set(barns.value.map((b) => b.livestockType).filter(Boolean))])

const barnOptions = computed(() => {
  if (!form.livestockType) return barns.value
  return barns.value.filter((b) => b.livestockType === form.livestockType)
})

const onLivestockTypeChange = (type) => {
  if (!form.barnId) return
  const barn = barns.value.find((b) => b.id === form.barnId)
  if (type && barn && barn.livestockType !== type) {
    form.barnId = null
  }
}

const barnName = (id) => barns.value.find((item) => item.id === id)?.barnName || '-'

const load = async (page) => {
  if (page) query.page = page
  loading.value = true
  try {
    const data = await getRules({ ...query })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const reset = () => {
  query.keyword = ''
  query.enabled = null
  query.livestockType = null
  load(1)
}

const openDialog = (row) => {
  Object.assign(form, {
    id: null,
    ruleName: '',
    barnId: null,
    livestockType: null,
    metric: '',
    metricName: '',
    unit: '',
    warnMin: 0,
    warnMax: 10,
    gradeMinorRatio: 10,
    gradeMajorRatio: 25,
    gradeCriticalRatio: 50,
    enabled: 1,
    remark: ''
  })
  if (row) {
    Object.assign(form, { ...row })
  }
  dialogVisible.value = true
}

const onMetricChange = (metric) => {
  const item = metricCatalog.find((m) => m.metric === metric)
  if (item) {
    form.metricName = item.name
    form.unit = item.unit
  }
}

const submit = async () => {
  await formRef.value.validate()
  if (form.warnMin >= form.warnMax) {
    ElMessage.warning('正常下限必须小于正常上限')
    return
  }
  if (!(form.gradeMinorRatio < form.gradeMajorRatio && form.gradeMajorRatio < form.gradeCriticalRatio)) {
    ElMessage.warning('等级阈值需满足：一般 < 较重 < 严重')
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    if (payload.id) {
      await updateRule(payload.id, payload)
      ElMessage.success('规则已更新')
    } else {
      await createRule(payload)
      ElMessage.success('规则已新增')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const toggle = async (row, value) => {
  try {
    await toggleRule(row.id, value ? 1 : 0)
    row.enabled = value ? 1 : 0
    ElMessage.success(value ? '规则已启用' : '规则已停用')
  } catch (error) {
    row.enabled = value ? 0 : 1
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确认删除规则「${row.ruleName}」？`, '删除确认', { type: 'warning' })
  await deleteRule(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  barns.value = (await getBarns()) || []
  await load(1)
})
</script>

<style scoped>
.grade-line {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.grade-item {
  font-size: 11.5px;
  padding: 1px 7px;
  border-radius: 6px;
}

.grade-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.grade-form-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #6d7c88;
}

.range-line {
  display: flex;
  align-items: center;
  gap: 10px;
}

.range-sep {
  color: #8a97a3;
}
</style>
