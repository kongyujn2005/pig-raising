import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/anomaly-judge' },
  {
    path: '/anomaly-judge',
    name: 'anomaly-judge',
    component: () => import('./views/AnomalyJudge.vue'),
    meta: { title: '异常预警判定' }
  },
  {
    path: '/alarm-level',
    name: 'alarm-level',
    component: () => import('./views/AlarmLevel.vue'),
    meta: { title: '告警等级划分' }
  },
  {
    path: '/multi-push',
    name: 'multi-push',
    component: () => import('./views/MultiPush.vue'),
    meta: { title: '多渠道告警推送' }
  },
  {
    path: '/alarm-log',
    name: 'alarm-log',
    component: () => import('./views/AlarmLog.vue'),
    meta: { title: '告警日志记录' }
  },
  {
    path: '/workorder-create',
    name: 'workorder-create',
    component: () => import('./views/WorkorderCreate.vue'),
    meta: { title: '预警工单创建' }
  },
  {
    path: '/workorder-dispatch',
    name: 'workorder-dispatch',
    component: () => import('./views/WorkorderDispatch.vue'),
    meta: { title: '工单分派流转' }
  },
  {
    path: '/workorder-close',
    name: 'workorder-close',
    component: () => import('./views/WorkorderClose.vue'),
    meta: { title: '工单闭环处置' }
  },
  { path: '/:pathMatch(.*)*', redirect: '/anomaly-judge' }
]

export default createRouter({
  // Wujie 子应用使用 hash 路由，避免与基座路由互相干扰
  history: createWebHashHistory(),
  routes
})
