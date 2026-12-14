<template>
  <div class="page">
    <div class="grid grid--right-left">
      <!-- 报表生成 -->
      <PanelCard title="报表生成" desc="按周期与监测单元范围异步汇总，生成后可预览与导出">
        <el-form label-position="top" class="gen-form">
          <el-form-item label="养殖分类">
            <el-select v-model="category" style="width: 100%" @change="onCategoryChange">
              <el-option value="all" label="全部" />
              <el-option v-for="c in CATEGORIES" :key="c.key" :value="c.key" :label="c.name" />
            </el-select>
          </el-form-item>

          <el-form-item label="报表类型">
            <el-radio-group v-model="form.type" class="type-group">
              <el-radio-button value="日报">日报</el-radio-button>
              <el-radio-button value="周报">周报</el-radio-button>
              <el-radio-button value="月报">月报</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item :label="form.type === '日报' ? '统计日期' : form.type === '周报' ? '截止日期（统计最近 7 天）' : '所属月份'">
            <el-date-picker
              v-model="form.date"
              :type="form.type === '月报' ? 'month' : 'date'"
              :value-format="form.type === '月报' ? 'YYYY-MM' : 'YYYY-MM-DD'"
              placeholder="选择日期"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="监测单元范围">
            <el-select v-model="form.unitIds" multiple collapse-tags collapse-tags-tooltip :max-collapse-tags="2" style="width: 100%">
              <el-option v-for="u in unitOptions" :key="u.id" :label="`${u.id} ${u.name}（${u.species}）`" :value="u.id" />
            </el-select>
          </el-form-item>

          <div class="period-tip">
            <el-icon><Calendar /></el-icon>
            统计周期：{{ previewPeriod }}
          </div>

          <el-button type="primary" class="gen-btn" :icon="Document" :loading="generating" @click="generate">生成报表</el-button>
        </el-form>

        <div class="task-box">
          <div class="task-box__head">
            <span>生成任务</span>
            <span class="muted">{{ tasks.length }} 个</span>
          </div>
          <div v-if="!tasks.length" class="task-empty">暂无生成任务</div>
          <div v-for="t in tasks" :key="t.id" class="task">
            <div class="task__top">
              <span class="task__name">{{ t.name }}</span>
              <span class="task__status" :class="t.status === '已完成' ? 'is-done' : 'is-running'">{{ t.status }}</span>
            </div>
            <el-progress :percentage="t.progress" :stroke-width="6" :show-text="false" :status="t.status === '已完成' ? 'success' : ''" />
            <div class="task__meta">
              <span>任务号 {{ t.id }}</span>
              <span v-if="t.status === '已完成'">{{ t.rows }} 行 · 用时 {{ t.cost }}s</span>
              <span v-else>{{ t.progress }}%</span>
            </div>
          </div>
        </div>
      </PanelCard>

      <!-- 报表列表 -->
      <PanelCard title="报表中心" desc="已生成的报表记录，点击行可在下方预览">
        <template #extra>
          <span class="pill">{{ reports.length }} 份报表</span>
        </template>
        <el-table
          :data="reports"
          height="392"
          highlight-current-row
          :header-cell-style="{ background: '#f7fafb', color: '#4a6675' }"
          @row-click="selectReport"
        >
          <el-table-column prop="name" label="报表名称" min-width="230">
            <template #default="{ row }">
              <div class="name-cell">
                <el-icon class="doc"><Files /></el-icon>
                <div>
                  <div class="name">{{ row.name }}</div>
                  <div class="sub num">{{ row.id }} · {{ row.catText }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="80">
            <template #default="{ row }">
              <el-tag size="small" :type="row.type === '日报' ? 'primary' : row.type === '周报' ? 'success' : 'warning'" effect="light" round>{{ row.type }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="period" label="统计周期" width="190" />
          <el-table-column label="单元" width="70" align="center">
            <template #default="{ row }">{{ row.unitIds.length }} 个</template>
          </el-table-column>
          <el-table-column prop="createdAt" label="生成时间" width="140" />
          <el-table-column label="状态" width="88" align="center">
            <template #default="{ row }">
              <span class="pill">{{ row.status }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="128" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click.stop="selectReport(row)">预览</el-button>
              <el-button link type="primary" size="small" @click.stop="download(row)">下载</el-button>
            </template>
          </el-table-column>
        </el-table>
      </PanelCard>
    </div>

    <!-- 报表预览（A4 版式） -->
    <PanelCard v-if="current" title="报表预览" desc="A4 纵向排版，导出文件与预览内容保持一致">
      <template #extra>
        <el-tag type="info" effect="plain" size="small">预览比例 100%</el-tag>
        <el-button :icon="Download" @click="download(current)">导出 Excel</el-button>
      </template>

      <div class="paper">
        <div class="paper__head">
          <div class="paper__org">双城绿源现代农业示范基地</div>
          <h2 class="paper__title">{{ current.name }}</h2>
          <div class="paper__meta">
            <span>报表编号：{{ current.id }}</span>
            <span>统计周期：{{ current.period }}</span>
            <span>生成时间：{{ current.createdAt }}</span>
            <span>生成人：陶玮</span>
          </div>
        </div>

        <div class="paper__summary">
          <div v-for="s in current.summary" :key="s.label" class="sum-item">
            <span class="k">{{ s.label }}</span>
            <span class="v">{{ s.value }}<small>{{ s.unit }}</small></span>
          </div>
        </div>

        <h4 class="paper__h4">一、各监测单元环境达标情况</h4>
        <table class="paper-table">
          <thead>
            <tr>
              <th style="width: 150px">监测单元</th>
              <th style="width: 84px">品种</th>
              <th>指标数</th>
              <th>记录数</th>
              <th>加权达标率</th>
              <th>超标时长（分钟）</th>
              <th>评价</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in current.unitRows" :key="r.unitId">
              <td>{{ r.unitId }} {{ r.unitName }}</td>
              <td>{{ r.species }}</td>
              <td class="num">{{ r.metricCount }}</td>
              <td class="num">{{ r.count.toLocaleString() }}</td>
              <td class="num" :class="r.rate < 96 ? 'warn' : 'ok'">{{ r.rate }}%</td>
              <td class="num">{{ r.overMinutes }}</td>
              <td>
                <span class="dot-tag" :class="r.rate >= 98 ? 'good' : r.rate >= 96 ? 'mid' : 'bad'">
                  {{ r.rate >= 98 ? '良好' : r.rate >= 96 ? '达标' : '需关注' }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>

        <h4 class="paper__h4">二、达标率偏低的指标（前 {{ current.metricRows.length }} 项）</h4>
        <table class="paper-table">
          <thead>
            <tr>
              <th style="width: 150px">监测单元</th>
              <th style="width: 110px">指标</th>
              <th>平均值</th>
              <th>最大值</th>
              <th>最小值</th>
              <th>达标率</th>
              <th>超标时长（分钟）</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in current.metricRows" :key="r.unitId + r.metric">
              <td>{{ r.unitId }} {{ r.unitName }}</td>
              <td>{{ r.metricName }}</td>
              <td class="num">{{ r.avg }} {{ r.measure }}</td>
              <td class="num">{{ r.max }}</td>
              <td class="num">{{ r.min }}</td>
              <td class="num" :class="r.rate < 96 ? 'warn' : 'ok'">{{ r.rate }}%</td>
              <td class="num">{{ r.overMinutes }}</td>
            </tr>
          </tbody>
        </table>

        <div class="paper__conclusion">
          <h4>三、数据分析结论</h4>
          <p v-for="(p, i) in current.conclusion" :key="i">{{ p }}</p>
          <h4>四、改进建议</h4>
          <ol>
            <li v-for="(s, i) in current.suggestions" :key="i">{{ s }}</li>
          </ol>
        </div>

        <div class="paper__foot">
          <span>本报表由智慧养殖环境监控与预警系统自动生成，统计口径：达标率按采集间隔加权计算，缺失时段不计入统计。</span>
          <span>第 1 页 / 共 1 页</span>
        </div>
      </div>
    </PanelCard>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, Document, Download, Files } from '@element-plus/icons-vue'
import PanelCard from '../components/PanelCard.vue'
import {
  ALARM_STATUS,
  CATEGORIES,
  CATEGORY_MAP,
  CATEGORY_METRICS,
  METRIC_MAP,
  STEP,
  UNITS,
  UNIT_MAP,
  alarms,
  dayStart,
  fmtDay,
  fmtTime,
  series
} from '../mock/data'
import { currentCategory } from '../store/ui'
import { exportExcel } from '../utils/excel'

const category = ref(currentCategory.value || 'all')
const form = reactive({
  type: '周报',
  date: fmtDay(Date.now()),
  unitIds: UNITS.filter((u) => !category.value || category.value === 'all' || u.category === category.value).map((u) => u.id)
})

watch(currentCategory, (v) => {
  category.value = v || 'all'
  onCategoryChange()
})

const unitOptions = computed(() => UNITS.filter((u) => category.value === 'all' || u.category === category.value))
const catText = computed(() => (category.value !== 'all' ? CATEGORY_MAP[category.value].name : '全部分类'))

const reports = ref([])
const tasks = ref([])
const current = ref(null)
const generating = ref(false)
let reportSeq = 64

function onCategoryChange() {
  currentCategory.value = category.value === 'all' ? '' : category.value
  form.unitIds = unitOptions.value.map((u) => u.id)
}

/* ------------------------- 周期换算 ------------------------- */

function periodOf(type, dateStr) {
  if (type === '月报') {
    const [y, m] = dateStr.split('-').map(Number)
    const start = new Date(y, m - 1, 1).getTime()
    const end = new Date(y, m, 1).getTime()
    return { start, end, label: `${y} 年 ${m} 月` }
  }
  const base = new Date(`${dateStr}T00:00:00`).getTime()
  if (type === '日报') {
    return { start: base, end: base + 86400000, label: dateStr }
  }
  // 周报：以所选日期为截止日的最近 7 天（滚动周）
  const end = base + 86400000
  const start = end - 7 * 86400000
  return { start, end, label: `${fmtDay(start)} ~ ${fmtDay(end - 86400000)}` }
}

const previewPeriod = computed(() => periodOf(form.type, form.date).label)

/* ------------------------- 报表构建 ------------------------- */

const isOver = (m, v) => (m.dir === 'low' ? v < m.min : v > m.max)

function buildReport(type, dateStr, unitIds) {
  const { start, end, label } = periodOf(type, dateStr)
  const metricRows = []
  const unitRows = []

  unitIds.forEach((uid) => {
    const unit = UNIT_MAP[uid]
    const keys = CATEGORY_METRICS[unit.category]
    let unitCount = 0
    let unitOver = 0
    keys.forEach((key) => {
      const m = METRIC_MAP[key]
      const pts = series[uid][key].filter((p) => p.t >= start && p.t < end)
      if (!pts.length) return
      let sum = 0
      let max = -Infinity
      let min = Infinity
      let over = 0
      pts.forEach((p) => {
        sum += p.v
        if (p.v > max) max = p.v
        if (p.v < min) min = p.v
        if (isOver(m, p.v)) over += 1
      })
      unitCount += pts.length
      unitOver += over
      metricRows.push({
        unitId: uid,
        unitName: unit.name,
        species: unit.species,
        metric: key,
        metricName: m.name,
        measure: m.unit,
        count: pts.length,
        avg: Number((sum / pts.length).toFixed(m.decimals)),
        max: Number(max.toFixed(m.decimals)),
        min: Number(min.toFixed(m.decimals)),
        rate: Number(((1 - over / pts.length) * 100).toFixed(1)),
        overMinutes: over * (STEP / 60000)
      })
    })
    if (unitCount) {
      unitRows.push({
        unitId: uid,
        unitName: unit.name,
        species: unit.species,
        metricCount: keys.length,
        count: unitCount,
        rate: Number(((1 - unitOver / unitCount) * 100).toFixed(1)),
        overMinutes: unitOver * (STEP / 60000)
      })
    }
  })

  if (!metricRows.length) return null

  const totalCount = metricRows.reduce((s, r) => s + r.count, 0)
  const avgRate = Number((unitRows.reduce((s, r) => s + r.rate, 0) / unitRows.length).toFixed(1))
  const overMinutes = metricRows.reduce((s, r) => s + r.overMinutes, 0)
  const worst = [...unitRows].sort((a, b) => a.rate - b.rate).slice(0, 2)
  const worstMetrics = [...metricRows].sort((a, b) => a.rate - b.rate).slice(0, 3)
  const alarmCount = alarms.filter((a) => a.t >= start && a.t < end && unitIds.includes(a.unitId)).length
  const cats = [...new Set(unitIds.map((id) => UNIT_MAP[id].category))].map((k) => CATEGORY_MAP[k].name)

  const conclusion = [
    `本期（${label}）统计范围覆盖 ${cats.join('、')}共 ${unitIds.length} 个监测单元，涉及 ${new Set(metricRows.map((r) => r.metric)).size} 项环境指标，累计采集数据 ${totalCount.toLocaleString()} 条，加权达标率 ${avgRate}%，累计超标时长约 ${overMinutes} 分钟，期间触发环境告警 ${alarmCount} 次。`,
    `从单元维度看，${worst[0].unitId} ${worst[0].unitName}（${worst[0].species}）达标率最低，为 ${worst[0].rate}%，累计超标 ${worst[0].overMinutes} 分钟；其次是 ${worst[1].unitId} ${worst[1].unitName}（${worst[1].rate}%）。从指标维度看，${worstMetrics
      .map((m) => `${m.metricName}（${m.unitId}，${m.rate}%）`)
      .join('、')} 达标率偏低，是本期需要重点关注的对象。`,
    `其余指标总体处于阈值区间内，温度、湿度等指标的日内波动符合各类品种的适宜区间，未出现长时间连续失控的情况。`
  ]

  const suggestions = [
    `针对 ${worst[0].unitId} 的${worstMetrics[0].metricName}超标问题，建议复核该单元的通风/增氧/灌溉策略，并在每日超标集中时段前 30 分钟提前干预。`,
    '凌晨时段（04:00—07:00）是氨气、二氧化碳与溶解氧最易失控的时段，建议将最小通风量或增氧时长上调 10%~15%。',
    '对本期出现连续超限的传感器安排一次现场校准，排除探头漂移对统计口径的影响。'
  ]

  return {
    id: `RPT${fmtDay(Date.now()).replace(/-/g, '')}-${String(++reportSeq).padStart(3, '0')}`,
    name: `环境统计${type}（${label}）`,
    type,
    period: label,
    catText: cats.join(' / '),
    unitIds: [...unitIds],
    createdAt: fmtTime(Date.now()),
    status: '已完成',
    unitRows,
    metricRows: (() => {
      const seen = new Set()
      const list = []
      ;[...worstMetrics, ...metricRows.filter((r) => r.rate < 98)].forEach((r) => {
        const k = r.unitId + r.metric
        if (!seen.has(k)) {
          seen.add(k)
          list.push(r)
        }
      })
      return list.slice(0, 12)
    })(),
    summary: [
      { label: '监测单元', value: unitIds.length, unit: '个' },
      { label: '采集记录', value: totalCount.toLocaleString(), unit: '条' },
      { label: '加权达标率', value: avgRate, unit: '%' },
      { label: '超标时长', value: overMinutes, unit: '分钟' },
      { label: '告警次数', value: alarmCount, unit: '次' }
    ],
    conclusion,
    suggestions
  }
}

/* ------------------------- 生成流程 ------------------------- */

function generate() {
  if (!form.unitIds.length) return ElMessage.warning('请至少选择一个监测单元')
  const report = buildReport(form.type, form.date, form.unitIds)
  if (!report) return ElMessage.warning('所选周期内无有效数据，报表生成已终止')

  generating.value = true
  const task = {
    id: `TSK${Date.now().toString().slice(-6)}`,
    name: `${form.type} · ${report.period}`,
    progress: 0,
    status: '生成中',
    rows: 0,
    cost: 0
  }
  tasks.value.unshift(task)

  const begin = Date.now()
  const timer = setInterval(() => {
    task.progress = Math.min(100, task.progress + 9 + Math.round(Math.random() * 12))
    if (task.progress >= 100) {
      clearInterval(timer)
      task.progress = 100
      task.status = '已完成'
      task.rows = report.metricRows.length + report.unitRows.length
      task.cost = ((Date.now() - begin) / 1000).toFixed(1)
      reports.value.unshift(report)
      current.value = report
      generating.value = false
      ElMessage.success(`报表生成完成：${report.name}`)
    }
  }, 160)
}

function selectReport(row) {
  current.value = row
}

function download(report) {
  if (!report) return
  exportExcel(
    report.name.replace(/[（）()]/g, '_'),
    ['单元编号', '单元名称', '品种', '指标', '单位', '记录数', '平均值', '最大值', '最小值', '达标率', '超标时长(分钟)'],
    report.metricRows.map((r) => [r.unitId, r.unitName, r.species, r.metricName, r.measure, r.count, r.avg, r.max, r.min, `${r.rate}%`, r.overMinutes]),
    '报表数据'
  )
  ElMessage.success('报表已导出，字段与预览保持一致')
}

/* ------------------------- 初始数据 ------------------------- */

// 预置三份历史报表，便于演示报表中心与预览效果
const today = dayStart(Date.now())
;[
  ['周报', fmtDay(today - 86400000), 26, 'livestock'],
  ['日报', fmtDay(today - 2 * 86400000), 30, 'aquatic'],
  ['日报', fmtDay(today - 3 * 86400000), 34, 'planting']
].forEach(([type, date, hoursAgo, cat]) => {
  const ids = UNITS.filter((u) => u.category === cat).map((u) => u.id)
  const r = buildReport(type, date, ids)
  if (r) {
    r.createdAt = fmtTime(Date.now() - hoursAgo * 3600000)
    reports.value.push(r)
  }
})
current.value = reports.value[0]
</script>

<style scoped>
.gen-form :deep(.el-form-item) {
  margin-bottom: 13px;
}

.type-group {
  width: 100%;
  display: flex;
}

.type-group :deep(.el-radio-button) {
  flex: 1;
}

.type-group :deep(.el-radio-button__inner) {
  width: 100%;
}

.period-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #7b93a2;
  background: #f7fafb;
  border: 1px dashed #e2ebf0;
  border-radius: 8px;
  padding: 8px 10px;
  margin-bottom: 12px;
}

.gen-btn {
  width: 100%;
}

.task-box {
  margin-top: 14px;
  border-top: 1px dashed #eef2f6;
  padding-top: 12px;
}

.task-box__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
  color: #4a6675;
  font-weight: 600;
  margin-bottom: 8px;
}

.task-empty {
  font-size: 12px;
  color: #a6b7c1;
  padding: 8px 0;
}

.task {
  background: #f7fafb;
  border: 1px solid #eef2f6;
  border-radius: 10px;
  padding: 9px 11px;
  margin-bottom: 8px;
}

.task__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 6px;
}

.task__name {
  color: #25414f;
  font-weight: 500;
}

.task__status.is-done {
  color: #14a06b;
}

.task__status.is-running {
  color: #2f7fe0;
}

.task__meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #9aadb9;
  margin-top: 5px;
}

.name-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.name-cell .doc {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  background: #e8f6ef;
  color: #14a06b;
  display: grid;
  place-items: center;
  font-size: 13px;
  flex-shrink: 0;
}

.name-cell .name {
  font-size: 13px;
  color: #25414f;
}

.name-cell .sub {
  font-size: 11px;
  color: #a6b7c1;
}

/* ------------------------- A4 预览 ------------------------- */
.paper {
  background: #fff;
  border: 1px solid #e9eff4;
  border-radius: 10px;
  padding: 26px 32px 20px;
  box-shadow: 0 12px 30px rgba(13, 43, 38, 0.07);
  max-width: 940px;
  margin: 0 auto;
}

.paper__head {
  text-align: center;
  border-bottom: 2px solid #16323f;
  padding-bottom: 10px;
}

.paper__org {
  font-size: 12px;
  letter-spacing: 6px;
  color: #7b93a2;
}

.paper__title {
  margin: 6px 0 8px;
  font-size: 19px;
  letter-spacing: 1px;
  color: #16323f;
}

.paper__meta {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 4px 18px;
  font-size: 11.5px;
  color: #7b93a2;
}

.paper__summary {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin: 12px 0 6px;
}

.sum-item {
  border: 1px solid #e9eff4;
  border-radius: 8px;
  padding: 7px 10px;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.sum-item .k {
  font-size: 11px;
  color: #93a7b4;
}

.sum-item .v {
  font-size: 15px;
  font-weight: 700;
  color: #16323f;
  font-variant-numeric: tabular-nums;
}

.sum-item .v small {
  font-size: 10px;
  font-weight: 400;
  color: #9aadb9;
  margin-left: 2px;
}

.paper__h4 {
  margin: 14px 0 6px;
  font-size: 12.5px;
  color: #16323f;
}

.paper-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
}

.paper-table th,
.paper-table td {
  border: 1px solid #e3ebf0;
  padding: 5px 8px;
  text-align: center;
  color: #3d5a68;
}

.paper-table th {
  background: #f4f8fa;
  color: #4a6675;
  font-weight: 600;
}

.paper-table tbody tr:nth-child(even) {
  background: #fafcfd;
}

.paper-table .warn {
  color: #d9822b;
  font-weight: 600;
}

.paper-table .ok {
  color: #14a06b;
  font-weight: 600;
}

.dot-tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 999px;
  font-size: 11px;
}

.dot-tag.good { background: #e8f6ef; color: #0d7a51; }
.dot-tag.mid { background: #fef5e6; color: #b97611; }
.dot-tag.bad { background: #fdeceb; color: #c9302b; }

.paper__conclusion {
  margin-top: 14px;
  font-size: 12px;
  line-height: 1.85;
  color: #3d5a68;
}

.paper__conclusion h4 {
  margin: 10px 0 4px;
  font-size: 12.5px;
  color: #16323f;
}

.paper__conclusion p {
  margin: 0 0 6px;
  text-indent: 2em;
}

.paper__conclusion ol {
  margin: 0;
  padding-left: 20px;
}

.paper__foot {
  margin-top: 14px;
  padding-top: 9px;
  border-top: 1px dashed #e3ebf0;
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #9aadb9;
}
</style>
