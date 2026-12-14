import { createRouter, createWebHashHistory } from 'vue-router'
import AppLayout from '../layout/AppLayout.vue'

const routes = [
  {
    path: '/',
    component: AppLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        component: () => import('../views/DashboardView.vue'),
        meta: { title: '综合态势大屏', desc: '全域设备态势与业务闭环实时可视化', fullscreen: true }
      },
      {
        path: 'auto',
        component: () => import('../views/AutoControlView.vue'),
        meta: { title: '自动调控联动', desc: '规则驱动 · 分级仲裁 · 执行校验 · 异常兜底' }
      },
      {
        path: 'strategy',
        component: () => import('../views/StrategyView.vue'),
        meta: { title: '联动策略配置', desc: '规则的定义者与下发者' }
      },
      {
        path: 'devices',
        component: () => import('../views/DeviceLedgerView.vue'),
        meta: { title: '设备台账管理', desc: '统一设备身份体系与资产底座' }
      },
      {
        path: 'monitor',
        component: () => import('../views/MonitorView.vue'),
        meta: { title: '设备在线监测', desc: '状态感知入口与执行结果校验出口' }
      },
      {
        path: 'control',
        component: () => import('../views/ControlView.vue'),
        meta: { title: '设备远程控制', desc: '人工接管通道与自动规则仲裁' }
      },
      {
        path: 'alarms',
        component: () => import('../views/AlarmsView.vue'),
        meta: { title: '设备故障告警', desc: '故障发现 · 通知 · 工单 · 恢复同步' }
      },
      {
        path: 'videos',
        component: () => import('../views/VideoView.vue'),
        meta: { title: '视频监控联动', desc: '调控过程的可视化记录仪' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '设备监控'} · 智牧云`
})

export default router
