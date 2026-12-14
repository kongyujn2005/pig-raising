<template>
  <div class="page">
    <!-- 查询条件 -->
    <div class="filter-bar">
      <div class="filter-item">
        <span class="label">养殖分类</span>
        <el-select v-model="category" style="width: 118px" @change="onCategoryChange">
          <el-option value="all" label="全部" />
          <el-option v-for="c in CATEGORIES" :key="c.key" :value="c.key" :label="c.name" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">监测单元</span>
        <el-select
          v-model="form.unitIds"
          multiple
          collapse-tags
          collapse-tags-tooltip
          :max-collapse-tags="1"
          placeholder="全部单元"
          style="width: 160px"
          clearable
        >
          <el-option v-for="u in unitOptions" :key="u.id" :label="`${u.id} ${u.name}`" :value="u.id" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">指标</span>
        <el-select v-model="form.metrics" multiple collapse-tags collapse-tags-tooltip :max-collapse-tags="1" placeholder="全部指标" style="width: 160px" clearable>
          <el-option v-for="m in metricOptions" :key="m.key" :label="m.name" :value="m.key" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">时间范围</span>
        <el-date-picker
          v-model="form.range"
          type="datetimerange"
          unlink-panels
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          :shortcuts="shortcuts"
          format="MM-DD HH:mm"
          value-format="YYYY-MM-DD HH:mm"
          style="width: 250px"
        />
      </div>
      <div class="filter-item">
        <span class="label">聚合粒度</span>
        <el-select v-model="form.gran" style="width: 104px">
          <el-option :value="0" label="原始值" />
          <el-option :value="300000" label="5 分钟均值" />
          <el-option :value="3600000" label="1 小时均值" />
          <el-option :value="86400000" label="1 天均值" />
        </el-select>
      </div>
      <el-button type="primary" :icon="Search" :loading="loading" @click="runQuery()">查询</el-button>
      <el-button :icon="RefreshLeft" @click="resetForm">重置</el-button>
    </div>

    <!-- 结果统计 -->
    <div class="grid grid--kpi">
      <KpiCard label="查询结果" :value="total" unit="条" icon="Tickets" tone="blue" :sub="`聚合粒度：${granLabel}`" />
      <KpiCard label="超标记录" :value="overCount" unit="条" icon="Warning" tone="red" :sub="`占比 ${overPct}%`" />
      <KpiCard label="数据达标率" :value="passRate" unit="%" icon="CircleCheck" tone="green" sub="按记录数计算" />
      <KpiCard label="覆盖单元 / 指标" :value="`${unitCover.length} / ${metricCover.length}`" unit="" icon="Grid" tone="violet" :sub="categorySubText" />
    </div>

    <!-- 数据列表 -->
    <PanelCard title="环境采集明细" :desc="`查询区间：${rangeText}`" flat>
      <template #extra>
        <el-button :icon="Download" :loading="exportingDetail" @click="exportDetail">导出明细</el-button>
        <el-button type="primary" plain :icon="Document" :loading="exportingStat" @click="exportStat">导出统计报表</el-button>
      </template>

      <el-table
        v-loading="loading"
        :data="pageRows"
        height="442"
        :header-cell-style="{ background: '#f7fafb', color: '#4a6675' }"
        empty-text="当前条件内无环境数据，请调整时间范围或监测单元后重试"
      >
        <el-table-column prop="time" label="采集时间" width="140" />
        <el-table-column label="监测单元" width="212">
          <template #default="{ row }">
            <span class="unit-cell">
              <b>{{ row.unitId }}</b>{{ row.unitName }}<i class="sp">{{ row.species }}</i>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="device" label="采集设备" width="118" />
        <el-table-column label="指标" width="106">
          <template #default="{ row }">
            <span class="metric-cell">
              <i :style="{ background: METRIC_MAP[row.metric].color }" />{{ row.metricName }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="数值" width="116" align="right">
          <template #default="{ row }">
            <span class="num value" :class="{ 'is-over': row.status === 'over' }">{{ row.value }}</span>
            <span class="unit">{{ row.measure }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="limit" label="达标区间" width="112" align="center" />
        <el-table-column label="状态" width="92" align="center">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'over' ? 'pill--red' : ''">
              {{ row.status === 'over' ? '超标' : '正常' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="数据编号" min-width="150">
          <template #default="{ row }">
            <span class="muted num">{{ row.id }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="pager__hint">
          <el-icon><InfoFilled /></el-icon>
          单次导出上限 3 万条；明细用于逐条核对，统计报表用于汇报
        </span>
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
        />
      </div>
    </PanelCard>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Download, InfoFilled, RefreshLeft, Search } from '@element-plus/icons-vue'
import KpiCard from '../components/KpiCard.vue'
import PanelCard from '../components/PanelCard.vue'
import {
  CATEGORIES,
  CATEGORY_MAP,
  CATEGORY_METRICS,
  METRIC_MAP,
  METRICS,
  UNITS,
  describe,
  fmtTime,
  queryRecords
} from '../mock/data'
import { currentCategory } from '../store/ui'
import { exportExcel } from '../utils/excel'

const NOW = Date.now()
const category = ref(currentCategory.value || 'all')
watch(currentCategory, (v) => {
  category.value = v || 'all'
  onCategoryChange()
})

const shortcuts = [
  { text: '近 6 小时', value: () => [new Date(NOW - 6 * 3600000), new Date(NOW)] },
  { text: '近 24 小时', value: () => [new Date(NOW - 24 * 3600000), new Date(NOW)] },
  { text: '近 3 天', value: () => [new Date(NOW - 3 * 86400000), new Date(NOW)] },
  { text: '近 7 天', value: () => [new Date(NOW - 7 * 86400000), new Date(NOW)] }
]

const form = reactive({
  unitIds: [],
  metrics: [],
  range: [fmtTime(NOW - 24 * 3600000), fmtTime(NOW)],
  gran: 0
})

const unitOptions = computed(() => UNITS.filter((u) => category.value === 'all' || u.category === category.value))
const metricOptions = computed(() => {
  const keys = category.value !== 'all' ? CATEGORY_METRICS[category.value] : [...new Set(UNITS.flatMap((u) => CATEGORY_METRICS[u.category]))]
  return keys.map((k) => METRIC_MAP[k])
})

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(20)
const exportingDetail = ref(false)
const exportingStat = ref(false)

const granLabel = computed(() => ({ 0: '原始值', 300000: '5 分钟均值', 3600000: '1 小时均值', 86400000: '1 天均值' }[form.gran]))
const categorySubText = computed(() => (category.value !== 'all' ? CATEGORY_MAP[category.value].name : '全部分类'))

const toTs = (s) => (s ? new Date(String(s).replace(' ', 'T')).getTime() : null)

const rangeText = computed(() => {
  if (!form.range?.length) return '全部'
  return `${fmtTime(toTs(form.range[0]))} 至 ${fmtTime(toTs(form.range[1]))}`
})

const total = computed(() => rows.value.length)
const pageRows = computed(() => rows.value.slice((page.value - 1) * size.value, page.value * size.value))
const overCount = computed(() => rows.value.filter((r) => r.status === 'over').length)
const overPct = computed(() => (total.value ? ((overCount.value / total.value) * 100).toFixed(1) : '0.0'))
const passRate = computed(() => (total.value ? ((1 - overCount.value / total.value) * 100).toFixed(2) : '0.00'))
const unitCover = computed(() => [...new Set(rows.value.map((r) => r.unitId))])
const metricCover = computed(() => [...new Set(rows.value.map((r) => r.metric))])

function onCategoryChange() {
  currentCategory.value = category.value === 'all' ? '' : category.value
  form.unitIds = []
  form.metrics = []
  runQuery(true)
}

function runQuery(silent = false) {
  loading.value = true
  // 模拟接口请求耗时，保持与真实项目一致的交互反馈
  setTimeout(() => {
    rows.value = queryRecords({
      category: category.value === 'all' ? '' : category.value,
      unitIds: form.unitIds,
      metrics: form.metrics,
      from: form.range?.length ? toTs(form.range[0]) : null,
      to: form.range?.length ? toTs(form.range[1]) : null,
      gran: form.gran
    })
    page.value = 1
    loading.value = false
    if (silent) return
    if (!rows.value.length) {
      ElMessage.warning('所选周期内无有效数据，请调整查询条件')
    } else {
      ElMessage.success(`查询完成，共 ${rows.value.length} 条记录`)
    }
  }, 300)
}

function resetForm() {
  category.value = currentCategory.value || 'all'
  form.unitIds = []
  form.metrics = []
  form.range = [fmtTime(NOW - 24 * 3600000), fmtTime(NOW)]
  form.gran = 0
  runQuery(true)
}

function exportDetail() {
  if (!rows.value.length) return ElMessage.warning('无可导出的数据，请先查询')
  if (rows.value.length > 30000) {
    return ElMessage.warning(`当前 ${rows.value.length} 条记录超过单次导出上限 3 万条，建议缩小时间范围或提高聚合粒度`)
  }
  exportingDetail.value = true
  setTimeout(() => {
    exportExcel(
      `环境数据明细_${rangeText.value.replace(/[:\s]/g, '').slice(0, 12)}`,
      ['采集时间', '单元编号', '单元名称', '品种', '采集设备', '指标', '数值', '单位', '达标区间', '状态'],
      rows.value.map((r) => [r.time, r.unitId, r.unitName, r.species, r.device, r.metricName, r.value, r.measure, r.limit, r.status === 'over' ? '超标' : '正常']),
      '环境明细'
    )
    exportingDetail.value = false
    ElMessage.success(`明细导出成功，共 ${rows.value.length} 条记录`)
  }, 500)
}

function exportStat() {
  if (!rows.value.length) return ElMessage.warning('无可导出的数据，请先查询')
  exportingStat.value = true
  setTimeout(() => {
    const groups = new Map()
    rows.value.forEach((r) => {
      const key = `${r.unitId}|${r.metric}`
      if (!groups.has(key)) groups.set(key, [])
      groups.get(key).push(r)
    })
    const list = [...groups.entries()].map(([key, rs]) => {
      const [unitId, metric] = key.split('|')
      const m = METRIC_MAP[metric]
      const s = describe(rs, metric)
      const unit = UNITS.find((u) => u.id === unitId)
      return [unitId, unit.name, unit.species, m.name, s.count, s.avg, s.max, s.min, s.over, `${s.rate}%`, m.unit]
    })
    exportExcel(
      `环境数据统计报表_${fmtTime(NOW).replace(/[:\s-]/g, '').slice(0, 8)}`,
      ['单元编号', '单元名称', '品种', '指标', '记录数', '平均值', '最大值', '最小值', '超标条数', '达标率', '单位'],
      list,
      '统计报表'
    )
    exportingStat.value = false
    ElMessage.success(`统计报表导出成功，共 ${list.length} 行`)
  }, 700)
}

runQuery(true)
</script>

<style scoped>
.unit-cell b {
  display: inline-block;
  min-width: 30px;
  color: #14a06b;
  font-weight: 600;
}

.unit-cell .sp {
  margin-left: 6px;
  font-style: normal;
  font-size: 11px;
  color: #9aadb9;
  background: #f1f5f8;
  border-radius: 4px;
  padding: 0 4px;
}

.metric-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.metric-cell i {
  width: 7px;
  height: 7px;
  border-radius: 2px;
}

.value {
  font-weight: 600;
  color: #25414f;
}

.value.is-over {
  color: #e05252;
}

.unit {
  margin-left: 4px;
  font-size: 11px;
  color: #9aadb9;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
}

.pager__hint {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #9aadb9;
}
</style>
