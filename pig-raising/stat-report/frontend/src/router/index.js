import { createRouter, createWebHashHistory } from 'vue-router'

/**
 * 路由使用 hash 模式，便于直接双击 dist/index.html 演示，不需要额外配置服务器。
 * 五个页面对应“数据统计与报表分析子系统”下的五个功能模块，
 * 概览页用于集中展示子系统整体运行指标。
 */
const routes = [
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'overview',
        component: () => import('../views/Overview.vue'),
        meta: { title: '子系统概览', desc: '环境数据与告警统计的整体运行情况', icon: 'Odometer', menu: '概览' }
      },
      {
        path: 'query',
        name: 'query',
        component: () => import('../views/DataQuery.vue'),
        meta: { title: '数据查询导出', desc: '按圈舍、指标与时间范围查询环境数据并导出', icon: 'Search', menu: '数据查询导出', module: '模块一' }
      },
      {
        path: 'report',
        name: 'report',
        component: () => import('../views/ReportCenter.vue'),
        meta: { title: '统计分析报表', desc: '日报、周报、月报的异步生成、预览与导出', icon: 'Document', menu: '统计分析报表', module: '模块二' }
      },
      {
        path: 'energy',
        name: 'energy',
        component: () => import('../views/EnergyStats.vue'),
        meta: { title: '能耗统计', desc: '通风、降温、供暖、照明分项能耗与费用核算', icon: 'Lightning', menu: '能耗统计', module: '模块三' }
      },
      {
        path: 'trend',
        name: 'trend',
        component: () => import('../views/TrendAnalysis.vue'),
        meta: { title: '环境趋势分析', desc: '多指标趋势、超标区间标注与达标率对比', icon: 'TrendCharts', menu: '环境趋势分析', module: '模块四' }
      },
      {
        path: 'alarm',
        name: 'alarm',
        component: () => import('../views/AlarmStats.vue'),
        meta: { title: '告警统计分析', desc: '告警等级、指标分布、闭环率与处置时效分析', icon: 'Bell', menu: '告警统计分析', module: '模块五' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.afterEach((to) => {
  document.title = to.meta?.title ? `${to.meta.title} | 数据统计与报表分析子系统` : '数据统计与报表分析子系统'
})

export default router
