import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/realtime' },
  {
    path: '/sensor-link',
    name: 'sensor-link',
    component: () => import('./views/SensorLink.vue'),
    meta: { title: '传感器通信对接' }
  },
  {
    path: '/data-collect',
    name: 'data-collect',
    component: () => import('./views/DataCollect.vue'),
    meta: { title: '环境数据采集' }
  },
  {
    path: '/data-clean',
    name: 'data-clean',
    component: () => import('./views/DataClean.vue'),
    meta: { title: '数据清洗过滤' }
  },
  {
    path: '/realtime',
    name: 'realtime',
    component: () => import('./views/Realtime.vue'),
    meta: { title: '实时数据展示' }
  },
  {
    path: '/threshold-config',
    name: 'threshold-config',
    component: () => import('./views/ThresholdConfig.vue'),
    meta: { title: '阈值参数配置' }
  },
  {
    path: '/threshold-template',
    name: 'threshold-template',
    component: () => import('./views/ThresholdTemplate.vue'),
    meta: { title: '阈值模板管理' }
  },
  {
    path: '/history',
    name: 'history',
    component: () => import('./views/HistoryStore.vue'),
    meta: { title: '历史数据存储' }
  },
  { path: '/:pathMatch(.*)*', redirect: '/realtime' }
]

export default createRouter({
  // Wujie 子应用使用 hash 路由，避免与基座路由互相干扰
  history: createWebHashHistory(),
  routes
})
