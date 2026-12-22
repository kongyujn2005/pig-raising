<template>
  <div class="page">
    <div class="card">
      <div class="card-title">
        <span>告警日志</span>
        <span class="sub">异常预警判定结果与多渠道推送记录</span>
      </div>

      <div class="filter-bar">
        <el-select v-model="query.level" placeholder="全部等级" clearable style="width: 120px" @change="load(1)">
          <el-option v-for="(name, level) in levelNames" :key="level" :label="name" :value="Number(level)" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="load(1)">
          <el-option v-for="(name, status) in alarmStatusNames" :key="status" :label="name" :value="Number(status)" />
        </el-select>
        <el-select v-model="query.barnId" placeholder="全部圈舍" clearable style="width: 140px" @change="load(1)">
          <el-option v-for="barn in barns" :key="barn.id" :label="barn.barnName" :value="barn.id" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="告警编号 / 圈舍 / 指标" clearable style="width: 220px"
                  @keyup.enter="load(1)" @clear="load(1)" />
        <el-date-picker v-model="dateRange" type="datetimerange" range-separator="至"
                        start-placeholder="开始时间" end-placeholder="结束时间"
                        value-format="YYYY-MM-DD HH:mm:ss" style="width: 340px" @change="load(1)" />
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="alarmNo" label="告警编号" min-width="180" />
        <el-table-column prop="barnName" label="圈舍" width="120" />
        <el-table-column prop="metricName" label="监测指标" width="110" />
        <el-table-column label="实测值" width="120">
          <template #default="{ row }">
            <span class="value">{{ formatNumber(row.actualValue, 2) }}</span>
            <span class="muted"> {{ unitOf(row.metric) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="正常范围" width="150">
          <template #default="{ row }">
            <span class="muted">{{ formatNumber(row.warnMin) }} ~ {{ formatNumber(row.warnMax) }} {{ unitOf(row.metric) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="超限" width="90">
          <template #default="{ row }">
            <span class="ratio">{{ formatNumber(row.deviationRatio, 2) }}%</span>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="86">
          <template #default="{ row }">
            <span class="level-tag" :class="levelClass(row.alarmLevel)">{{ levelNames[row.alarmLevel] }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="light" :type="alarmStatusType(row.status)">
              {{ alarmStatusNames[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="告警时间" width="165">
          <template #default="{ row }">{{ formatTime(row.alarmTime, true) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 0" text type="warning" size="small" @click="toOrder(row)">转工单</el-button>
            <el-button v-if="row.status === 0" text type="info" size="small" @click="ignore(row)">忽略</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       :page-size="query.size" :current-page="query.page" @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="detailVisible" title="告警详情" size="560px">
      <template v-if="detail.alarm">
        <div class="detail-banner" :class="levelClass(detail.alarm.alarmLevel)">
          <div class="banner-left">
            <span class="banner-level">{{ levelNames[detail.alarm.alarmLevel] }}</span>
            <span class="banner-no">{{ detail.alarm.alarmNo }}</span>
          </div>
          <el-tag size="small" effect="light" :type="alarmStatusType(detail.alarm.status)">
            {{ alarmStatusNames[detail.alarm.status] }}
          </el-tag>
        </div>

        <el-descriptions :column="2" border size="small" class="detail-desc">
          <el-descriptions-item label="圈舍">{{ detail.alarm.barnName }}</el-descriptions-item>
          <el-descriptions-item label="设备编号">{{ detail.alarm.deviceCode }}</el-descriptions-item>
          <el-descriptions-item label="监测指标">{{ detail.alarm.metricName }}</el-descriptions-item>
          <el-descriptions-item label="实测值">
            {{ formatNumber(detail.alarm.actualValue, 2) }} {{ unitOf(detail.alarm.metric) }}
          </el-descriptions-item>
          <el-descriptions-item label="正常范围" :span="2">
            {{ formatNumber(detail.alarm.warnMin) }} ~ {{ formatNumber(detail.alarm.warnMax) }}
            {{ unitOf(detail.alarm.metric) }}
          </el-descriptions-item>
          <el-descriptions-item label="超限百分比" :span="2">
            {{ formatNumber(detail.alarm.deviationRatio, 2) }}%
          </el-descriptions-item>
          <el-descriptions-item label="告警时间" :span="2">
            {{ formatTime(detail.alarm.alarmTime, true) }}
          </el-descriptions-item>
          <el-descriptions-item label="告警描述" :span="2">{{ detail.alarm.alarmContent }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.alarm.status === 3" label="忽略原因" :span="2">
            {{ detail.alarm.ignoreReason || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.alarm.status === 3" label="忽略操作人" :span="2">
            {{ detail.alarm.ignoreOperator || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="sub-title">多渠道推送记录</div>
        <el-table :data="detail.pushLogs" size="small">
          <el-table-column label="通道" width="104">
            <template #default="{ row }">
              <el-tag size="small" effect="plain">{{ row.channelName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="receiver" label="接收方" width="120" show-overflow-tooltip />
          <el-table-column label="状态" width="76">
            <template #default="{ row }">
              <el-tag size="small" :type="row.pushStatus === 1 ? 'success' : 'danger'">
                {{ row.pushStatus === 1 ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="推送时间" width="150">
            <template #default="{ row }">{{ formatTime(row.pushTime, true) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="76">
            <template #default="{ row }">
              <el-button text type="primary" size="small" @click="resend(row)">重推</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!detail.pushLogs || !detail.pushLogs.length" class="muted empty-hint">暂无推送记录</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  alarmToOrder,
  getAlarmDetail,
  getAlarms,
  getBarns,
  ignoreAlarm,
  resendPush
} from '../api'
import {
  alarmStatusNames,
  alarmStatusType,
  formatNumber,
  formatTime,
  levelClass,
  levelNames
} from '../utils/format'

const barns = ref([])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dateRange = ref([])
const detailVisible = ref(false)
const detail = reactive({ alarm: null, pushLogs: [] })
const query = reactive({
  page: 1,
  size: 10,
  level: null,
  status: null,
  barnId: null,
  keyword: ''
})

const units = {
  temperature: '℃',
  water_temp: '℃',
  humidity: '%RH',
  nh3: 'ppm',
  co2: 'ppm',
  ph: '',
  light: 'lux'
}

const unitOf = (metric) => units[metric] ?? ''

const load = async (page) => {
  if (page) query.page = page
  loading.value = true
  try {
    const params = { ...query }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    const data = await getAlarms(params)
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const reset = () => {
  query.level = null
  query.status = null
  query.barnId = null
  query.keyword = ''
  dateRange.value = []
  load(1)
}

const openDetail = async (row) => {
  const data = await getAlarmDetail(row.id)
  detail.alarm = data.alarm
  detail.pushLogs = data.pushLogs || []
  detailVisible.value = true
}

const toOrder = async (row) => {
  await ElMessageBox.confirm(`确认将告警「${row.alarmNo}」转为预警工单？`, '转工单确认', { type: 'warning' })
  const order = await alarmToOrder(row.id, { operator: '尹俊皓' })
  ElMessage.success(`已创建工单：${order.orderNo}`)
  load()
}

const ignore = async (row) => {
  const { value } = await ElMessageBox.prompt('请填写忽略原因（必填）', '忽略告警', {
    confirmButtonText: '确认忽略',
    cancelButtonText: '取消',
    inputPlaceholder: '如：设备短时抖动，已核实',
    inputValidator: (val) => (val && val.trim() ? true : '请填写忽略原因')
  })
  await ignoreAlarm(row.id, { remark: value.trim(), operator: '尹俊皓' })
  ElMessage.success('告警已忽略')
  load()
}

const resend = async (row) => {
  await resendPush(row.id)
  ElMessage.success('已重新推送')
  openDetail(detail.alarm)
}

onMounted(async () => {
  barns.value = (await getBarns()) || []
  await load(1)
})
</script>

<style scoped>
.value {
  font-weight: 600;
  color: #1f382f;
}

.ratio {
  color: #e2662c;
  font-weight: 600;
}

.detail-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-radius: 10px;
  margin-bottom: 16px;
  background: #f6f9fa;
}

.detail-banner.level-1 {
  background: #eef4ff;
}

.detail-banner.level-2 {
  background: #fdf6e6;
}

.detail-banner.level-3 {
  background: #fdf0e8;
}

.detail-banner.level-4 {
  background: #fdeeee;
}

.banner-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.banner-level {
  font-size: 16px;
  font-weight: 700;
}

.banner-no {
  font-size: 12px;
  color: #7d8b96;
}

.detail-desc {
  margin-bottom: 20px;
}

.sub-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f382f;
  margin: 6px 0 10px;
}

.empty-hint {
  padding: 12px 0;
}
</style>
