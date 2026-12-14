// 本子系统模块清单：顺序与 portal/src/apps.js 中 env-monitor.modules 一致
// 基座点击二级菜单时以 props.module 下发中文模块名，由 App.vue 映射到子应用内路由
export const MODULES = [
  { key: 'sensor-link', title: '传感器通信对接', path: '/sensor-link', view: 'env.comm' },
  { key: 'data-collect', title: '环境数据采集', path: '/data-collect', view: 'env.collect' },
  { key: 'data-clean', title: '数据清洗过滤', path: '/data-clean', view: 'env.clean' },
  { key: 'realtime', title: '实时数据展示', path: '/realtime', view: 'env.realtime' },
  { key: 'threshold-config', title: '阈值参数配置', path: '/threshold-config', view: 'env.threshold' },
  { key: 'threshold-template', title: '阈值模板管理', path: '/threshold-template', view: 'env.template' },
  { key: 'history', title: '历史数据存储', path: '/history', view: 'env.history' }
]
