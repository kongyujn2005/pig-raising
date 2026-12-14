<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>设备远程控制</h2>
        <p>人工接管通道 · 指令下发即锁定该监控单元自动调控，解除后自动恢复</p>
      </div>
      <div class="head-right">
        <el-tag v-if="selectedUnit?.categoryName" size="small" effect="light">
          {{ selectedUnit.categoryName }}
        </el-tag>
        <el-tag v-if="selectedUnit?.speciesName" size="small" type="success" effect="plain">
          {{ selectedUnit.speciesName }}
        </el-tag>
        <el-select v-model="houseId" filterable style="width: 230px">
          <el-option
            v-for="h in houses"
            :key="h.value"
            :label="`${h.label}（${h.speciesName || ''}）`"
            :value="h.value"
          />
        </el-select>
      </div>
    </div>

    <div class="arbitration">
      <el-icon class="arb-icon"><InfoFilled /></el-icon>
      <b>指令仲裁优先级</b>
      <span class="rank top">人工控制</span>
      <i class="chev">›</i>
      <span class="rank">应急自动</span>
      <i class="chev">›</i>
      <span class="rank">常规自动</span>
      <span class="arb-desc">人工指令最高优先；下发后该监控单元自动规则进入锁定暂停，解除锁定后按优先级重新接管。</span>
    </div>

    <div v-if="lockedHouses.length" class="lock-wrap">
      <div v-for="h in lockedHouses" :key="h.houseId" class="lock-card">
        <div class="lock-main">
          <span class="lock-title">
            <el-icon><Lock /></el-icon>
            {{ h.houseName || h.houseId }} 已被人工锁定
          </span>
          <span class="lock-meta">
            锁定人 {{ operatorOf(h) }} · {{ fmtFull(lockTimeOf(h)) }} · 原因 {{ reasonOf(h) }}
          </span>
        </div>
        <el-button
          size="small"
          type="warning"
          plain
          :loading="unlocking === h.houseId"
          @click="unlock(h)"
        >
          解除锁定
        </el-button>
      </div>
    </div>

    <div class="card">
      <div class="card-head op-head">
        <div class="card-title">人工操作台</div>
        <div class="opbar">
          <div class="op-field">
            <span>操作人</span>
            <el-input v-model="operator" size="small" class="op-operator" />
          </div>
          <div class="op-field">
            <span>原因</span>
            <el-input v-model="reason" size="small" class="op-reason" />
          </div>
          <el-button
            type="success"
            size="small"
            :disabled="!selection.length || submitting"
            @click="batch('START')"
          >
            <el-icon><VideoPlay /></el-icon>
            批量启动
          </el-button>
          <el-button
            type="danger"
            size="small"
            plain
            :disabled="!selection.length || submitting"
            @click="batch('STOP')"
          >
            <el-icon><VideoPause /></el-icon>
            批量停止
          </el-button>
        </div>
      </div>
      <div class="card-body">
        <el-table
          ref="tableRef"
          :data="devices"
          row-key="id"
          :max-height="392"
          @selection-change="onSelection"
        >
          <el-table-column type="selection" width="44" :selectable="selectable" />
          <el-table-column label="设备名" min-width="160">
            <template #default="{ row }">
              <div class="cell-dev">
                <span class="name">{{ row.name || row.id }}</span>
                <span class="sub">{{ row.location || row.position || '--' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="92">
            <template #default="{ row }">
              {{ deviceTypeMap[row.type] || row.type || '其他' }}
            </template>
          </el-table-column>
          <el-table-column label="所属单元" width="116">
            <template #default="{ row }">{{ row.houseName || houseName || '--' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="statusOf(row).type" effect="light">
                {{ statusOf(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="运行状态" width="100">
            <template #default="{ row }">
              <span class="run-state" :class="runningOf(row) ? 'on' : 'off'">
                <i class="dot" :class="runningOf(row) ? 'ok' : 'idle'" />
                {{ runningOf(row) ? '运行中' : '已停止' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="档位" width="116">
            <template #default="{ row }">
              <el-select
                v-if="row.type === 'FAN'"
                :model-value="levelOf(row)"
                size="small"
                class="level-select"
                :disabled="!operable(row)"
                @update:model-value="(v) => setLevel(row, v)"
              >
                <el-option :value="1" label="1 档" />
                <el-option :value="2" label="2 档" />
              </el-select>
              <span v-else class="mono muted">{{ row.level != null ? row.level + ' 档' : '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="电流" width="96">
            <template #default="{ row }">
              <span class="mono">{{ fmtCurrent(row.current) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="104" fixed="right">
            <template #default="{ row }">
              <el-button
                size="small"
                :type="runningOf(row) ? 'danger' : 'success'"
                plain
                :loading="busyId === row.id"
                :disabled="!operable(row)"
                @click="toggle(row)"
              >
                {{ runningOf(row) ? '停止' : '启动' }}
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="当前监控单元暂无可控设备" :image-size="80" />
          </template>
        </el-table>
        <div v-if="selection.length" class="selection-tip">
          已选择 <b class="mono">{{ selection.length }}</b> 台设备
          <span class="muted">· 批量指令将统一携带所选档位</span>
        </div>
      </div>
    </div>

    <div class="card log-card">
      <div class="card-head">
        <div class="card-title">人工操作记录</div>
        <span class="muted mini">仅展示 source = MANUAL 的人工下发记录</span>
      </div>
      <div class="card-body">
        <el-table
          :data="manualLogs"
          size="small"
          :max-height="300"
          empty-text="暂无人工操作记录"
        >
          <el-table-column label="时间" width="150">
            <template #default="{ row }">
              <span class="mono">{{ fmtTime(row.time || row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="单元" width="116">
            <template #default="{ row }">{{ row.houseName || '--' }}</template>
          </el-table-column>
          <el-table-column label="动作" width="90">
            <template #default="{ row }">
              <span class="action-tag" :class="row.action === 'STOP' ? 'stop' : 'start'">
                {{ actionLabel(row.action) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="设备" min-width="130">
            <template #default="{ row }">{{ row.deviceName || '--' }}</template>
          </el-table-column>
          <el-table-column label="结果" width="104">
            <template #default="{ row }">
              <el-tag size="small" :type="resultMap[row.result]?.type || 'info'" effect="plain">
                {{ resultMap[row.result]?.label || row.result || '--' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="详情" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ row.detail || '--' }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'
import { api } from '../api'
import { houseOptions, store, syncAll } from '../store'
import { deviceStatusMap, deviceTypeMap, fmtFull, fmtTime, resultMap } from '../utils/format'

const houseId = ref('')
const route = useRoute()
const operator = ref('张工')
const reason = ref('现场巡检人工接管')
const tableRef = ref(null)
const selection = ref([])
const levelDraft = reactive({})
const busyId = ref('')
const submitting = ref(false)
const unlocking = ref('')

const houses = computed(() => houseOptions())
const selectedUnit = computed(() => houses.value.find((h) => h.value === houseId.value))

const houseName = computed(() => {
  const opt = houses.value.find((h) => h.value === houseId.value)
  return opt ? opt.label : ''
})

const allDevices = computed(() =>
  store.snapshot?.devices?.length ? store.snapshot.devices : store.devices || []
)

const devices = computed(() => allDevices.value.filter((d) => d.houseId === houseId.value))

const lockedHouses = computed(() => (store.control?.houses || []).filter((h) => h.locked))

const manualLogs = computed(() =>
  (store.logs || []).filter((l) => l.source === 'MANUAL').slice(0, 40)
)

function statusOf(d) {
  return deviceStatusMap[d.status] || { label: d.status || '未知', type: 'info' }
}

function runningOf(d) {
  if (d.running === true || d.running === 1) return true
  if (d.running === false || d.running === 0) return false
  return d.runStatus === 'RUNNING' || d.runState === 'RUNNING'
}

function operable(d) {
  return d.status !== 'FAULT' && d.status !== 'OFFLINE'
}

function selectable(d) {
  return operable(d)
}

function levelOf(d) {
  return levelDraft[d.id] ?? d.level ?? 1
}

function setLevel(d, v) {
  levelDraft[d.id] = v
}

function fmtCurrent(v) {
  if (v == null || v === '') return '--'
  const n = Number(v)
  return Number.isFinite(n) ? `${n.toFixed(2)} A` : '--'
}

function actionLabel(action) {
  return { START: '启动', STOP: '停止' }[action] || action || '--'
}

function operatorOf(h) {
  return h.lockedBy || h.lockOperator || h.operator || '--'
}

function lockTimeOf(h) {
  return h.lockedAt || h.lockedTime || h.lockTime || h.time || ''
}

function reasonOf(h) {
  return h.lockReason || h.reason || '--'
}

function onSelection(rows) {
  selection.value = rows
}

function pickLevel(ids) {
  for (const id of ids) {
    const d = allDevices.value.find((x) => x.id === id)
    if (d && d.type === 'FAN') return levelOf(d)
  }
  return 1
}

async function submit(ids, action) {
  if (!ids.length) return
  const verb = action === 'START' ? '启动' : '停止'
  try {
    await ElMessageBox.confirm(
      `确认对「${houseName.value || '当前监控单元'}」的 ${ids.length} 台设备执行${verb}？人工指令优先级最高，下发后该单元自动调控将锁定暂停。`,
      '人工接管确认',
      { confirmButtonText: '确认下发', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  const payload = {
    deviceIds: ids,
    action,
    operator: operator.value || '张工',
    reason: reason.value || '现场巡检人工接管'
  }
  if (action === 'START') payload.level = pickLevel(ids)

  submitting.value = true
  busyId.value = ids.length === 1 ? ids[0] : ''
  try {
    await api.control.manual(payload)
    ElMessage.success('已人工接管，该监控单元自动调控已暂停')
    tableRef.value?.clearSelection()
    selection.value = []
    await syncAll()
  } catch (e) {
    ElMessage.error(e.message || '指令下发失败')
  } finally {
    submitting.value = false
    busyId.value = ''
  }
}

function batch(action) {
  submit(selection.value.map((d) => d.id), action)
}

function toggle(row) {
  submit([row.id], runningOf(row) ? 'STOP' : 'START')
}

async function unlock(h) {
  try {
    await ElMessageBox.confirm(
      `确认解除「${h.houseName || h.houseId}」的人工锁定？解除后自动规则将按优先级恢复接管。`,
      '解除锁定',
      { confirmButtonText: '解除锁定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  unlocking.value = h.houseId
  try {
    await api.control.unlock({ houseId: h.houseId, operator: operator.value || '张工' })
    ElMessage.success('已解除人工锁定，自动规则恢复接管')
    await syncAll()
  } catch (e) {
    ElMessage.error(e.message || '解除锁定失败')
  } finally {
    unlocking.value = ''
  }
}

watch(
  houses,
  (list) => {
    const wanted = route.query.houseId
    if (wanted && list.some((h) => h.value === wanted)) {
      if (houseId.value !== wanted) houseId.value = wanted
      return
    }
    if (!houseId.value && list.length) houseId.value = list[0].value
  },
  { immediate: true }
)

watch(
  () => route.query.houseId,
  (wanted) => {
    if (wanted && houses.value.some((h) => h.value === wanted)) houseId.value = wanted
  }
)
</script>

<style scoped>
.head-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.arbitration {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 14px;
  border-radius: 10px;
  border: 1px solid #d7ece8;
  background: linear-gradient(90deg, #f1faf8, #f8fcfb);
  font-size: 12.5px;
  color: var(--ink-2);
}

.arb-icon {
  color: var(--brand);
  font-size: 15px;
}

.rank {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 11.5px;
  color: #4b5e70;
  background: #e8f1f3;
  border: 1px solid #dbe7ee;
}

.rank.top {
  color: #fff;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  border-color: transparent;
  box-shadow: 0 3px 10px rgba(13, 148, 136, 0.28);
}

.chev {
  font-style: normal;
  color: #9db4c4;
}

.arb-desc {
  color: var(--muted);
  font-size: 11.5px;
}

.lock-wrap {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 14px;
}

.lock-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 14px;
  border-radius: 10px;
  border: 1px solid #fde3c2;
  background: linear-gradient(90deg, #fffaef, #fffdf7);
}

.lock-main {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.lock-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #92400e;
}

.lock-meta {
  font-size: 11.5px;
  color: #a16207;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.op-head {
  flex-wrap: wrap;
  gap: 10px;
}

.opbar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.op-field {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--muted);
}

.op-operator {
  width: 96px;
}

.op-reason {
  width: 190px;
}

.cell-dev {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.cell-dev .name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink);
}

.cell-dev .sub {
  font-size: 11px;
  color: var(--muted);
}

.run-state {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
}

.run-state.on {
  color: var(--ok);
}

.run-state.off {
  color: #94a3b8;
}

.level-select {
  width: 82px;
}

.selection-tip {
  margin-top: 10px;
  font-size: 12px;
  color: var(--brand);
}

.selection-tip .muted {
  font-size: 11.5px;
}

.log-card {
  margin-top: 14px;
}

.action-tag {
  display: inline-block;
  padding: 0 8px;
  line-height: 20px;
  border-radius: 5px;
  font-size: 11.5px;
}

.action-tag.start {
  color: #0f766e;
  background: #e6f4f1;
}

.action-tag.stop {
  color: #9f1239;
  background: #fff1f4;
}

.mini {
  font-size: 12px;
}

@media (max-width: 900px) {
  .page-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
