<template>
  <div class="page">
    <el-alert
      v-if="store.backendOnline === false"
      class="offline-alert"
      type="warning"
      :closable="false"
      show-icon
      title="等待后端模拟引擎启动"
      description="前端每 3 秒自动重连，引擎启动后将自动载入规则、温度与执行日志。"
    />

    <div class="page-head">
      <div>
        <h2>自动调控联动</h2>
        <p>规则驱动 · 分级仲裁 · 执行校验 · 异常兜底，全链路实时闭环</p>
      </div>
      <div class="head-sync mono">最近同步 {{ store.lastSync || '--' }}</div>
    </div>

    <div class="card engine-bar">
      <div class="engine-left">
        <span class="pulse" :class="{ on: engineRunning }" />
        <b>模拟引擎{{ engineRunning ? '运行中' : '待机' }}</b>
        <span class="bar-sep" />
        <span class="mono">tick #{{ store.engine?.tick ?? '--' }}</span>
        <span class="bar-sep" />
        <span class="muted">最近 tick {{ fmtTime(store.engine?.lastTickAt) }}</span>
      </div>
      <div class="engine-right muted">
        <el-icon><Timer /></el-icon>
        轮询间隔 {{ store.engine?.intervalSeconds ?? 3 }}s
      </div>
    </div>

    <div class="kpi-grid kpi-block">
      <div class="kpi">
        <div class="kpi-label">启用规则数</div>
        <div class="kpi-value">{{ enabledCount }}<small>条</small></div>
        <div class="kpi-foot">共 {{ store.ruleStates.length }} 条规则接入引擎</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">防抖计时中</div>
        <div class="kpi-value">{{ debouncingCount }}<small>条</small></div>
        <div class="kpi-foot">条件持续满足后才会下发指令</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">已生效规则</div>
        <div class="kpi-value">{{ activeCount }}<small>条</small></div>
        <div class="kpi-foot">设备正在按策略持续运行</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">锁定区域</div>
        <div class="kpi-value">{{ lockedCount }}<small>个</small></div>
        <div class="kpi-foot">人工接管期间自动规则暂停</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日执行次数</div>
        <div class="kpi-value">{{ todayExecCount }}<small>次</small></div>
        <div class="kpi-foot">含自动、人工与系统兜底指令</div>
      </div>
    </div>

    <div class="card chain-card">
      <div class="card-head">
        <div class="card-title">业务闭环</div>
        <span class="muted chain-sub">统一设备身份 + 事件驱动 + 分级仲裁</span>
      </div>
      <div class="card-body">
        <div class="chain">
          <div v-for="(node, i) in chain" :key="node.title" class="chain-item">
            <div class="chain-node">
              <div class="chain-medal">
                <el-icon><component :is="node.icon" /></el-icon>
                <em>{{ i + 1 }}</em>
              </div>
              <b>{{ node.title }}</b>
              <span>{{ node.desc }}</span>
            </div>
            <el-icon v-if="i < chain.length - 1" class="chain-arrow"><ArrowRight /></el-icon>
          </div>
        </div>
      </div>
    </div>

    <div class="section-head">
      <div class="card-title">规则运行时</div>
      <span class="muted">实时状态 · 防抖进度 · 冷却窗口</span>
    </div>

    <div v-if="store.ruleStates.length" class="rule-grid">
      <div
        v-for="r in store.ruleStates"
        :key="r.ruleId"
        class="rule-card card"
        :class="{ live: isLive(r) }"
      >
        <div class="rule-head">
          <div class="rule-title">
            <b>{{ r.ruleName }}</b>
            <span class="muted">{{ r.houseName }} · {{ r.speciesName || r.categoryName || '' }}</span>
          </div>
          <div class="rule-tags">
            <el-tag size="small" :type="priorityMeta(r).type" effect="light">
              {{ priorityMeta(r).label }}
            </el-tag>
            <el-tag size="small" :type="stateMeta(r).type" effect="plain">
              {{ stateMeta(r).label }}
            </el-tag>
          </div>
        </div>

        <div class="rule-value">
          <span class="mono current" :style="{ color: valueColor(r) }">
            {{ num(r.currentValue) }}{{ unitOf(r) }}
          </span>
          <span class="threshold mono">/ {{ opSymbol(r) }}{{ num(r.threshold) }}{{ unitOf(r) }}</span>
          <el-tag v-if="r.conditionMet" size="small" type="warning" effect="dark" class="cond-tag">
            条件满足
          </el-tag>
        </div>

        <div class="rule-progress">
          <span class="muted">防抖 {{ r.pendingSeconds ?? 0 }}s</span>
          <div class="debounce-bar">
            <el-progress
              :percentage="pct(r.debounceProgress)"
              :stroke-width="8"
              :show-text="false"
              :color="progressColor(r)"
            />
          </div>
          <span class="mono muted">{{ pct(r.debounceProgress) }}%</span>
        </div>

        <div class="rule-meta">
          <span>冷却剩余 <b class="mono">{{ r.cooldownRemaining ?? 0 }}s</b></span>
          <span>上次动作 <b class="mono">{{ fmtTime(r.lastActionAt) }}</b></span>
        </div>
      </div>
    </div>
    <el-empty v-else description="暂无规则运行数据，请先在联动策略中创建规则" class="empty-block" />

    <div class="sim-grid">
      <div class="card">
        <div class="card-head">
          <div class="card-title">环境指标模拟器</div>
          <span class="muted">课程演示 · 即时下发</span>
        </div>
        <div class="card-body">
          <el-form label-width="82px" label-position="left" class="sim-form">
            <el-form-item label="监控单元">
              <el-select v-model="simHouseId" filterable style="width: 260px">
                <el-option
                  v-for="h in houseList"
                  :key="h.value"
                  :label="`${h.label}（${h.speciesName || ''}）`"
                  :value="h.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="模拟指标">
              <el-select v-model="simMetric" style="width: 220px">
                <el-option
                  v-for="m in simMetricOptions"
                  :key="m.value"
                  :label="m.label"
                  :value="m.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="模拟数值">
              <div class="slider-wrap">
                <el-slider
                  v-model="simValue"
                  :min="0"
                  :max="simMax"
                  :step="0.1"
                  :format-tooltip="formatSim"
                />
                <span class="temp-badge mono">{{ formatSim(simValue) }}</span>
              </div>
            </el-form-item>
          </el-form>
          <div class="quick-btns">
            <el-button
              v-for="p in simPresets"
              :key="p.label"
              :type="p.type || 'default'"
              :plain="p.plain"
              :loading="simLoading"
              @click="simulate(p.value)"
            >
              {{ p.label }}
            </el-button>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <div class="card-title">决策机制</div>
          <span class="muted">防抖 + 冷却 + 分级仲裁</span>
        </div>
        <div class="card-body mech-list">
          <div class="mech-item">
            <span class="dot warn" />
            <div>
              <b>防抖计时</b>
              <p>条件需连续满足设定秒数才会下发指令，避免温度瞬时抖动造成设备频繁启停。</p>
            </div>
          </div>
          <div class="mech-item">
            <span class="dot idle" />
            <div>
              <b>动作冷却</b>
              <p>指令执行后进入最小间隔冷却窗口，窗口内不重复下发，保护风机与水帘设备。</p>
            </div>
          </div>
          <div class="mech-item">
            <span class="dot ok" />
            <div>
              <b>分级仲裁</b>
              <p>人工接管优先于应急自动，应急自动优先于常规自动；冲突时高优先级指令生效。</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="card logs-card">
      <div class="card-head">
        <div class="card-title">执行日志</div>
        <span class="muted">最新在前 · 点击任意行查看全链路追溯</span>
      </div>
      <div class="card-body table-body">
        <el-table
          :data="store.logs"
          size="small"
          stripe
          class="log-table"
          @row-click="openTrace"
        >
          <el-table-column label="时间" width="112">
            <template #default="{ row }">
              <span class="mono">{{ fmtTime(logTime(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="houseName" label="监控单元" width="118" show-overflow-tooltip />
          <el-table-column prop="ruleName" label="规则" width="150" show-overflow-tooltip />
          <el-table-column label="触发条件" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ logTrigger(row) }}</template>
          </el-table-column>
          <el-table-column label="指令" min-width="170" show-overflow-tooltip>
            <template #default="{ row }">{{ logCommand(row) }}</template>
          </el-table-column>
          <el-table-column label="设备" width="130" show-overflow-tooltip>
            <template #default="{ row }">{{ logDevice(row) }}</template>
          </el-table-column>
          <el-table-column label="结果" width="106">
            <template #default="{ row }">
              <el-tag size="small" :type="resultMeta(row).type" effect="light">
                {{ resultMeta(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="来源" width="100">
            <template #default="{ row }">
              <span class="muted">{{ sourceLabel(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="186" fixed="right">
            <template #default="{ row }">
              <el-button link type="success" size="small" @click.stop="notifyClip(row)">
                视频留痕
              </el-button>
              <el-button link type="primary" size="small" @click.stop="openTrace(row)">
                全链路追溯
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="72" description="暂无执行日志" />
          </template>
        </el-table>
      </div>
    </div>

    <el-drawer
      v-model="drawerVisible"
      title="全链路追溯"
      size="600px"
      :destroy-on-close="false"
      append-to-body
    >
      <div v-loading="traceLoading" class="trace">
        <el-empty v-if="!traceLoading && !trace" :image-size="80" description="暂无追溯数据" />
        <template v-else-if="trace">
          <div class="trace-top">
            <div class="trace-top-item">
              <span>Trace ID</span>
              <b class="mono">{{ traceId }}</b>
            </div>
            <div class="trace-top-item">
              <span>规则</span>
              <b>{{ traceLog.ruleName || '--' }}</b>
            </div>
            <div class="trace-top-item">
              <span>结果</span>
              <el-tag size="small" :type="resultMeta(traceLog).type">
                {{ resultMeta(traceLog).label }}
              </el-tag>
            </div>
            <div class="trace-top-item">
              <span>耗时</span>
              <b class="mono">{{ traceDuration }} ms</b>
            </div>
          </div>

          <div class="trace-section">
            <div class="trace-label">执行链路</div>
            <el-timeline v-if="traceSteps.length" class="trace-timeline">
              <el-timeline-item
                v-for="(step, idx) in traceSteps"
                :key="idx"
                :color="stepColor(step.status)"
                :timestamp="fmtTime(step.time)"
                placement="top"
              >
                <div class="step-card">
                  <div class="step-head">
                    <el-tag size="small" effect="plain">{{ step.module || 'ENGINE' }}</el-tag>
                    <b>{{ step.title || '执行节点' }}</b>
                  </div>
                  <p>{{ step.detail || '--' }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else :image-size="60" description="暂无链路节点" />
          </div>

          <div class="trace-section">
            <div class="trace-label">关键信息</div>
            <div class="detail-list">
              <div class="detail-row">
                <span>触发原因</span>
                <b>{{ logReason(traceLog) }}</b>
              </div>
              <div class="detail-row">
                <span>指令</span>
                <b>{{ logCommand(traceLog) }}</b>
              </div>
              <div class="detail-row">
                <span>设备</span>
                <b>{{ logDevice(traceLog) }}</b>
              </div>
              <div class="detail-row">
                <span>回采详情</span>
                <b>{{ logFeedback(traceLog) }}</b>
              </div>
              <div class="detail-row">
                <span>视频链接</span>
                <b class="mono break">{{ logClip(traceLog) || '暂无联动录像' }}</b>
              </div>
            </div>
          </div>

          <div class="trace-actions">
            <el-button type="primary" plain @click="notifyClip(traceLog)">查看联动录像</el-button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { store, syncAll, houseOptions } from '../store'
import { api } from '../api'
import {
  ruleStateMap,
  priorityMap,
  resultMap,
  sourceMap,
  fmtTime,
  tempState
} from '../utils/format'

const OP_LABEL = { '>=': '≥', '<=': '≤', '>': '>', '<': '<' }
const ACTION_LABEL = { START: '启动', STOP: '停止' }

const chain = [
  { title: '规则配置', desc: '策略唯一标准', icon: 'Operation' },
  { title: '状态感知', desc: '传感数据采集', icon: 'DataLine' },
  { title: '自动决策', desc: '防抖 + 分级仲裁', icon: 'Cpu' },
  { title: '指令执行', desc: '统一设备寻址', icon: 'Promotion' },
  { title: '结果校验', desc: '回采比对确认', icon: 'CircleCheck' },
  { title: '异常兜底', desc: '故障切换备用', icon: 'FirstAidKit' },
  { title: '可视化归档', desc: '日志与录像留痕', icon: 'VideoCamera' }
]

const engineRunning = computed(() => !!store.engine?.running)
const enabledCount = computed(() => {
  const list = store.ruleStates.length ? store.ruleStates : store.rules
  return list.filter((r) => r.enabled).length
})
const debouncingCount = computed(
  () => store.ruleStates.filter((r) => r.state === 'DEBOUNCING').length
)
const activeCount = computed(
  () => store.ruleStates.filter((r) => r.active || r.state === 'RUNNING').length
)
const lockedCount = computed(() => store.autoHouses.filter((h) => h.locked).length)
const todayExecCount = computed(() => {
  const t = store.overview?.totals || {}
  return t.todayExecutions ?? t.executionsToday ?? t.autoExecutions ?? t.executions ?? store.logs.length
})

const houseList = computed(() => houseOptions())
const simHouseId = ref('')
const simMetric = ref('temperature')
const simValue = ref(29.5)
const simLoading = ref(false)

const simUnit = computed(() => houseList.value.find((h) => h.value === simHouseId.value))
const simCategory = computed(() => simUnit.value?.category || 'LIVESTOCK')
const simMax = computed(() => (simMetric.value === 'ph' ? 14 : 100))

const simMetricOptions = computed(() => {
  if (simCategory.value === 'AQUACULTURE') {
    return [
      { value: 'dissolvedOxygen', label: '溶解氧 (mg/L)' },
      { value: 'ph', label: 'pH' },
      { value: 'waterTemp', label: '水温 (℃)' }
    ]
  }
  if (simCategory.value === 'PLANTING') {
    return [
      { value: 'soilMoisture', label: '土壤水分 (%)' },
      { value: 'airTemp', label: '空气温度 (℃)' },
      { value: 'soilTemp', label: '土壤温度 (℃)' }
    ]
  }
  return [
    { value: 'temperature', label: '温度 (℃)' },
    { value: 'humidity', label: '湿度 (%)' },
    { value: 'ammonia', label: '氨气 (ppm)' }
  ]
})

const SIM_UNIT = {
  temperature: '℃',
  humidity: '%',
  ammonia: 'ppm',
  dissolvedOxygen: 'mg/L',
  ph: '',
  soilMoisture: '%',
  airTemp: '℃',
  waterTemp: '℃',
  soilTemp: '℃'
}

const SIM_PRESETS = {
  temperature: [
    { label: '29.5℃ 触发常规', value: 29.5 },
    { label: '31.5℃ 触发应急', value: 31.5, type: 'danger', plain: true },
    { label: '25.5℃ 恢复', value: 25.5, type: 'primary', plain: true }
  ],
  humidity: [
    { label: '82% 高湿', value: 82 },
    { label: '92% 超高湿应急', value: 92, type: 'danger', plain: true },
    { label: '55% 恢复', value: 55, type: 'primary', plain: true }
  ],
  ammonia: [
    { label: '26ppm 超标', value: 26 },
    { label: '36ppm 应急', value: 36, type: 'danger', plain: true },
    { label: '10ppm 恢复', value: 10, type: 'primary', plain: true }
  ],
  dissolvedOxygen: [
    { label: '3.8mg/L 缺氧', value: 3.8 },
    { label: '2.8mg/L 应急', value: 2.8, type: 'danger', plain: true },
    { label: '7.0mg/L 恢复', value: 7, type: 'primary', plain: true }
  ],
  ph: [
    { label: '6.4 偏酸', value: 6.4 },
    { label: '5.8 应急', value: 5.8, type: 'danger', plain: true },
    { label: '7.5 恢复', value: 7.5, type: 'primary', plain: true }
  ],
  soilMoisture: [
    { label: '58% 缺水', value: 58 },
    { label: '45% 严重缺水', value: 45, type: 'danger', plain: true },
    { label: '80% 恢复', value: 80, type: 'primary', plain: true }
  ],
  airTemp: [
    { label: '29℃ 偏高', value: 29 },
    { label: '32℃ 应急', value: 32, type: 'danger', plain: true },
    { label: '25℃ 恢复', value: 25, type: 'primary', plain: true }
  ],
  waterTemp: [
    { label: '30℃ 偏高', value: 30 },
    { label: '33℃ 应急', value: 33, type: 'danger', plain: true },
    { label: '25℃ 恢复', value: 25, type: 'primary', plain: true }
  ],
  soilTemp: [
    { label: '29℃ 偏高', value: 29 },
    { label: '33℃ 应急', value: 33, type: 'danger', plain: true },
    { label: '25℃ 恢复', value: 25, type: 'primary', plain: true }
  ]
}

const simPresets = computed(() => SIM_PRESETS[simMetric.value] || SIM_PRESETS.temperature)

watch(
  () => store.autoHouses,
  (list) => {
    if (!simHouseId.value && list?.length) simHouseId.value = list[0].houseId
  },
  { immediate: true }
)
watch(
  () => houseList.value,
  (list) => {
    if (!simHouseId.value && list?.length) simHouseId.value = list[0].value
  },
  { immediate: true }
)
watch(simCategory, () => {
  const first = simMetricOptions.value[0]
  if (first) {
    simMetric.value = first.value
    simValue.value = defaultSimValue(first.value)
  }
})
watch(simMetric, (metric) => {
  simValue.value = defaultSimValue(metric)
})

function defaultSimValue(metric) {
  const defaults = {
    temperature: 29.5,
    humidity: 82,
    ammonia: 26,
    dissolvedOxygen: 3.8,
    ph: 6.4,
    soilMoisture: 58,
    airTemp: 29,
    waterTemp: 30,
    soilTemp: 29
  }
  return defaults[metric] ?? 29.5
}

function formatSim(val) {
  const unit = SIM_UNIT[simMetric.value] ?? ''
  return `${Number(val).toFixed(1)}${unit}`
}

async function simulate(value) {
  if (!simHouseId.value) {
    ElMessage.warning('请先选择监控单元')
    return
  }
  if (value != null) simValue.value = value
  simLoading.value = true
  try {
    await api.auto.simulate({
      houseId: simHouseId.value,
      metric: simMetric.value,
      value: simValue.value
    })
    await syncAll()
    ElMessage.success('已下发模拟指标，等待规则防抖计时')
  } catch (e) {
    ElMessage.error(e.message || '模拟指标下发失败')
  } finally {
    simLoading.value = false
  }
}

function ruleOf(r) {
  return store.rules.find((x) => x.id === r.ruleId) || {}
}
function unitOf(r) {
  return r.metricUnit ?? (ruleOf(r).metric === 'humidity' ? '%' : '℃')
}
function opSymbol(r) {
  return OP_LABEL[ruleOf(r).operator] || '≥'
}
function num(v, digits = 1) {
  const n = Number(v)
  return v == null || Number.isNaN(n) ? '--' : n.toFixed(digits)
}
function pct(v) {
  return Math.max(0, Math.min(100, Math.round(Number(v) || 0)))
}
function stateMeta(r) {
  return ruleStateMap[r.state] || { label: r.stateName || r.state || '未知', type: 'info' }
}
function priorityMeta(r) {
  return priorityMap[r.priority] || { label: r.priorityName || '常规自动', type: 'primary' }
}
function isLive(r) {
  return r.state === 'DEBOUNCING' || r.state === 'RUNNING'
}
function progressColor(r) {
  if (r.state === 'RUNNING') return '#16a34a'
  if (r.state === 'DEBOUNCING') return '#f59e0b'
  return '#0d9488'
}
function valueColor(r) {
  const metric = r.metric || ruleOf(r).metric || 'temperature'
  if (['temperature', 'airTemp', 'waterTemp', 'soilTemp'].includes(metric)) {
    return tempState(r.currentValue).color
  }
  return '#0f766e'
}

function logTime(l) {
  return l?.time || l?.executedAt || l?.createdAt
}
function logTrigger(l) {
  return l?.triggerCondition || l?.triggerText || l?.condition || l?.trigger || '--'
}
function logCommand(l) {
  const action = l?.actionText || l?.action
  return l?.command || l?.detail || ACTION_LABEL[action] || action || '--'
}
function logDevice(l) {
  if (Array.isArray(l?.deviceNames) && l.deviceNames.length) return l.deviceNames.join('、')
  return l?.deviceName || l?.device || l?.deviceId || '--'
}
function logReason(l) {
  return l?.trigger || l?.reason || l?.triggerReason || '--'
}
function logFeedback(l) {
  return l?.detail || l?.feedback || l?.verifyDetail || '--'
}
function logClip(l) {
  return l?.clipUrl || l?.videoUrl || l?.clip || ''
}
function resultMeta(l) {
  return resultMap[l?.result] || { label: l?.result || '未知', type: 'info' }
}
function sourceLabel(l) {
  return sourceMap[l?.source] || l?.source || '--'
}

const drawerVisible = ref(false)
const traceLoading = ref(false)
const trace = ref(null)
const traceSteps = computed(() => trace.value?.steps || [])
const traceLog = computed(() => trace.value?.log || {})
const traceId = computed(() => traceLog.value.traceId || trace.value?.traceId || '--')
const traceDuration = computed(
  () => traceLog.value.elapsedMs ?? traceLog.value.durationMs ?? trace.value?.elapsedMs ?? '--'
)

async function openTrace(row) {
  if (row?.id == null) return
  drawerVisible.value = true
  traceLoading.value = true
  trace.value = null
  try {
    const res = await api.auto.trace(row.id)
    trace.value = res || null
  } catch (e) {
    ElMessage.error(e.message || '全链路追溯加载失败')
    trace.value = null
  } finally {
    traceLoading.value = false
  }
}

function stepColor(status) {
  if (status === 'ok') return '#16a34a'
  if (status === 'warn') return '#f59e0b'
  if (status === 'error') return '#e11d48'
  return '#94a3b8'
}

function notifyClip(row) {
  const url = logClip(row)
  if (!url) {
    ElMessage.info('本次动作暂无联动录像')
    return
  }
  ElMessage({ type: 'success', message: `联动录像为模拟地址：${url}`, duration: 4000 })
}
</script>

<style scoped>
.offline-alert {
  margin-bottom: 14px;
}

.head-sync {
  color: var(--muted);
  font-size: 12px;
}

.engine-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 13px 18px;
  margin-bottom: 14px;
}

.engine-left {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-2);
  flex-wrap: wrap;
}

.engine-right {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  flex: none;
}

.bar-sep {
  width: 1px;
  height: 12px;
  background: var(--line);
}

.pulse {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #94a3b8;
  box-shadow: 0 0 0 3px rgba(148, 163, 184, 0.16);
}

.pulse.on {
  background: var(--ok);
  animation: pulse 1.6s ease-out infinite;
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(22, 163, 74, 0.4);
  }
  70% {
    box-shadow: 0 0 0 8px rgba(22, 163, 74, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(22, 163, 74, 0);
  }
}

.kpi-block {
  margin-bottom: 14px;
}

.chain-card {
  margin-bottom: 18px;
}

.chain-sub {
  font-size: 12px;
}

.chain {
  display: flex;
  align-items: center;
}

.chain-item {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.chain-node {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 12px 4px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: linear-gradient(180deg, #f9fcfc, #f1f7f6);
}

.chain-medal {
  position: relative;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  color: var(--brand);
  font-size: 17px;
  background: #fff;
  border: 1px solid #cfe7e3;
  box-shadow: 0 4px 10px rgba(13, 148, 136, 0.12);
}

.chain-medal em {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 17px;
  height: 17px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 10px;
  font-style: normal;
  color: #fff;
  background: var(--brand);
}

.chain-node b {
  font-size: 12.5px;
  white-space: nowrap;
}

.chain-node span {
  max-width: 100%;
  font-size: 10.5px;
  color: var(--muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chain-arrow {
  flex: none;
  margin: 0 4px;
  color: #b6c9d2;
  font-size: 14px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 2px 0 10px;
  font-size: 12px;
}

.rule-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.rule-card {
  padding: 15px 16px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}

.rule-card.live {
  border-color: #99d6cd;
  box-shadow: 0 0 0 1px rgba(13, 148, 136, 0.18), 0 8px 22px rgba(15, 118, 110, 0.12);
  animation: breathe 2.4s ease-in-out infinite;
}

@keyframes breathe {
  0%,
  100% {
    box-shadow: 0 0 0 1px rgba(13, 148, 136, 0.16), 0 6px 16px rgba(15, 118, 110, 0.1);
  }
  50% {
    box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.16), 0 10px 26px rgba(15, 118, 110, 0.18);
  }
}

.rule-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.rule-title {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.rule-title b {
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rule-title span {
  font-size: 11.5px;
}

.rule-tags {
  display: flex;
  gap: 6px;
  flex: none;
}

.rule-value {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 12px;
}

.rule-value .current {
  font-size: 24px;
  font-weight: 700;
  line-height: 1;
}

.rule-value .threshold {
  font-size: 12.5px;
  color: var(--muted);
}

.cond-tag {
  margin-left: auto;
}

.rule-progress {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 13px;
  font-size: 11.5px;
}

.debounce-bar {
  flex: 1;
  min-width: 50px;
}

.rule-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px dashed var(--line);
  font-size: 11.5px;
  color: var(--muted);
}

.rule-meta b {
  color: var(--ink-2);
  font-weight: 600;
}

.empty-block {
  margin-bottom: 18px;
  background: var(--card);
  border: 1px dashed var(--line);
  border-radius: 14px;
}

.sim-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 14px;
  margin-bottom: 18px;
}

.sim-form {
  margin-bottom: 4px;
}

.slider-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  width: 100%;
}

.slider-wrap :deep(.el-slider) {
  flex: 1;
}

.temp-badge {
  flex: none;
  min-width: 66px;
  padding: 3px 8px;
  text-align: center;
  font-weight: 700;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 7px;
}

.quick-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-left: 76px;
}

.mech-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.mech-item {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.mech-item .dot {
  margin-top: 5px;
  flex: none;
}

.mech-item b {
  font-size: 13px;
}

.mech-item p {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--muted);
}

.logs-card {
  margin-bottom: 8px;
}

.table-body {
  padding-top: 12px;
}

.log-table :deep(.el-table__row) {
  cursor: pointer;
}

.trace {
  min-height: 240px;
}

.trace-top {
  display: grid;
  grid-template-columns: 1.4fr 1.1fr 0.9fr 0.8fr;
  gap: 10px;
  padding: 12px 14px;
  margin-bottom: 18px;
  background: #f7fafb;
  border: 1px solid var(--line);
  border-radius: 10px;
}

.trace-top-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.trace-top-item span {
  font-size: 11px;
  color: var(--muted);
}

.trace-top-item b {
  font-size: 12.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.trace-section {
  margin-bottom: 18px;
}

.trace-label {
  margin-bottom: 10px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-2);
}

.trace-timeline {
  padding-left: 4px;
}

.step-card {
  padding: 8px 11px;
  background: #f8fbfb;
  border: 1px solid var(--line);
  border-radius: 9px;
}

.step-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.step-head b {
  font-size: 12.5px;
}

.step-card p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--muted);
  word-break: break-all;
}

.detail-list {
  border: 1px solid var(--line);
  border-radius: 10px;
  overflow: hidden;
}

.detail-row {
  display: grid;
  grid-template-columns: 88px 1fr;
  gap: 10px;
  padding: 9px 12px;
  font-size: 12.5px;
  border-bottom: 1px solid var(--line);
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-row span {
  color: var(--muted);
}

.detail-row b {
  font-weight: 500;
  color: var(--ink-2);
  word-break: break-all;
}

.break {
  word-break: break-all;
}

.trace-actions {
  padding-top: 4px;
}

@media (max-width: 1400px) {
  .rule-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1100px) {
  .chain {
    flex-wrap: wrap;
    gap: 8px;
  }

  .chain-item {
    flex: 1 1 180px;
  }

  .chain-arrow {
    display: none;
  }

  .sim-grid {
    grid-template-columns: 1fr;
  }

  .quick-btns {
    padding-left: 0;
  }
}

@media (max-width: 900px) {
  .rule-grid {
    grid-template-columns: 1fr;
  }
}
</style>
