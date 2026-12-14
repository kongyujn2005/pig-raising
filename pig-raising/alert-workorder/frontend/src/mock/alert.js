// 预警告警与工单处置 —— 演示数据
// 后端（8102）就绪后删除本文件，并把 api/alert.js 中的调用改为 request.get('/...) 真实接口

// 异常预警判定：判定规则
export const judgeRules = [
  { id: 1, name: '高温持续判定', metric: '温度', condition: '> 28 ℃', duration: '10 分钟', level: '较重', enabled: true, hit: 12 },
  { id: 2, name: '低温预警判定', metric: '温度', condition: '< 18 ℃', duration: '15 分钟', level: '较重', enabled: true, hit: 5 },
  { id: 3, name: '氨气超限判定', metric: '氨气', condition: '> 20 ppm', duration: '5 分钟', level: '严重', enabled: true, hit: 21 },
  { id: 4, name: '二氧化碳积聚判定', metric: '二氧化碳', condition: '> 1500 ppm', duration: '10 分钟', level: '严重', enabled: true, hit: 7 },
  { id: 5, name: '湿度异常判定', metric: '湿度', condition: '> 85 %', duration: '20 分钟', level: '一般', enabled: true, hit: 9 },
  { id: 6, name: '光照不足判定', metric: '光照', condition: '< 80 lx', duration: '30 分钟', level: '一般', enabled: false, hit: 2 },
  { id: 7, name: '设备离线判定', metric: '采集状态', condition: '= 离线', duration: '3 分钟', level: '紧急', enabled: true, hit: 3 }
]

// 异常预警判定：本次判定命中项
export const judgeHits = [
  { id: 1, ruleName: '氨气超限判定', barn: '2号栏舍', metric: '氨气', value: '26.4 ppm', threshold: '> 20 ppm', keep: '持续 7 分钟', level: '严重', hitTime: '2026-12-14 09:30:00' },
  { id: 2, ruleName: '高温持续判定', barn: '1号栏舍', metric: '温度', value: '29.2 ℃', threshold: '> 28 ℃', keep: '持续 12 分钟', level: '较重', hitTime: '2026-12-14 09:30:00' },
  { id: 3, ruleName: '设备离线判定', barn: '2号栏舍', metric: '采集状态', value: '离线', threshold: '= 离线', keep: '持续 82 分钟', level: '紧急', hitTime: '2026-12-14 09:30:00' },
  { id: 4, ruleName: '湿度异常判定', barn: '3号栏舍', metric: '湿度', value: '87.5 %', threshold: '> 85 %', keep: '持续 24 分钟', level: '一般', hitTime: '2026-12-14 09:30:00' }
]

// 告警等级划分
export const alarmLevels = [
  { id: 1, name: '一般', color: '#409eff', respondMinutes: 240, escalate: '24 小时内同类告警累计 3 次升级为较重', channels: '站内消息', enabled: true },
  { id: 2, name: '较重', color: '#e6a23c', respondMinutes: 60, escalate: '1 小时内未确认升级为严重', channels: '站内消息、邮件', enabled: true },
  { id: 3, name: '严重', color: '#f56c6c', respondMinutes: 30, escalate: '30 分钟内未处置自动升级为紧急', channels: '站内消息、短信、邮件', enabled: true },
  { id: 4, name: '紧急', color: '#c0392b', respondMinutes: 10, escalate: '置顶推送并电话通知场长', channels: '全渠道推送', enabled: true }
]

// 多渠道告警推送：渠道
export const pushChannels = [
  { key: 'inapp', name: '站内消息', enabled: true, target: 'Web 消息中心，未读数红点提醒', sent: 326, lastSent: '2026-12-14 09:30:02' },
  { key: 'sms', name: '短信', enabled: true, target: '值班手机号 3 个（138****6621 等）', sent: 88, lastSent: '2026-12-14 09:12:35' },
  { key: 'email', name: '邮件', enabled: true, target: '农场主管邮箱 2 个', sent: 41, lastSent: '2026-12-14 08:47:19' },
  { key: 'wecom', name: '企业微信 / 飞书', enabled: false, target: '养殖告警机器人 Webhook', sent: 0, lastSent: '—' }
]

// 多渠道告警推送：推送记录
export const pushRecords = [
  { id: 1, time: '2026-12-14 09:30:02', alarmNo: 'AL-20261214-0031', level: '严重', channel: '站内消息', receiver: '值班看板', content: '2号栏舍氨气 26.4ppm 超阈值', result: '成功', cost: '0.2s' },
  { id: 2, time: '2026-12-14 09:30:03', alarmNo: 'AL-20261214-0031', level: '严重', channel: '短信', receiver: '138****6621', content: '2号栏舍氨气 26.4ppm 超阈值', result: '成功', cost: '1.4s' },
  { id: 3, time: '2026-12-14 09:30:04', alarmNo: 'AL-20261214-0031', level: '严重', channel: '邮件', receiver: 'farm-master@demo.com', content: '2号栏舍氨气 26.4ppm 超阈值', result: '成功', cost: '2.1s' },
  { id: 4, time: '2026-12-14 09:12:35', alarmNo: 'AL-20261214-0029', level: '较重', channel: '站内消息', receiver: '值班看板', content: '1号栏舍温度 29.2℃ 超阈值', result: '成功', cost: '0.3s' },
  { id: 5, time: '2026-12-14 09:12:36', alarmNo: 'AL-20261214-0029', level: '较重', channel: '短信', receiver: '139****3382', content: '1号栏舍温度 29.2℃ 超阈值', result: '失败（运营商超时）', cost: '15.0s' },
  { id: 6, time: '2026-12-14 08:47:19', alarmNo: 'AL-20261214-0026', level: '一般', channel: '站内消息', receiver: '值班看板', content: '3号栏舍湿度 87.5% 超阈值', result: '成功', cost: '0.2s' },
  { id: 7, time: '2026-12-14 08:10:41', alarmNo: 'AL-20261214-0024', level: '紧急', channel: '站内消息', receiver: '值班看板', content: '2号栏舍二氧化碳传感器离线', result: '成功', cost: '0.1s' },
  { id: 8, time: '2026-12-14 08:10:42', alarmNo: 'AL-20261214-0024', level: '紧急', channel: '短信', receiver: '138****6621', content: '2号栏舍二氧化碳传感器离线', result: '成功', cost: '1.1s' }
]

// 告警日志记录
export const alarmLogs = [
  { id: 31, alarmNo: 'AL-20261214-0031', time: '2026-12-14 09:28:41', barn: '2号栏舍', metric: '氨气', value: '26.4 ppm', threshold: '> 20 ppm', level: '严重', status: '未处理' },
  { id: 30, alarmNo: 'AL-20261214-0030', time: '2026-12-14 09:21:06', barn: '1号栏舍', metric: '温度', value: '29.2 ℃', threshold: '> 28 ℃', level: '较重', status: '已生成工单' },
  { id: 29, alarmNo: 'AL-20261214-0029', time: '2026-12-14 09:12:20', barn: '1号栏舍', metric: '温度', value: '28.6 ℃', threshold: '> 28 ℃', level: '较重', status: '已恢复' },
  { id: 28, alarmNo: 'AL-20261214-0028', time: '2026-12-14 09:03:55', barn: '3号栏舍', metric: '湿度', value: '87.5 %', threshold: '> 85 %', level: '一般', status: '未处理' },
  { id: 27, alarmNo: 'AL-20261214-0027', time: '2026-12-14 08:52:31', barn: '2号栏舍', metric: '二氧化碳', value: '1586 ppm', threshold: '> 1500 ppm', level: '严重', status: '已恢复' },
  { id: 26, alarmNo: 'AL-20261214-0026', time: '2026-12-14 08:47:10', barn: '3号栏舍', metric: '湿度', value: '86.1 %', threshold: '> 85 %', level: '一般', status: '已生成工单' },
  { id: 25, alarmNo: 'AL-20261214-0025', time: '2026-12-14 08:32:44', barn: '1号栏舍', metric: '氨气', value: '21.8 ppm', threshold: '> 20 ppm', level: '严重', status: '已恢复' },
  { id: 24, alarmNo: 'AL-20261214-0024', time: '2026-12-14 08:10:30', barn: '2号栏舍', metric: '采集状态', value: '离线', threshold: '= 离线', level: '紧急', status: '处理中' },
  { id: 23, alarmNo: 'AL-20261214-0023', time: '2026-12-14 07:58:12', barn: '4号栏舍', metric: '温度', value: '17.4 ℃', threshold: '< 18 ℃', level: '较重', status: '已闭环' },
  { id: 22, alarmNo: 'AL-20261214-0022', time: '2026-12-14 07:41:09', barn: '1号栏舍', metric: '湿度', value: '88.9 %', threshold: '> 85 %', level: '一般', status: '已恢复' },
  { id: 21, alarmNo: 'AL-20261214-0021', time: '2026-12-14 07:20:37', barn: '2号栏舍', metric: '氨气', value: '24.2 ppm', threshold: '> 20 ppm', level: '严重', status: '已闭环' },
  { id: 20, alarmNo: 'AL-20261214-0020', time: '2026-12-14 06:55:03', barn: '3号栏舍', metric: '二氧化碳', value: '1620 ppm', threshold: '> 1500 ppm', level: '严重', status: '已闭环' },
  { id: 19, alarmNo: 'AL-20261213-0019', time: '2026-12-13 22:14:48', barn: '4号栏舍', metric: '温度', value: '30.1 ℃', threshold: '> 28 ℃', level: '较重', status: '已闭环' },
  { id: 18, alarmNo: 'AL-20261213-0018', time: '2026-12-13 21:03:26', barn: '1号栏舍', metric: '氨气', value: '22.5 ppm', threshold: '> 20 ppm', level: '严重', status: '已闭环' },
  { id: 17, alarmNo: 'AL-20261213-0017', time: '2026-12-13 20:47:11', barn: '2号栏舍', metric: '湿度', value: '86.8 %', threshold: '> 85 %', level: '一般', status: '已恢复' },
  { id: 16, alarmNo: 'AL-20261213-0016', time: '2026-12-13 19:32:55', barn: '3号栏舍', metric: '光照', value: '62 lx', threshold: '< 80 lx', level: '一般', status: '已恢复' },
  { id: 15, alarmNo: 'AL-20261213-0015', time: '2026-12-13 18:10:02', barn: '4号栏舍', metric: '温度', value: '17.1 ℃', threshold: '< 18 ℃', level: '较重', status: '已闭环' },
  { id: 14, alarmNo: 'AL-20261213-0014', time: '2026-12-13 16:28:39', barn: '1号栏舍', metric: '二氧化碳', value: '1533 ppm', threshold: '> 1500 ppm', level: '严重', status: '已闭环' },
  { id: 13, alarmNo: 'AL-20261213-0013', time: '2026-12-13 15:05:20', barn: '2号栏舍', metric: '氨气', value: '20.7 ppm', threshold: '> 20 ppm', level: '严重', status: '已恢复' },
  { id: 12, alarmNo: 'AL-20261213-0012', time: '2026-12-13 13:41:07', barn: '3号栏舍', metric: '湿度', value: '85.4 %', threshold: '> 85 %', level: '一般', status: '已闭环' }
]

// 预警工单创建：可选的来源告警
export const alarmSources = [
  { alarmNo: 'AL-20261214-0031', label: 'AL-20261214-0031 · 2号栏舍 氨气 26.4ppm（严重）', barn: '2号栏舍', level: '严重' },
  { alarmNo: 'AL-20261214-0030', label: 'AL-20261214-0030 · 1号栏舍 温度 29.2℃（较重）', barn: '1号栏舍', level: '较重' },
  { alarmNo: 'AL-20261214-0028', label: 'AL-20261214-0028 · 3号栏舍 湿度 87.5%（一般）', barn: '3号栏舍', level: '一般' },
  { alarmNo: 'AL-20261214-0024', label: 'AL-20261214-0024 · 2号栏舍 采集状态 离线（紧急）', barn: '2号栏舍', level: '紧急' }
]

// 预警工单创建：最近创建的工单
export const recentWorkorders = [
  { orderNo: 'WO-20261214-0008', sourceAlarm: 'AL-20261214-0030', barn: '1号栏舍', desc: '舍内温度持续偏高，需检查风机与水帘运行状态', priority: '高', expectTime: '2026-12-14 12:00:00', status: '待分派', createdBy: 'kongyujn2005', createdAt: '2026-12-14 09:22:10' },
  { orderNo: 'WO-20261214-0007', sourceAlarm: 'AL-20261214-0026', barn: '3号栏舍', desc: '湿度偏高，检查饮水器漏水与通风时长', priority: '中', expectTime: '2026-12-14 18:00:00', status: '处理中', createdBy: 'kongyujn2005', createdAt: '2026-12-14 08:50:33' },
  { orderNo: 'WO-20261214-0006', sourceAlarm: 'AL-20261214-0024', barn: '2号栏舍', desc: '二氧化碳传感器离线，排查供电与网关链路', priority: '紧急', expectTime: '2026-12-14 10:30:00', status: '处理中', createdBy: 'system', createdAt: '2026-12-14 08:12:04' },
  { orderNo: 'WO-20261214-0005', sourceAlarm: 'AL-20261214-0023', barn: '4号栏舍', desc: '夜间温度偏低，检查保温灯与门窗封闭', priority: '中', expectTime: '2026-12-14 11:00:00', status: '已闭环', createdBy: 'system', createdAt: '2026-12-14 07:59:47' }
]

// 工单分派流转：待分派工单
export const dispatchOrders = [
  { orderNo: 'WO-20261214-0008', barn: '1号栏舍', sourceAlarm: 'AL-20261214-0030', desc: '舍内温度持续偏高，需检查风机与水帘运行状态', level: '较重', priority: '高', createdAt: '2026-12-14 09:22:10', waitMinutes: 18 },
  { orderNo: 'WO-20261214-0009', barn: '2号栏舍', sourceAlarm: 'AL-20261214-0031', desc: '氨气浓度超限，需加强通风并清理粪污', level: '严重', priority: '紧急', createdAt: '2026-12-14 09:31:02', waitMinutes: 9 },
  { orderNo: 'WO-20261214-0010', barn: '3号栏舍', sourceAlarm: 'AL-20261214-0028', desc: '舍内湿度偏高，核查饮水线是否渗漏', level: '一般', priority: '中', createdAt: '2026-12-14 09:06:55', waitMinutes: 33 }
]

// 工单分派流转：可指派的处理人
export const handlers = [
  { name: '张伟', role: '饲养组长', open: 2 },
  { name: '李静', role: '环控专员', open: 1 },
  { name: '王强', role: '设备维修', open: 3 },
  { name: '赵敏', role: '兽医', open: 0 }
]

// 工单分派流转：流转记录（按工单号索引）
export const flowRecords = {
  'WO-20261214-0008': [
    { time: '2026-12-14 09:22:10', title: '工单创建', desc: '由告警 AL-20261214-0030 自动生成，优先级 高', type: 'primary' }
  ],
  'WO-20261214-0007': [
    { time: '2026-12-14 08:50:33', title: '工单创建', desc: '由告警 AL-20261214-0026 自动生成，优先级 中', type: 'primary' },
    { time: '2026-12-14 09:02:12', title: '已分派', desc: '分派给 李静（环控专员），要求 4 小时内完成', type: 'warning' },
    { time: '2026-12-14 09:15:40', title: '开始处置', desc: '李静已到现场，检查通风与饮水器', type: 'success' }
  ],
  'WO-20261214-0006': [
    { time: '2026-12-14 08:12:04', title: '工单创建', desc: '由告警 AL-20261214-0024 自动生成，优先级 紧急', type: 'primary' },
    { time: '2026-12-14 08:14:31', title: '已分派', desc: '分派给 王强（设备维修），要求 2 小时内完成', type: 'warning' },
    { time: '2026-12-14 08:40:09', title: '开始处置', desc: '已排查网关链路，怀疑传感器供电模块异常', type: 'success' }
  ]
}

// 工单闭环处置：处理中工单
export const processingOrders = [
  { orderNo: 'WO-20261214-0007', barn: '3号栏舍', desc: '舍内湿度偏高，核查饮水线是否渗漏', level: '一般', priority: '中', handler: '李静', assignedAt: '2026-12-14 09:02:12', deadline: '2026-12-14 13:00:00', status: '处理中' },
  { orderNo: 'WO-20261214-0006', barn: '2号栏舍', desc: '二氧化碳传感器离线，排查供电与网关链路', level: '紧急', priority: '紧急', handler: '王强', assignedAt: '2026-12-14 08:14:31', deadline: '2026-12-14 10:14:31', status: '处理中' },
  { orderNo: 'WO-20261214-0004', barn: '1号栏舍', desc: '氨气浓度短时超限，需检查清粪频次', level: '严重', priority: '高', handler: '张伟', assignedAt: '2026-12-14 06:20:18', deadline: '2026-12-14 09:20:18', status: '已超期' }
]
