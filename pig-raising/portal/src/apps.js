/**
 * 子系统注册表（全组唯一入口）
 *
 * 基座左侧一级菜单 = 本数组顺序；二级菜单 = 每条记录的 modules。
 * 接入流程：组员在群里报「菜单名 + 前端地址 + 后端端口」，
 * 由组长在此填写 url 并把 enabled 置为 true，基座即会加载该子系统。
 *
 * 字段说明：
 *   name        子系统目录名，也是 Wujie 微应用唯一名称，禁止重复
 *   title       菜单显示名称
 *   url         子系统前端访问地址，未接入时留空字符串
 *   port        子系统前端端口（3100 段）
 *   backendPort 子系统后端端口（8100 段）
 *   db          该子系统独占的 MySQL 库名
 *   enabled     false = 待接入（菜单显示灰标），true = 已接入并加载
 *   modules     二级菜单模块名，点击时以 props.module 传给子应用
 */
export const apps = [
  {
    name: 'env-monitor',
    title: '环境感知与数据采集',
    url: 'http://localhost:3101',
    port: 3101,
    backendPort: 8101,
    db: 'env_monitor',
    enabled: true,
    modules: [
      '传感器通信对接',
      '环境数据采集',
      '数据清洗过滤',
      '实时数据展示',
      '阈值参数配置',
      '阈值模板管理',
      '历史数据存储'
    ]
  },
  {
    name: 'alert-workorder',
    title: '预警告警与工单处置',
    url: 'http://localhost:3102',
    port: 3102,
    backendPort: 8102,
    db: 'alert_workorder',
    enabled: true,
    modules: [
      '异常预警判定',
      '告警等级划分',
      '多渠道告警推送',
      '告警日志记录',
      '预警工单创建',
      '工单分派流转',
      '工单闭环处置'
    ]
  },
  {
    name: 'device-control',
    title: '设备监控与联动控制',
    url: 'http://localhost:3103',
    port: 3103,
    backendPort: 8103,
    db: 'device_control',
    enabled: true,
    modules: [
      '自动调控联动',
      '联动策略配置',
      '设备台账管理',
      '设备在线监测',
      '设备远程控制',
      '设备故障告警',
      '视频监控联动'
    ]
  },
  {
    name: 'farm-business',
    title: '养殖业务管理',
    url: 'http://localhost:3104',
    port: 3104,
    backendPort: 8104,
    db: 'farm_business',
    enabled: true,
    modules: [
      '养殖栏舍管理',
      '栏舍分区管理',
      '畜禽档案管理',
      '饲喂管理',
      '饮水监测',
      '养殖健康分析',
      '疫病异常上报'
    ]
  },
  {
    name: 'stat-report',
    title: '数据统计与报表分析',
    url: 'http://localhost:3105',
    port: 3105,
    backendPort: 8105,
    db: 'stat_report',
    enabled: true,
    modules: [
      '数据查询导出',
      '统计分析报表',
      '能耗统计',
      '环境趋势分析',
      '告警统计分析'
    ]
  },
  {
    name: 'system-base',
    title: '系统基础支撑',
    url: 'http://localhost:3106',
    port: 3106,
    backendPort: 8106,
    db: 'system_base',
    enabled: true,
    modules: [
      '人员权限管理',
      '角色定义管理',
      '操作日志审计',
      '系统基础配置',
      '系统备份与恢复'
    ]
  }
]

/** 按 name 查找子系统 */
export function findApp(name) {
  return apps.find((app) => app.name === name)
}

export default apps
