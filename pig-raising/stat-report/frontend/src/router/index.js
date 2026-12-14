import { createRouter, createWebHashHistory } from 'vue-router'
import { APP } from '../config'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layout/Layout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '生产看板' } },
      { path: 'base/workshop', name: 'workshop', component: () => import('../views/base/Workshop.vue'), meta: { title: '车间管理' } },
      { path: 'base/line', name: 'line', component: () => import('../views/base/Line.vue'), meta: { title: '产线管理' } },
      { path: 'base/device', name: 'device', component: () => import('../views/base/Device.vue'), meta: { title: '设备台账' } },
      { path: 'base/process', name: 'process', component: () => import('../views/base/Process.vue'), meta: { title: '工序管理' } },
      { path: 'base/material', name: 'material', component: () => import('../views/base/Material.vue'), meta: { title: '物料管理' } },
      { path: 'base/warehouse', name: 'warehouse', component: () => import('../views/base/Warehouse.vue'), meta: { title: '仓库管理' } },
      { path: 'base/route', name: 'route', component: () => import('../views/base/Route.vue'), meta: { title: '工艺路线' } },
      { path: 'order/customer', name: 'customer', component: () => import('../views/order/Customer.vue'), meta: { title: '客户管理' } },
      { path: 'order/sales', name: 'sales', component: () => import('../views/order/SalesOrder.vue'), meta: { title: '销售订单' } },
      { path: 'work/order', name: 'workOrder', component: () => import('../views/work/WorkOrder.vue'), meta: { title: '生产工单' } },
      { path: 'device/monitor', name: 'monitor', component: () => import('../views/device/Monitor.vue'), meta: { title: '设备监控' } },
      { path: 'device/alarm', name: 'alarm', component: () => import('../views/device/Alarm.vue'), meta: { title: '异常报警' } },
      { path: 'quality/inspection', name: 'inspection', component: () => import('../views/quality/Inspection.vue'), meta: { title: '质量检验' } },
      { path: 'quality/trace', name: 'trace', component: () => import('../views/quality/Trace.vue'), meta: { title: '质量溯源' } },
      { path: 'stock/inventory', name: 'inventory', component: () => import('../views/stock/Inventory.vue'), meta: { title: '库存查询' } },
      { path: 'stock/batch', name: 'batch', component: () => import('../views/stock/Batch.vue'), meta: { title: '物料批次' } },
      { path: 'stock/txn', name: 'txn', component: () => import('../views/stock/Txn.vue'), meta: { title: '出入库流水' } },
      { path: 'report/index', name: 'report', component: () => import('../views/report/Report.vue'), meta: { title: '统计报表' } },
      { path: 'system/user', name: 'user', component: () => import('../views/system/User.vue'), meta: { title: '用户管理' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('mes_token')
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token) {
    return { path: '/dashboard' }
  }
  return true
})

router.afterEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + APP.name
})

export default router
