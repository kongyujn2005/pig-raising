<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>设备台账管理</h2>
        <p>统一设备身份体系与资产底座，支撑监测、控制、告警与联动</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>新增设备</span>
      </el-button>
    </div>

    <el-alert
      class="ledger-tip"
      type="info"
      :closable="false"
      show-icon
      title="统一设备身份台账"
      description="台账是统一设备身份来源，未登记设备无法被联动模块控制；备用设备用于主设备故障时自动兜底。"
    />

    <div class="card filter-card">
      <div class="filter-bar">
        <el-select
          v-model="filters.category"
          placeholder="全部大类"
          clearable
          style="width: 140px"
          @change="filters.species = ''"
        >
          <el-option
            v-for="(label, value) in categoryMap"
            :key="value"
            :label="label"
            :value="value"
          />
        </el-select>
        <el-select v-model="filters.species" placeholder="全部品种" clearable style="width: 140px">
          <el-option v-for="s in speciesOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="filters.houseId" placeholder="全部监控单元" clearable style="width: 160px">
          <el-option v-for="h in houseList" :key="h.value" :label="h.label" :value="h.value" />
        </el-select>
        <el-select v-model="filters.type" placeholder="全部类型" clearable style="width: 130px">
          <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-input
          v-model="filters.keyword"
          placeholder="名称 / 设备ID / 安装位置"
          clearable
          style="width: 240px"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button @click="resetFilters">重置</el-button>
        <span class="filter-count muted">筛选结果 {{ filteredDevices.length }} 台</span>
      </div>
    </div>

    <div class="kpi-grid kpi-block">
      <div class="kpi">
        <div class="kpi-label">设备总数</div>
        <div class="kpi-value">{{ totalCount }}<small>台</small></div>
        <div class="kpi-foot">已登记的统一设备身份</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">在线设备</div>
        <div class="kpi-value">{{ onlineCount }}<small>台</small></div>
        <div class="kpi-foot">在线率 {{ onlineRate }}%</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">故障设备</div>
        <div class="kpi-value danger">{{ faultCount }}<small>台</small></div>
        <div class="kpi-foot">已上报告警并触发兜底</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">备用设备</div>
        <div class="kpi-value">{{ backupCount }}<small>台</small></div>
        <div class="kpi-foot">台账标记的备用风机</div>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-head">
        <div class="card-title">设备清单</div>
        <span class="muted">共 {{ store.devices.length }} 条台账记录</span>
      </div>
      <div class="card-body table-body">
        <el-table :data="filteredDevices" size="small" stripe row-key="id">
          <el-table-column label="设备ID" width="118">
            <template #default="{ row }">
              <span class="mono">{{ row.id }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="名称" min-width="140" show-overflow-tooltip />
          <el-table-column label="分类 / 品种" width="150">
            <template #default="{ row }">
              <div class="scope-cell">
                <span class="scope-cat">{{ row.categoryName || categoryMap[row.category] || '--' }}</span>
                <span class="scope-sp">{{ row.speciesName || row.species || '--' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="100">
            <template #default="{ row }">{{ typeLabel(row.type) }}</template>
          </el-table-column>
          <el-table-column label="配套传感器" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ sensorText(row) }}</template>
          </el-table-column>
          <el-table-column prop="houseName" label="监控单元" width="120" show-overflow-tooltip />
          <el-table-column label="安装位置" min-width="130" show-overflow-tooltip>
            <template #default="{ row }">{{ locationOf(row) }}</template>
          </el-table-column>
          <el-table-column label="协议" width="116">
            <template #default="{ row }">
              <span class="mono">{{ row.protocol || '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="额定参数" min-width="130" show-overflow-tooltip>
            <template #default="{ row }">{{ ratedText(row) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="92">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(row).type" effect="light">
                {{ statusMeta(row).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="备用映射" width="116" show-overflow-tooltip>
            <template #default="{ row }">{{ backupText(row) }}</template>
          </el-table-column>
          <el-table-column label="健康度" width="140">
            <template #default="{ row }">
              <el-progress
                :percentage="healthOf(row)"
                :stroke-width="8"
                :color="healthColor(healthOf(row))"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button
                v-if="row.status !== 'FAULT'"
                link
                type="warning"
                size="small"
                @click="injectFault(row)"
              >
                注入故障
              </el-button>
              <el-button v-else link type="success" size="small" @click="recoverDevice(row)">
                恢复
              </el-button>
              <el-button link type="danger" size="small" @click="removeDevice(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="80" description="暂无设备台账记录" />
          </template>
        </el-table>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑设备' : '新增设备'"
      width="680px"
      :close-on-click-modal="false"
      append-to-body
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="92px">
        <el-row :gutter="16">
          <el-col v-if="editingId" :span="24">
            <el-form-item label="设备ID">
              <el-input :model-value="String(editingId)" disabled />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="设备名称" prop="name">
              <el-input v-model="form.name" maxlength="30" placeholder="如：1# 主风机" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备类型" prop="type">
              <el-select v-model="form.type" style="width: 100%">
                <el-option
                  v-for="(label, value) in deviceTypeMap"
                  :key="value"
                  :label="label"
                  :value="value"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="所属单元" prop="houseId">
              <el-select v-model="form.houseId" style="width: 100%" @change="form.backupId = null">
                <el-option v-for="h in houseList" :key="h.value" :label="h.label" :value="h.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="安装位置" prop="location">
              <el-input v-model="form.location" maxlength="40" placeholder="如：单元东侧墙体" />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="所属分类">
              <el-input :model-value="formScope.categoryName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="种养品种">
              <el-input :model-value="formScope.speciesName" disabled />
            </el-form-item>
          </el-col>

          <el-col v-if="form.type === 'SENSOR'" :span="24">
            <el-form-item label="配套传感器">
              <el-select v-model="form.sensorCode" clearable placeholder="请选择传感器类型" style="width: 100%">
                <el-option label="多参数环境传感器" value="MULTI" />
                <el-option
                  v-for="s in sensorOptions"
                  :key="s.value"
                  :label="s.label + (s.unit ? '（' + s.unit + '）' : '')"
                  :value="s.value"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="通信协议" prop="protocol">
              <el-select v-model="form.protocol" style="width: 100%">
                <el-option label="Modbus TCP" value="Modbus TCP" />
                <el-option label="Modbus RTU" value="Modbus RTU" />
                <el-option label="MQTT" value="MQTT" />
                <el-option label="ONVIF" value="ONVIF" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="额定参数" prop="ratedPower">
              <el-input v-model="form.ratedPower" maxlength="40" placeholder="如：1.1kW / 380V" />
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="备用设备" prop="backupId">
              <el-select
                v-model="form.backupId"
                clearable
                placeholder="可选，同单元同类型设备"
                style="width: 100%"
              >
                <el-option
                  v-for="d in backupOptions"
                  :key="d.id"
                  :label="d.name + '（' + d.id + '）'"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="备注">
              <el-input
                v-model="form.remark"
                type="textarea"
                :rows="2"
                maxlength="100"
                show-word-limit
                placeholder="选填，用于记录设备安装、维护等信息"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-tip">
          <el-icon><InfoFilled /></el-icon>
          新增设备时设备ID由后端自动生成；登记成功后即可被监测、控制与联动模块统一寻址。
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { store, syncAll, houseOptions } from '../store'
import { api } from '../api'
import { categoryMap, deviceTypeMap, deviceStatusMap, sensorMap } from '../utils/format'

const typeOptions = Object.entries(deviceTypeMap).map(([value, label]) => ({ value, label }))
const statusOptions = Object.entries(deviceStatusMap).map(([value, meta]) => ({
  value,
  label: meta.label
}))
const sensorOptions = Object.entries(sensorMap).map(([value, label]) => ({
  value,
  label,
  unit: ''
}))

const houseList = computed(() => houseOptions())
const filters = reactive({ category: '', species: '', houseId: '', type: '', status: '', keyword: '' })

const speciesOptions = computed(() => {
  const map = new Map()
  ;(store.snapshot?.houses || []).forEach((h) => {
    if (!h.species) return
    if (filters.category && h.category !== filters.category) return
    map.set(h.species, h.speciesName)
  })
  return Array.from(map.entries()).map(([value, label]) => ({ value, label }))
})

const formScope = computed(() => {
  const list = store.snapshot?.houses || []
  const found = list.find((h) => h.houseId === form.houseId)
  return {
    categoryName: found?.categoryName || '--',
    speciesName: found?.speciesName || '--'
  }
})

const filteredDevices = computed(() => {
  const kw = (filters.keyword || '').trim().toLowerCase()
  return store.devices.filter((d) => {
    if (filters.category && d.category !== filters.category) return false
    if (filters.species && d.species !== filters.species) return false
    if (filters.houseId && d.houseId !== filters.houseId) return false
    if (filters.type && d.type !== filters.type) return false
    if (filters.status && d.status !== filters.status) return false
    if (kw) {
      const text = `${d.id ?? ''} ${d.name ?? ''} ${d.location ?? ''} ${d.position ?? ''}`.toLowerCase()
      if (!text.includes(kw)) return false
    }
    return true
  })
})

const totalCount = computed(() => store.devices.length)
const onlineCount = computed(() => store.devices.filter((d) => d.status === 'ONLINE').length)
const faultCount = computed(() => store.devices.filter((d) => d.status === 'FAULT').length)
const onlineRate = computed(() =>
  totalCount.value ? Math.round((onlineCount.value / totalCount.value) * 100) : 0
)
const backupCount = computed(() => store.devices.filter((d) => d.isBackup).length)

function resetFilters() {
  filters.category = ''
  filters.species = ''
  filters.houseId = ''
  filters.type = ''
  filters.status = ''
  filters.keyword = ''
}

function typeLabel(type) {
  return deviceTypeMap[type] || type || '--'
}
function sensorText(row) {
  if (row.sensorName) return row.sensorName
  if (row.sensorCode === 'MULTI') return '多参数环境传感器'
  if (row.sensorCode) return sensorMap[row.sensorCode] || row.sensorCode
  return '--'
}
function statusMeta(row) {
  return deviceStatusMap[row?.status] || { label: row?.status || '未知', type: 'info' }
}
function ratedText(row) {
  return row.ratedPower || row.ratedParam || '--'
}
function locationOf(row) {
  return row.location || row.position || '--'
}
function backupText(row) {
  if (row.backupName) return row.backupName
  if (row.backupId != null && row.backupId !== '') return `#${row.backupId}`
  return '--'
}
function healthOf(row) {
  const h = Number(row.health)
  if (Number.isNaN(h)) return 100
  return Math.max(0, Math.min(100, Math.round(h)))
}
function healthColor(h) {
  if (h >= 80) return '#16a34a'
  if (h >= 60) return '#f59e0b'
  return '#e11d48'
}

function defaultForm() {
  return {
    name: '',
    type: 'FAN',
    houseId: '',
    sensorCode: '',
    location: '',
    protocol: 'Modbus TCP',
    ratedPower: '',
    backupId: null,
    remark: '',
    running: false,
    level: 0,
    current: 0,
    health: 100,
    isBackup: false
  }
}

const dialogVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive(defaultForm())

const formRules = {
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  houseId: [{ required: true, message: '请选择所属监控单元', trigger: 'change' }],
  location: [{ required: true, message: '请输入安装位置', trigger: 'blur' }],  protocol: [{ required: true, message: '请选择通信协议', trigger: 'change' }]
}

const backupOptions = computed(() =>
  store.devices.filter(
    (d) =>
      d.type === form.type &&
      d.type !== 'SENSOR' &&
      d.type !== 'CAMERA' &&
      d.houseId === form.houseId &&
      d.id !== editingId.value
  )
)

function openCreate() {
  editingId.value = null
  Object.assign(form, defaultForm())
  if (!form.houseId && houseList.value.length) form.houseId = houseList.value[0].value
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name || '',
    type: row.type || 'OTHER',
    houseId: row.houseId || '',
    sensorCode: row.sensorCode || '',
    location: row.location || row.position || '',
    protocol: row.protocol || 'Modbus TCP',
    ratedPower: row.ratedPower || row.ratedParam || '',
    backupId: row.backupId ?? null,
    remark: row.remark || '',
    running: row.running === true,
    level: Number(row.level ?? 0),
    current: Number(row.current ?? 0),
    health: Number(row.health ?? 100),
    isBackup: row.isBackup === true
  })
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
        type: form.type,
        houseId: form.houseId,
        sensorCode: form.sensorCode || '',
        location: form.location,
        protocol: form.protocol,
        ratedPower: form.ratedPower,
        backupId: form.backupId || '',
        remark: form.remark
      }
      if (editingId.value) {
        payload.running = form.running
        payload.level = form.level
        payload.current = form.current
        payload.health = form.health
        payload.isBackup = form.isBackup
      }
      if (editingId.value) {
        await api.devices.update(editingId.value, payload)
        ElMessage.success('设备信息已更新')
      } else {
        await api.devices.create(payload)
        ElMessage.success('设备已登记，已纳入统一设备身份')
      }
      dialogVisible.value = false
      await syncAll()
    } catch (e) {
      ElMessage.error(e.message || '设备保存失败')
    } finally {
      submitting.value = false
    }
  })
}

async function injectFault(row) {
  let reason = '现场通信中断模拟'
  try {
    const res = await ElMessageBox.prompt('请输入故障原因，将写入告警记录并触发备用兜底', `注入故障 · ${row.name}`, {
      confirmButtonText: '确认注入',
      cancelButtonText: '取消',
      inputValue: reason,
      inputPlaceholder: '如：现场通信中断模拟',
      inputValidator: (v) => (v && v.trim() ? true : '故障原因不能为空')
    })
    reason = (res.value || reason).trim()
  } catch (e) {
    return
  }
  try {
    await api.devices.fault(row.id, reason)
    await syncAll()
    ElMessage.success('故障已上报告警并触发备用设备兜底')
  } catch (e) {
    ElMessage.error(e.message || '故障注入失败')
  }
}

async function recoverDevice(row) {
  try {
    await api.devices.recover(row.id)
    await syncAll()
    ElMessage.success('设备已恢复在线，备用兜底解除')
  } catch (e) {
    ElMessage.error(e.message || '设备恢复失败')
  }
}

async function removeDevice(row) {
  try {
    await ElMessageBox.confirm(`确认删除设备「${row.name}」？删除后将退出监测与联动。`, '删除设备', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    })
  } catch (e) {
    return
  }
  try {
    await api.devices.remove(row.id)
    await syncAll()
    ElMessage.success('设备已删除')
  } catch (e) {
    ElMessage.error(e.message || '设备删除失败')
  }
}
</script>

<style scoped>
.page-head :deep(.el-button) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.ledger-tip {
  margin-bottom: 14px;
}

.filter-card {
  margin-bottom: 14px;
}

.filter-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding: 13px 16px;
}

.filter-count {
  margin-left: auto;
  font-size: 12px;
}

.kpi-block {
  margin-bottom: 14px;
}

.kpi-value.danger {
  color: var(--danger);
}

.table-body {
  padding-top: 12px;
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
</style>
