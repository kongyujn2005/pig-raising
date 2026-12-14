<template>
  <div class="page" v-loading="loading">
    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon red">
          <el-icon :size="22"><Bell /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">今日新增告警</div>
          <div class="stat-value">
            <span class="amount">{{ overview.todayAlarm || 0 }}</span>
            <span class="unit">条</span>
          </div>
          <div class="stat-sub">其中严重及以上 {{ overview.seriousAlarm || 0 }} 条未闭环</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon orange">
          <el-icon :size="22"><Warning /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">待处置告警</div>
          <div class="stat-value">
            <span class="amount">{{ overview.pendingAlarm || 0 }}</span>
            <span class="unit">条</span>
          </div>
          <div class="stat-sub">含已转工单但尚未闭环的告警</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon blue">
          <el-icon :size="22"><Tickets /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">待分派工单</div>
          <div class="stat-value">
            <span class="amount">{{ overview.waitAssign || 0 }}</span>
            <span class="unit">单</span>
          </div>
          <div class="stat-sub">处理中 {{ overview.processing || 0 }} · 待验收 {{ overview.waitAccept || 0 }}</div>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon green">
          <el-icon :size="22"><CircleCheck /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">工单闭环率</div>
          <div class="stat-value">
            <span class="amount">{{ overview.closeRate || 0 }}</span>
            <span class="unit">%</span>
          </div>
          <div class="stat-sub">累计 {{ overview.totalOrder || 0 }} 单 · 已闭环 {{ overview.closedOrder || 0 }} 单</div>
        </div>
      </div>
    </div>

    <div class="chart-grid-2">
      <div class="card">
        <div class="card-title">
          <span>近 7 日告警趋势</span>
          <span class="sub">告警总量与严重等级对比</span>
        </div>
        <ChartBox :option="trendOption" height="288px" />
      </div>
      <div class="card">
        <div class="card-title">
          <span>告警等级分布</span>
          <span class="sub">近 7 日</span>
        </div>
        <ChartBox :option="levelOption" height="288px" />
      </div>
    </div>

    <div class="chart-grid-2">
      <div class="card">
        <div class="card-title">
          <span>圈舍告警排行</span>
          <span class="sub">近 7 日告警数量 TOP5</span>
        </div>
        <ChartBox :option="barnOption" height="252px" />
      </div>
      <div class="card">
        <div class="card-title">
          <span>工单状态分布</span>
          <span class="sub">全量工单流转情况</span>
        </div>
        <ChartBox :option="orderOption" height="252px" />
      </div>
    </div>

    <div class="bottom-grid">
      <div class="card">
        <div class="card-title">
          <span>最新告警</span>
          <el-button text type="primary" @click="router.push('/alarms')">查看全部</el-button>
        </div>
        <el-table :data="recent.alarms" size="small" :show-header="true">
          <el-table-column prop="alarmNo" label="告警编号" min-width="160" />
          <el-table-column prop="barnName" label="圈舍" width="110" />
          <el-table-column prop="metricName" label="指标" width="100" />
          <el-table-column label="等级" width="78">
            <template #default="{ row }">
              <span class="level-tag" :class="levelClass(row.alarmLevel)">{{ levelNames[row.alarmLevel] }}</span>
            </template>
          </el-table-column>
          <el-table-column label="告警时间" width="140">
            <template #default="{ row }">{{ formatTime(row.alarmTime) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-title">
          <span>待处置工单</span>
          <el-button text type="primary" @click="router.push('/orders')">进入工单</el-button>
        </div>
        <div v-if="recent.orders && recent.orders.length" class="order-list">
          <div v-for="order in recent.orders" :key="order.id" class="order-item" @click="router.push('/orders')">
            <div class="order-main">
              <div class="order-title">
                <span class="level-dot" :class="levelClass(order.level)"></span>
                {{ order.title }}
              </div>
              <div class="order-meta">
                {{ order.orderNo }} · {{ order.handlerName || '未分派' }}
              </div>
            </div>
            <el-tag size="small" :type="orderStatusType(order.status)" effect="light">
              {{ orderStatusNames[order.status] }}
            </el-tag>
          </div>
        </div>
        <el-empty v-else description="暂无待处置工单" :image-size="70" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ChartBox from '../components/ChartBox.vue'
import {
  getAlarmTrend,
  getBarnRanking,
  getLevelDistribution,
  getOrderStatus,
  getOverview,
  getRecent
} from '../api'
import { formatTime, levelClass, levelNames, orderStatusNames, orderStatusType } from '../utils/format'

const router = useRouter()
const loading = ref(false)
const overview = ref({})
const recent = reactive({ alarms: [], orders: [] })
const trend = ref([])
const levels = ref([])
const orderStats = ref([])
const barnRanking = ref([])

const trendOption = computed(() => ({
  color: ['#2f9e6e', '#e2662c'],
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { right: 0, top: 0, icon: 'circle', itemWidth: 8, textStyle: { color: '#6d7c88', fontSize: 12 } },
  grid: { left: 10, right: 16, top: 40, bottom: 6, containLabel: true },
  xAxis: {
    type: 'category',
    data: trend.value.map((item) => item.day),
    axisLine: { lineStyle: { color: '#e3eaee' } },
    axisTick: { show: false },
    axisLabel: { color: '#8a97a3' }
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    max: (value) => Math.max(5, Math.ceil(value.max * 1.25)),
    splitLine: { lineStyle: { color: '#eef3f5' } },
    axisLabel: { color: '#8a97a3' }
  },
  series: [
    {
      name: '告警总数',
      type: 'bar',
      barWidth: 16,
      data: trend.value.map((item) => item.total),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: '#4fbc8c' },
            { offset: 1, color: '#b7e6d1' }
          ]
        }
      }
    },
    {
      name: '严重及以上',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 7,
      data: trend.value.map((item) => item.serious),
      lineStyle: { width: 2, type: 'dashed' }
    }
  ]
}))

const levelOption = computed(() => {
  const total = levels.value.reduce((sum, item) => sum + Number(item.value || 0), 0)
  return {
    color: ['#3f7fdb', '#e0a11c', '#e2662c', '#d63b3b'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      textStyle: { color: '#6d7c88', fontSize: 12 }
    },
    series: [
      {
        type: 'pie',
        radius: ['52%', '74%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
        label: {
          show: true,
          position: 'center',
          formatter: `{value|${total}}\n{label|告警总数}`,
          rich: {
            value: { fontSize: 26, fontWeight: 700, color: '#1f382f' },
            label: { fontSize: 12, color: '#8a97a3', padding: [6, 0, 0, 0] }
          }
        },
        emphasis: { scale: false },
        data: levels.value.map((item) => ({ name: item.name, value: item.value }))
      }
    ]
  }
})

const barnOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 10, right: 24, top: 10, bottom: 0, containLabel: true },
  xAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: { lineStyle: { color: '#eef3f5' } },
    axisLabel: { color: '#8a97a3' }
  },
  yAxis: {
    type: 'category',
    inverse: true,
    data: barnRanking.value.map((item) => item.barnName),
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: '#52616d' }
  },
  series: [
    {
      type: 'bar',
      barWidth: 14,
      data: barnRanking.value.map((item) => item.total),
      label: { show: true, position: 'right', color: '#2f9e6e', fontSize: 12 },
      itemStyle: {
        borderRadius: [0, 8, 8, 0],
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 1,
          y2: 0,
          colorStops: [
            { offset: 0, color: '#8fd9b8' },
            { offset: 1, color: '#2f9e6e' }
          ]
        }
      }
    }
  ]
}))

const orderOption = computed(() => ({
  color: ['#d63b3b', '#e0a11c', '#3f7fdb', '#2f9e6e'],
  tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
  legend: {
    bottom: 0,
    icon: 'circle',
    itemWidth: 8,
    textStyle: { color: '#6d7c88', fontSize: 12 }
  },
  series: [
    {
      type: 'pie',
      radius: ['42%', '64%'],
      center: ['50%', '42%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
      label: { show: false },
      labelLine: { show: false },
      data: orderStats.value.map((item) => ({ name: item.name, value: item.value }))
    }
  ]
}))

const load = async () => {
  loading.value = true
  try {
    const [overviewData, trendData, levelData, orderData, barnData, recentData] = await Promise.all([
      getOverview(),
      getAlarmTrend(7),
      getLevelDistribution(7),
      getOrderStatus(),
      getBarnRanking(7),
      getRecent()
    ])
    overview.value = overviewData || {}
    trend.value = trendData || []
    levels.value = levelData || []
    orderStats.value = orderData || []
    barnRanking.value = barnData || []
    recent.alarms = recentData?.alarms || []
    recent.orders = recentData?.orders || []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  gap: 14px;
  align-items: flex-start;
  box-shadow: 0 2px 10px rgba(31, 56, 47, 0.05);
  position: relative;
  overflow: hidden;
}

.stat-card::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -30px;
  width: 90px;
  height: 90px;
  border-radius: 50%;
  background: rgba(47, 158, 110, 0.06);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.stat-icon.red {
  background: linear-gradient(135deg, #ef6b6b, #d63b3b);
}

.stat-icon.orange {
  background: linear-gradient(135deg, #f0a45a, #e2662c);
}

.stat-icon.blue {
  background: linear-gradient(135deg, #6aa0ea, #3f7fdb);
}

.stat-icon.green {
  background: linear-gradient(135deg, #4fbc8c, #2f9e6e);
}

.stat-label {
  font-size: 13px;
  color: #7c8b97;
}

.stat-value {
  margin: 6px 0 4px;
  color: #1f382f;
}

.stat-value .amount {
  font-size: 28px;
  line-height: 1;
}

.stat-value .unit {
  font-size: 12px;
  color: #8a97a3;
  margin-left: 4px;
}

.stat-sub {
  font-size: 11.5px;
  color: #9aa7b1;
}

.chart-grid-2 {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 16px;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.order-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f8fafb;
  cursor: pointer;
  transition: background 0.2s;
}

.order-item:hover {
  background: #eef6f2;
}

.order-title {
  font-size: 13px;
  color: #29323c;
  display: flex;
  align-items: center;
  gap: 7px;
}

.level-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  display: inline-block;
}

.level-dot.level-1 {
  background: #3f7fdb;
}

.level-dot.level-2 {
  background: #e0a11c;
}

.level-dot.level-3 {
  background: #e2662c;
}

.level-dot.level-4 {
  background: #d63b3b;
}

.order-meta {
  font-size: 11.5px;
  color: #96a3ad;
  margin-top: 3px;
  padding-left: 14px;
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-grid-2,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}
</style>
