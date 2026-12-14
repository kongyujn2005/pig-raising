<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>联动策略配置</h2>
        <p>保存后实时下发至自动调控引擎，作为自动决策唯一标准</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>新建策略</span>
      </el-button>
    </div>

    <div class="card table-card">
      <div class="card-head">
        <div class="card-title">策略列表</div>
        <span class="muted">共 {{ store.rules.length }} 条规则 · 修改后立即生效</span>
      </div>
      <div class="card-body table-body">
        <el-table :data="store.rules" size="small" stripe row-key="id">
          <el-table-column prop="name" label="规则名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="houseName" label="监控单元" width="118" show-overflow-tooltip />
          <el-table-column label="分类 / 品种" width="150">
            <template #default="{ row }">
              <div class="scope-cell">
                <span class="scope-cat">{{ row.categoryName || '--' }}</span>
                <span class="scope-sp">{{ row.speciesName || '--' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="优先级" width="104">
            <template #default="{ row }">
              <el-tag size="small" :type="priorityMeta(row).type" effect="light">
                {{ priorityMeta(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="触发条件" min-width="150">
            <template #default="{ row }">{{ condText(row) }}</template>
          </el-table-column>
          <el-table-column label="防抖 / 最小间隔" width="140">
            <template #default="{ row }">
              <span class="mono">{{ remainText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="生效时段" width="126">
            <template #default="{ row }">
              <span class="mono">{{ windowText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="动作" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ actionText(row) }}</template>
          </el-table-column>
          <el-table-column label="停止阈值" width="100">
            <template #default="{ row }">
              <span class="mono">{{ stopText(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="版本" width="76">
            <template #default="{ row }">
              <span class="mono">v{{ row.version ?? 1 }}</span>
            </template>
          </el-table-column>
          <el-table-column label="命中" width="76">
            <template #default="{ row }">
              <span class="mono">{{ row.hitCount ?? 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column label="启用" width="76">
            <template #default="{ row }">
              <el-switch
                :model-value="row.enabled"
                :active-value="true"
                :inactive-value="false"
                @change="(val) => toggleRule(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="112">
            <template #default="{ row }">
              <span class="mono muted">{{ fmtTime(row.updatedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="132" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="removeRule(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="80" description="暂无联动策略，点击右上角新建" />
          </template>
        </el-table>
      </div>
    </div>

    <div class="note-grid">
      <div class="card note-card">
        <div class="note-icon"><el-icon><Lock /></el-icon></div>
        <div>
          <b>优先级仲裁</b>
          <p>人工接管 &gt; 应急自动 &gt; 常规自动。多个规则同时命中时，高优先级指令生效，低优先级动作被抑制。</p>
        </div>
      </div>
      <div class="card note-card">
        <div class="note-icon"><el-icon><Timer /></el-icon></div>
        <div>
          <b>防抖</b>
          <p>触发条件需连续满足设定秒数后才下发指令，过滤传感器瞬时波动，避免设备频繁启停。</p>
        </div>
      </div>
      <div class="card note-card">
        <div class="note-icon"><el-icon><RefreshRight /></el-icon></div>
        <div>
          <b>冷却</b>
          <p>指令执行后进入最小间隔冷却窗口，窗口内同规则不重复下发，保护风机、水帘等执行机构。</p>
        </div>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑联动策略' : '新建联动策略'"
      width="760px"
      :close-on-click-modal="false"
      append-to-body
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="规则名称" prop="name">
              <el-input v-model="form.name" maxlength="30" show-word-limit placeholder="如：高温通风联动" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监控单元" prop="houseId">
              <el-select v-model="form.houseId" placeholder="请选择监控单元" style="width: 100%">
                <el-option
                  v-for="h in houseList"
                  :key="h.value"
                  :label="`${h.label}（${h.speciesName || ''}）`"
                  :value="h.value"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="优先级" prop="priority">
              <el-select v-model="form.priority" style="width: 100%">
                <el-option label="应急自动" value="EMERGENCY" />
                <el-option label="常规自动" value="NORMAL" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监测指标" prop="metric">
              <el-select v-model="form.metric" style="width: 100%">
                <el-option
                  v-for="m in metricOptions"
                  :key="m.value"
                  :label="m.label"
                  :value="m.value"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="执行动作" prop="action">
              <el-select v-model="form.action" style="width: 100%">
                <el-option
                  v-for="a in actionOptions"
                  :key="a.value"
                  :label="a.label"
                  :value="a.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属分类 / 品种">
              <el-input :model-value="formScope" disabled />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="运算符" prop="operator">
              <el-select v-model="form.operator" style="width: 100%">
                <el-option label="大于等于 (≥)" value=">=" />
                <el-option label="小于等于 (≤)" value="<=" />
                <el-option label="大于 (>)" value=">" />
                <el-option label="小于 (<)" value="<" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="触发阈值" prop="threshold">
              <el-input-number
                v-model="form.threshold"
                :min="0.1"
                :max="100"
                :step="0.5"
                :precision="1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="防抖秒数" prop="debounceSeconds">
              <el-input-number
                v-model="form.debounceSeconds"
                :min="1"
                :max="600"
                :step="5"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最小间隔秒" prop="minIntervalSeconds">
              <el-input-number
                v-model="form.minIntervalSeconds"
                :min="1"
                :max="3600"
                :step="30"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="生效开始" prop="effectiveStart">
              <el-time-picker
                v-model="form.effectiveStart"
                format="HH:mm"
                value-format="HH:mm"
                placeholder="开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="生效结束" prop="effectiveEnd">
              <el-time-picker
                v-model="form.effectiveEnd"
                format="HH:mm"
                value-format="HH:mm"
                placeholder="结束时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="动作档位" prop="fanLevel">
              <el-select v-model="form.fanLevel" style="width: 100%">
                <el-option label="一档" :value="1" />
                <el-option label="二档" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="执行设备数" prop="fanCount">
              <el-input-number
                v-model="form.fanCount"
                :min="1"
                :max="3"
                :step="1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="联动水泵" prop="startPump">
              <el-switch v-model="form.startPump" :active-value="true" :inactive-value="false" />
              <span class="switch-tip muted">{{ form.startPump ? '联动开启' : '不开启' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="停止阈值" prop="stopThreshold">
              <el-input-number
                v-model="form.stopThreshold"
                :min="0.1"
                :max="100"
                :step="0.5"
                :precision="1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-tip">
          <el-icon><InfoFilled /></el-icon>
          保存后会立即下发至自动调控引擎；引擎将按优先级仲裁、防抖与冷却策略执行动作。
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存并下发</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { store, syncAll, houseOptions } from '../store'
import { api } from '../api'
import { priorityMap, fmtTime, metricMap } from '../utils/format'

const OPERATOR_MAP = { '>=': '≥', '<=': '≤', '>': '>', '<': '<' }

const METRIC_UNIT = {
  humidity: '%',
  airHumidity: '%',
  soilMoisture: '%',
  ammonia: 'ppm',
  co2: 'ppm',
  h2s: 'ppm',
  light: 'lx',
  dust: 'mg/m³',
  dissolvedOxygen: 'mg/L',
  ammoniaNitrogen: 'mg/L',
  nitrite: 'mg/L',
  ph: '',
  soilPh: '',
  turbidity: 'NTU',
  salinity: '‰',
  ec: 'mS/cm'
}

const houseList = computed(() => houseOptions())

const selectedUnit = computed(() => houseList.value.find((h) => h.value === form.houseId))
const formScope = computed(() => {
  const unit = selectedUnit.value
  if (!unit) return '--'
  return `${unit.categoryName || '--'} · ${unit.speciesName || '--'}`
})

const metricOptions = computed(() => {
  const category = selectedUnit.value?.category
  let codes
  if (category === 'AQUACULTURE') {
    codes = ['dissolvedOxygen', 'waterTemp', 'ph', 'ammoniaNitrogen', 'nitrite', 'turbidity', 'salinity', 'temperature']
  } else if (category === 'PLANTING') {
    codes = ['soilMoisture', 'soilTemp', 'soilPh', 'ec', 'airTemp', 'airHumidity', 'light', 'co2', 'temperature']
  } else {
    codes = ['temperature', 'humidity', 'ammonia', 'co2', 'h2s', 'light', 'dust']
  }
  return codes.map((value) => ({ value, label: metricMap[value] || value }))
})

const actionOptions = computed(() => {
  const category = selectedUnit.value?.category
  if (category === 'AQUACULTURE') {
    return [{ value: 'START_AERATOR', label: '启动增氧机' }]
  }
  if (category === 'PLANTING') {
    return [
      { value: 'START_IRRIGATION', label: '开启灌溉阀' },
      { value: 'START_FAN', label: '启动风机' }
    ]
  }
  return [{ value: 'START_FAN', label: '启动风机' }]
})

function metricUnit(metric) {
  return METRIC_UNIT[metric] ?? '℃'
}

function blankForm() {
  return {
    name: '',
    houseId: '',
    priority: 'NORMAL',
    metric: 'temperature',
    action: 'START_FAN',
    operator: '>=',
    threshold: 28,
    debounceSeconds: 60,
    minIntervalSeconds: 300,
    effectiveStart: '00:00',
    effectiveEnd: '23:59',
    fanLevel: 1,
    fanCount: 2,
    startPump: false,
    stopThreshold: 27
  }
}

const dialogVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive(blankForm())

watch(selectedUnit, () => {
  if (!metricOptions.value.some((m) => m.value === form.metric)) {
    form.metric = metricOptions.value[0]?.value || 'temperature'
  }
  if (!actionOptions.value.some((a) => a.value === form.action)) {
    form.action = actionOptions.value[0]?.value || 'START_FAN'
  }
})

const formRules = {
  name: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  houseId: [{ required: true, message: '请选择监控单元', trigger: 'change' }],
  priority: [{ required: true, message: '请选择优先级', trigger: 'change' }],
  metric: [{ required: true, message: '请选择监测指标', trigger: 'change' }],
  action: [{ required: true, message: '请选择执行动作', trigger: 'change' }],
  operator: [{ required: true, message: '请选择运算符', trigger: 'change' }],
  threshold: [{ required: true, type: 'number', message: '请输入触发阈值', trigger: 'change' }],
  debounceSeconds: [
    { required: true, type: 'number', message: '请输入防抖秒数', trigger: 'change' }
  ],
  minIntervalSeconds: [
    { required: true, type: 'number', message: '请输入最小间隔秒数', trigger: 'change' }
  ],
  effectiveStart: [{ required: true, message: '请选择生效开始时间', trigger: 'change' }],
  effectiveEnd: [{ required: true, message: '请选择生效结束时间', trigger: 'change' }],
  fanLevel: [{ required: true, type: 'number', message: '请选择动作档位', trigger: 'change' }],
  fanCount: [{ required: true, type: 'number', message: '请输入风机数量', trigger: 'change' }],
  stopThreshold: [
    { required: true, type: 'number', message: '请输入停止阈值', trigger: 'change' }
  ]
}

function num(v, digits = 1) {
  const n = Number(v)
  return v == null || Number.isNaN(n) ? '--' : n.toFixed(digits)
}
function priorityMeta(row) {
  return priorityMap[row.priority] || { label: row.priorityName || '常规自动', type: 'primary' }
}
function condText(row) {
  return `${metricMap[row.metric] || row.metricName || '温度'} ${
    OPERATOR_MAP[row.operator] || '≥'
  } ${num(row.threshold)}${metricUnit(row.metric)}`
}
function remainText(row) {
  const d = row.debounceSeconds ?? row.debounceSec
  const c = row.minIntervalSeconds ?? row.intervalSeconds ?? row.cooldownSeconds
  const parts = []
  if (d != null) parts.push(`防抖 ${d}s`)
  if (c != null) parts.push(`间隔 ${c}s`)
  return parts.length ? parts.join(' / ') : '--'
}
function windowText(row) {
  const start = row.effectiveStart
  const end = row.effectiveEnd
  if (!start && !end) return '全天'
  return `${start || '00:00'} - ${end || '23:59'}`
}
function actionText(row) {
  const count = row.fanCount ?? 1
  const level = Number(row.fanLevel ?? 1)
  const levelText = level === 3 ? '三档' : level === 2 ? '二档' : '一档'
  if (row.action === 'START_AERATOR') {
    return `启动${count}台增氧机${row.startPump ? ' + 换水泵' : ''}`
  }
  if (row.action === 'START_IRRIGATION') {
    return `开启${count}路灌溉阀${row.startPump ? ' + 水泵' : ''}`
  }
  return `启动${count}台风机 ${levelText}${row.startPump ? ' + 水帘' : ''}`
}
function stopText(row) {
  if (row.stopThreshold == null) return '--'
  return `${num(row.stopThreshold)}${metricUnit(row.metric)}`
}

function normalizeRule(row) {
  return {
    name: row.name || '',
    houseId: row.houseId || '',
    priority: row.priority || 'NORMAL',
    metric: row.metric || 'temperature',
    action: row.action || 'START_FAN',
    operator: row.operator || '>=',
    threshold: row.threshold ?? 28,
    debounceSeconds: row.debounceSeconds ?? 60,
    minIntervalSeconds: row.minIntervalSeconds ?? 300,
    effectiveStart: row.effectiveStart || '00:00',
    effectiveEnd: row.effectiveEnd || '23:59',
    fanLevel: Number(row.fanLevel ?? 1),
    fanCount: row.fanCount ?? 2,
    startPump: row.startPump === true,
    stopThreshold: row.stopThreshold ?? 27
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, blankForm())
  if (!form.houseId && houseList.value.length) form.houseId = houseList.value[0].value
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, normalizeRule(row))
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function submitForm() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const payload = {
        name: (form.name || '').trim(),
        houseId: form.houseId,
        priority: form.priority,
        metric: form.metric,
        action: form.action,
        operator: form.operator,
        threshold: Number(form.threshold),
        debounceSeconds: Number(form.debounceSeconds),
        minIntervalSeconds: Number(form.minIntervalSeconds),
        effectiveStart: form.effectiveStart,
        effectiveEnd: form.effectiveEnd,
        fanLevel: Number(form.fanLevel),
        fanCount: Number(form.fanCount),
        startPump: form.startPump,
        stopThreshold: Number(form.stopThreshold)
      }
      if (editingId.value) {
        await api.rules.update(editingId.value, payload)
        ElMessage.success('策略已更新并实时下发引擎')
      } else {
        await api.rules.create(payload)
        ElMessage.success('策略已创建并实时下发引擎')
      }
      dialogVisible.value = false
      await syncAll()
    } catch (e) {
      ElMessage.error(e.message || '策略保存失败')
    } finally {
      submitting.value = false
    }
  })
}

async function toggleRule(row, val) {
  try {
    await api.rules.toggle(row.id, val)
    await syncAll()
    ElMessage.success(val ? '规则已启用' : '规则已停用')
  } catch (e) {
    ElMessage.error(e.message || '规则状态切换失败')
    await syncAll()
  }
}

async function removeRule(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除策略「${row.name}」？删除后将立即从自动调控引擎撤销。`,
      '删除策略',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger'
      }
    )
  } catch (e) {
    return
  }
  try {
    await api.rules.remove(row.id)
    await syncAll()
    ElMessage.success('策略已删除')
  } catch (e) {
    ElMessage.error(e.message || '策略删除失败')
  }
}
</script>

<style scoped>
.page-head :deep(.el-button) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.table-card {
  margin-bottom: 14px;
}

.table-body {
  padding-top: 12px;
}

.note-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.note-card {
  display: flex;
  gap: 12px;
  padding: 16px 18px;
}

.note-icon {
  flex: none;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: var(--brand);
  background: var(--brand-soft);
  font-size: 17px;
}

.note-card b {
  font-size: 13px;
}

.note-card p {
  margin: 5px 0 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--muted);
}

.switch-tip {
  margin-left: 10px;
  font-size: 12px;
}

.scope-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.scope-cat {
  font-size: 12px;
  color: var(--ink-2);
}

.scope-sp {
  font-size: 11px;
  color: var(--muted);
}

.form-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 12px;
  font-size: 12px;
  color: #6b7f90;
  background: #f7fafb;
  border: 1px dashed var(--line);
  border-radius: 8px;
}

@media (max-width: 1200px) {
  .note-grid {
    grid-template-columns: 1fr;
  }
}
</style>
