<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>设备故障告警</h2>
        <p>故障发现 · 分级通知 · 工单派发 · 恢复同步，全流程闭环留痕</p>
      </div>
      <span class="sync-tip">
        <i class="dot" :class="store.backendOnline ? 'ok' : 'bad'" />
        数据同步 {{ store.lastSync || '--:--:--' }}
      </span>
    </div>

    <div class="kpi-grid">
      <div class="kpi">
        <div class="kpi-label">待处理</div>
        <div class="kpi-value mono danger">{{ counts.open }}</div>
        <div class="kpi-foot">OPEN · 需值班确认</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">已确认</div>
        <div class="kpi-value mono warn">{{ counts.ack }}</div>
        <div class="kpi-foot">ACK · 处理中</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">已恢复</div>
        <div class="kpi-value mono ok">{{ counts.resolved }}</div>
        <div class="kpi-foot">RESOLVED · 状态回采同步</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日新增</div>
        <div class="kpi-value mono">{{ counts.today }}</div>
        <div class="kpi-foot">含恢复类事件</div>
      </div>
    </div>

    <div class="card list-card">
      <div class="card-head">
        <div class="card-title">告警列表</div>
        <div class="filters">
          <el-select v-model="statusFilter" placeholder="全部状态" clearable size="small" class="f-select">
            <el-option
              v-for="(item, key) in alarmStatusMap"
              :key="key"
              :label="item.label"
              :value="key"
            />
          </el-select>
          <el-select v-model="levelFilter" placeholder="全部级别" clearable size="small" class="f-select">
            <el-option
              v-for="(item, key) in alarmLevelMap"
              :key="key"
              :label="item.label"
              :value="key"
            />
          </el-select>
          <el-input
            v-model="keyword"
            placeholder="搜索设备 / 单元 / 内容"
            clearable
            size="small"
            class="f-input"
            :prefix-icon="Search"
          />
          <el-button size="small" :loading="store.syncing" @click="refresh">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>
      </div>
      <div class="card-body">
        <el-table
          :data="filtered"
          row-key="id"
          :max-height="520"
          class="alarm-table"
          @row-click="openDetail"
        >
          <el-table-column label="时间" width="150">
            <template #default="{ row }">
              <span class="mono">{{ fmtTime(alarmTime(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="监控单元" width="120">
            <template #default="{ row }">
              <span>{{ row.houseName || row.houseId || '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="设备" width="130" show-overflow-tooltip>
            <template #default="{ row }">{{ row.deviceName || row.deviceId || '--' }}</template>
          </el-table-column>
          <el-table-column label="级别" width="88">
            <template #default="{ row }">
              <el-tag size="small" :type="levelOf(row).type" effect="light">
                {{ levelOf(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="112">
            <template #default="{ row }">
              <el-tag v-if="isRecover(row)" size="small" type="success" effect="plain">故障恢复</el-tag>
              <span v-else class="type-text">{{ typeLabel(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="告警内容" min-width="230" show-overflow-tooltip>
            <template #default="{ row }">
              <span :class="{ 'recover-text': isRecover(row) }">{{ row.message || row.content || '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="通知渠道" width="152">
            <template #default="{ row }">
              <div class="channel-cell">
                <el-tag
                  v-for="(c, i) in channelsOf(row)"
                  :key="i"
                  size="small"
                  type="info"
                  effect="plain"
                  class="channel-tag"
                >
                  {{ c }}
                </el-tag>
                <span v-if="!channelsOf(row).length" class="muted">--</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="工单号" width="132">
            <template #default="{ row }">
              <span class="mono wo-no">{{ workorderNo(row) || '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="92">
            <template #default="{ row }">
              <el-tag size="small" :type="statusOf(row).type" effect="light">
                {{ statusOf(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="196" fixed="right">
            <template #default="{ row }">
              <el-button
                v-if="row.status === 'OPEN'"
                link
                type="primary"
                size="small"
                :loading="busy === row.id + ':ack'"
                @click.stop="ack(row)"
              >
                确认
              </el-button>
              <el-button
                v-if="!isRecover(row) && !workorderNo(row)"
                link
                type="warning"
                size="small"
                :loading="busy === row.id + ':wo'"
                @click.stop="createWorkorder(row)"
              >
                生成工单
              </el-button>
              <el-button
                v-if="row.status !== 'RESOLVED'"
                link
                type="success"
                size="small"
                :loading="busy === row.id + ':rs'"
                @click.stop="resolve(row)"
              >
                恢复
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无告警数据，设备运行平稳" :image-size="96" />
          </template>
        </el-table>
      </div>
    </div>

    <el-drawer
      v-model="drawer"
      size="460px"
      append-to-body
      :with-header="true"
      @closed="detailId = null"
    >
      <template #header>
        <div class="drawer-head">
          <span class="drawer-title">{{ detailAlarm?.message || detailAlarm?.content || '告警详情' }}</span>
          <div v-if="detailAlarm" class="drawer-tags">
            <el-tag size="small" :type="levelOf(detailAlarm).type" effect="light">
              {{ levelOf(detailAlarm).label }}
            </el-tag>
            <el-tag size="small" :type="statusOf(detailAlarm).type" effect="plain">
              {{ statusOf(detailAlarm).label }}
            </el-tag>
          </div>
        </div>
      </template>

      <div v-if="detailAlarm" class="drawer-body">
        <div class="info-grid">
          <div class="info-item"><span>产生时间</span><b class="mono">{{ fmtFull(alarmTime(detailAlarm)) }}</b></div>
          <div class="info-item"><span>所属单元</span><b>{{ detailAlarm.houseName || detailAlarm.houseId || '--' }}</b></div>
          <div class="info-item"><span>关联设备</span><b>{{ detailAlarm.deviceName || detailAlarm.deviceId || '--' }}</b></div>
          <div class="info-item"><span>告警类型</span><b>{{ isRecover(detailAlarm) ? '故障恢复' : typeLabel(detailAlarm) }}</b></div>
          <div class="info-item"><span>工单号</span><b class="mono">{{ workorderNo(detailAlarm) || '未生成' }}</b></div>
          <div class="info-item"><span>当前状态</span><b>{{ statusOf(detailAlarm).label }}</b></div>
        </div>

        <div class="section">
          <div class="section-title">完整告警内容</div>
          <div class="message-box" :class="{ recover: isRecover(detailAlarm) }">
            {{ detailAlarm.message || detailAlarm.content || '--' }}
          </div>
        </div>

        <div class="section">
          <div class="section-title">通知渠道</div>
          <div class="channel-cell">
            <el-tag
              v-for="(c, i) in channelsOf(detailAlarm)"
              :key="i"
              size="small"
              type="info"
              effect="plain"
              class="channel-tag"
            >
              {{ c }}
            </el-tag>
            <span v-if="!channelsOf(detailAlarm).length" class="muted">未配置通知渠道</span>
          </div>
        </div>

        <div class="section">
          <div class="section-title">处置时间线</div>
          <el-timeline class="timeline">
            <el-timeline-item :timestamp="fmtFull(alarmTime(detailAlarm))" placement="top" color="#e11d48">
              <div class="tl-title">告警产生</div>
              <div class="tl-sub">{{ detailAlarm.message || '设备异常被监测到' }}</div>
            </el-timeline-item>
            <el-timeline-item
              :timestamp="ackTimeOf(detailAlarm) ? fmtFull(ackTimeOf(detailAlarm)) : '待确认'"
              placement="top"
              :color="ackTimeOf(detailAlarm) ? '#f59e0b' : '#cbd5e1'"
            >
              <div class="tl-title">值班确认</div>
              <div class="tl-sub">
                {{ ackTimeOf(detailAlarm) ? '已由值班人员确认并开始处置' : '尚未确认，等待值班响应' }}
              </div>
            </el-timeline-item>
            <el-timeline-item
              :timestamp="woTimeOf(detailAlarm) ? fmtFull(woTimeOf(detailAlarm)) : '待生成'"
              placement="top"
              :color="workorderNo(detailAlarm) ? '#3b82f6' : '#cbd5e1'"
            >
              <div class="tl-title">工单派发</div>
              <div class="tl-sub">
                {{ workorderNo(detailAlarm) ? `工单 ${workorderNo(detailAlarm)} 已派发现场` : '暂未生成维修工单' }}
              </div>
            </el-timeline-item>
            <el-timeline-item
              :timestamp="resolveTimeOf(detailAlarm) ? fmtFull(resolveTimeOf(detailAlarm)) : '待恢复'"
              placement="top"
              :color="resolveTimeOf(detailAlarm) ? '#16a34a' : '#cbd5e1'"
            >
              <div class="tl-title">故障恢复</div>
              <div class="tl-sub">
                {{ resolveTimeOf(detailAlarm) ? '设备状态回采正常，告警闭环归档' : '等待设备恢复并回采校验' }}
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { store, syncAll } from '../store'
import {
  alarmLevelMap,
  alarmStatusMap,
  fmtFull,
  fmtTime
} from '../utils/format'

const statusFilter = ref('')
const levelFilter = ref('')
const keyword = ref('')
const drawer = ref(false)
const detailId = ref(null)
const busy = ref('')

const ALARM_TYPE = {
  FAULT: '设备故障',
  RECOVER: '故障恢复',
  OFFLINE: '设备离线',
  HIGH_TEMP: '高温告警',
  OVER_TEMP: '超温告警',
  SENSOR: '传感器异常'
}

const CHANNEL = {
  SMS: '短信',
  APP: 'APP 推送',
  WECHAT: '微信',
  EMAIL: '邮件',
  PHONE: '电话',
  DINGTALK: '钉钉'
}

const alarms = computed(() => store.alarms || [])

const counts = computed(() => {
  const list = alarms.value
  return {
    open: list.filter((a) => a.status === 'OPEN').length,
    ack: list.filter((a) => a.status === 'ACK').length,
    resolved: list.filter((a) => a.status === 'RESOLVED').length,
    today: list.filter((a) => isToday(alarmTime(a))).length
  }
})

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return alarms.value.filter((a) => {
    if (statusFilter.value && a.status !== statusFilter.value) return false
    if (levelFilter.value && a.level !== levelFilter.value) return false
    if (kw) {
      const text = `${a.deviceName || ''} ${a.houseName || ''} ${a.message || a.content || ''} ${a.deviceId || ''}`.toLowerCase()
      if (!text.includes(kw)) return false
    }
    return true
  })
})

const detailAlarm = computed(() => {
  if (!detailId.value) return null
  return alarms.value.find((a) => a.id === detailId.value) || null
})

function alarmTime(a) {
  return a?.time || a?.createdAt || a?.createdTime || ''
}

function ackTimeOf(a) {
  return a?.ackAt || a?.ackTime || a?.ackedAt || ''
}

function woTimeOf(a) {
  return a?.workorderAt || a?.workOrderTime || a?.workorderTime || ''
}

function resolveTimeOf(a) {
  return a?.resolvedAt || a?.resolveTime || a?.recoveredAt || ''
}

function isToday(value) {
  if (!value) return false
  const text = String(value)
  const now = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const ymd = `${now.getFullYear()}-${p(now.getMonth() + 1)}-${p(now.getDate())}`
  if (/^\d{4}-\d{2}-\d{2}/.test(text)) return text.slice(0, 10) === ymd
  if (/^\d{2}-\d{2}/.test(text)) return text.slice(0, 5) === ymd.slice(5)
  const parsed = new Date(text.replace(' ', 'T'))
  return !Number.isNaN(parsed.getTime()) && parsed.toDateString() === now.toDateString()
}

function levelOf(a) {
  return alarmLevelMap[a?.level] || { label: a?.level || '提示', type: 'info' }
}

function statusOf(a) {
  return alarmStatusMap[a?.status] || { label: a?.status || '未知', type: 'info' }
}

function isRecover(a) {
  return a?.type === 'RECOVER' || a?.recover === true || a?.status === 'RECOVER'
}

function typeLabel(a) {
  if (!a) return '--'
  return a.typeName || ALARM_TYPE[a.type] || a.type || '设备告警'
}

function workorderNo(a) {
  if (!a) return ''
  return a.workorderNo || a.workOrderNo || a.workorder?.no || a.workOrder?.orderNo || ''
}

function channelsOf(a) {
  if (!a) return []
  const raw = a.channels || a.notifyChannels || []
  if (!Array.isArray(raw)) return []
  return raw
    .map((c) => {
      if (typeof c === 'string') return CHANNEL[c] || c
      const key = c?.channel || c?.type || c?.name
      return key ? CHANNEL[key] || key : ''
    })
    .filter(Boolean)
}

function openDetail(row) {
  detailId.value = row.id
  drawer.value = true
}

function refresh() {
  syncAll()
}

async function ack(row) {
  busy.value = row.id + ':ack'
  try {
    await api.alarms.ack(row.id)
    ElMessage.success('告警已确认，进入处置流程')
    await syncAll()
  } catch (e) {
    ElMessage.error(e.message || '确认失败')
  } finally {
    busy.value = ''
  }
}

async function createWorkorder(row) {
  busy.value = row.id + ':wo'
  try {
    const res = await api.alarms.workorder(row.id)
    const no = res?.workorderNo || res?.workOrderNo || res?.no || ''
    ElMessage.success(no ? `工单 ${no} 已生成并派发` : '维修工单已生成并派发')
    await syncAll()
  } catch (e) {
    ElMessage.error(e.message || '工单生成失败')
  } finally {
    busy.value = ''
  }
}

async function resolve(row) {
  try {
    await ElMessageBox.confirm(
      `确认「${row.deviceName || row.deviceId || '该设备'}」故障已恢复？确认后将同步设备状态并归档告警。`,
      '故障恢复确认',
      { confirmButtonText: '确认恢复', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  busy.value = row.id + ':rs'
  try {
    await api.alarms.resolve(row.id)
    ElMessage.success('告警已恢复，设备状态已同步')
    await syncAll()
  } catch (e) {
    ElMessage.error(e.message || '恢复操作失败')
  } finally {
    busy.value = ''
  }
}
</script>

<style scoped>
.sync-tip {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  color: var(--muted);
}

.kpi-value.ok {
  color: var(--ok);
}

.kpi-value.warn {
  color: var(--warn);
}

.kpi-value.danger {
  color: var(--danger);
}

.list-card {
  margin-top: 14px;
}

.filters {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.f-select {
  width: 116px;
}

.f-input {
  width: 190px;
}

.alarm-table :deep(.el-table__row) {
  cursor: pointer;
}

.type-text {
  font-size: 12px;
  color: var(--ink-2);
}

.recover-text {
  color: #15803d;
}

.channel-cell {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.channel-tag {
  margin-right: 0;
}

.wo-no {
  font-size: 12px;
  color: #475569;
}

.drawer-head {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-right: 24px;
}

.drawer-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.45;
  color: var(--ink);
}

.drawer-tags {
  display: flex;
  gap: 6px;
}

.drawer-body {
  padding-bottom: 18px;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 14px;
  padding: 14px;
  border-radius: 10px;
  background: #f7fafb;
  border: 1px solid var(--line);
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.info-item span {
  font-size: 11px;
  color: var(--muted);
}

.info-item b {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  word-break: break-all;
}

.section {
  margin-top: 18px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 9px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
}

.section-title::before {
  content: '';
  width: 3px;
  height: 12px;
  border-radius: 2px;
  background: linear-gradient(180deg, var(--brand-2), #14b8a6);
}

.message-box {
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-2);
  background: #fff7f8;
  border: 1px solid #fde0e5;
}

.message-box.recover {
  background: #f4fbf6;
  border-color: #d5eedd;
}

.timeline {
  padding-left: 2px;
}

.timeline :deep(.el-timeline-item__timestamp) {
  font-size: 11px;
  color: var(--muted);
}

.tl-title {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
}

.tl-sub {
  margin-top: 3px;
  font-size: 11.5px;
  line-height: 1.5;
  color: var(--muted);
}

@media (max-width: 900px) {
  .card-head {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }
}
</style>
