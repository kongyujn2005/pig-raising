/**
 * 系统品牌命名（唯一命名入口）
 * 需要换名时只改这里，登录页、侧边栏、浏览器标题会同步更新。
 */
export const APP = {
  // 系统全称
  name: '云铸智造执行系统',
  // 侧边栏简称
  shortName: '云铸智造',
  // 英文名
  enName: 'YunZhu Manufacturing Execution System',
  // 侧边栏副标题
  subTitle: 'YunZhu MES',
  // 登录页标语
  slogan: '一单一码，从订单到设备全程可视',
  // 登录页能力点
  features: [
    '订单拉动生产 · 工单计划自动下达',
    '设备数据采集 · 状态实时监控预警',
    '质量过程控制 · 批次全链路溯源',
    '物料批次管控 · 库存实时预警'
  ],
  // 登录页架构说明
  architecture: 'ERP / PLM → 云铸智造执行系统 → DNC / PLC 三层集成架构',
  // 版本号
  version: 'V1.0'
}

export default APP
