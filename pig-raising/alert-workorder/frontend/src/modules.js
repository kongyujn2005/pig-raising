// 本子系统模块清单：顺序与 portal/src/apps.js 中 alert-workorder.modules 一致
export const MODULES = [
  { key: 'anomaly-judge', title: '异常预警判定', path: '/anomaly-judge' },
  { key: 'alarm-level', title: '告警等级划分', path: '/alarm-level' },
  { key: 'multi-push', title: '多渠道告警推送', path: '/multi-push' },
  { key: 'alarm-log', title: '告警日志记录', path: '/alarm-log' },
  { key: 'workorder-create', title: '预警工单创建', path: '/workorder-create' },
  { key: 'workorder-dispatch', title: '工单分派流转', path: '/workorder-dispatch' },
  { key: 'workorder-close', title: '工单闭环处置', path: '/workorder-close' }
]
