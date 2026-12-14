/* ============ 静态示例数据（仅作界面展示） ============ */
window.VIEWS = {};

window.DATA = (() => {
  // 确定性伪随机（每次加载生成一致的示例数据）
  let seed = 20261211;
  const rnd = () => { seed |= 0; seed = (seed + 0x6D2B79F5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  const walk = (n, base, amp, min, max) => { const a = []; let v = base; for (let i = 0; i < n; i++) { v += (rnd() - 0.5) * amp; v = Math.max(min, Math.min(max, v)); a.push(+v.toFixed(1)); } return a; };
  const hours = Array.from({ length: 24 }, (_, i) => String(i).padStart(2, '0') + ':00');
  const days = Array.from({ length: 30 }, (_, i) => { const d = new Date(2026, 10, 12 + i); return (d.getMonth() + 1) + '/' + d.getDate(); });
  const week = ['12-05', '12-06', '12-07', '12-08', '12-09', '12-10', '12-11'];

  // 环境参数定义
  const PARAMS = [
    { k: 'temp', n: '温度', u: '°C', dec: 1, lo: 18, hi: 32 },
    { k: 'hum', n: '湿度', u: '%', dec: 0, lo: 55, hi: 75 },
    { k: 'nh3', n: '氨气', u: 'ppm', dec: 1, lo: 0, hi: 15 },
    { k: 'co2', n: 'CO₂', u: 'ppm', dec: 0, lo: 0, hi: 3000 },
    { k: 'lux', n: '光照', u: 'lx', dec: 0, lo: 50, hi: 400 },
    { k: 'pm', n: 'PM2.5', u: 'μg/m³', dec: 0, lo: 0, hi: 80 }
  ];

  // 栏舍
  const BARNS = [
    { id: 'A1', name: 'A1 育肥舍', type: '育肥舍', cap: 600, count: 572, mgr: '王强', env: { temp: 26.4, hum: 63, nh3: 8.2, co2: 1850, lux: 220, pm: 42 }, st: 'ok' },
    { id: 'A2', name: 'A2 育肥舍', type: '育肥舍', cap: 600, count: 588, mgr: '王强', env: { temp: 33.6, hum: 70, nh3: 12.4, co2: 2600, lux: 180, pm: 56 }, st: 'danger' },
    { id: 'A3', name: 'A3 育肥舍', type: '育肥舍', cap: 600, count: 540, mgr: '赵敏', env: { temp: 27.1, hum: 61, nh3: 7.5, co2: 1720, lux: 240, pm: 38 }, st: 'ok' },
    { id: 'B1', name: 'B1 保育舍', type: '保育舍', cap: 420, count: 396, mgr: '李娟', env: { temp: 28.2, hum: 58, nh3: 6.1, co2: 1980, lux: 260, pm: 30 }, st: 'ok' },
    { id: 'B2', name: 'B2 保育舍', type: '保育舍', cap: 420, count: 380, mgr: '李娟', env: { temp: 30.4, hum: 66, nh3: 9.8, co2: 2150, lux: 210, pm: 44 }, st: 'warn' },
    { id: 'C1', name: 'C1 产房', type: '产房', cap: 160, count: 128, mgr: '孙倩', env: { temp: 24.8, hum: 55, nh3: 5.2, co2: 1520, lux: 150, pm: 26 }, st: 'ok' },
    { id: 'D1', name: 'D1 隔离舍', type: '隔离舍', cap: 120, count: 46, mgr: '周平', env: { temp: 25.6, hum: 60, nh3: 4.8, co2: 1310, lux: 90, pm: 22 }, st: 'ok' },
    { id: 'E1', name: 'E1 后备舍', type: '后备舍', cap: 300, count: 214, mgr: '赵敏', env: { temp: 28.9, hum: 64, nh3: 8.6, co2: 1900, lux: 200, pm: 40 }, st: 'ok' }
  ];

  // 阈值模板
  const TEMPLATES = [
    { id: 'TPL-01', name: '育肥舍标准', desc: '适用育肥阶段猪群，兼顾通风与保温', rules: { temp: [18, 32], hum: [55, 75], nh3: [0, 15], co2: [0, 3000] }, applied: ['A1', 'A2', 'A3'], up: '2026-11-28' },
    { id: 'TPL-02', name: '保育舍标准', desc: '保育猪对温度更敏感，波动控制更严格', rules: { temp: [24, 30], hum: [55, 70], nh3: [0, 12], co2: [0, 2500] }, applied: ['B1', 'B2'], up: '2026-11-20' },
    { id: 'TPL-03', name: '产房专用', desc: '母猪产房低温高洁净度要求', rules: { temp: [22, 26], hum: [50, 65], nh3: [0, 10], co2: [0, 2000] }, applied: ['C1'], up: '2026-12-02' }
  ];

  // 网关与传感器
  const GATEWAYS = [
    { id: 'GW-01', proto: 'MQTT（4G）', ip: '10.8.1.11', on: true, devs: 42, lat: 86, up: '32天' },
    { id: 'GW-02', proto: 'Modbus-TCP（以太网）', ip: '10.8.1.12', on: true, devs: 28, lat: 45, up: '15天' },
    { id: 'GW-03', proto: 'LoRa 无线（470MHz）', ip: '10.8.1.13', on: true, devs: 18, lat: 210, up: '7天' }
  ];
  const SENSORS = [
    { id: 'S-A1-01', barn: 'A1', type: '温湿度一体', proto: 'Modbus-RTU', gw: 'GW-01', sig: 4, hb: '2秒前', lat: 45, st: 'on' },
    { id: 'S-A1-02', barn: 'A1', type: '氨气变送器', proto: 'Modbus-RTU', gw: 'GW-01', sig: 3, hb: '5秒前', lat: 62, st: 'on' },
    { id: 'S-A1-03', barn: 'A1', type: 'CO₂传感器', proto: 'Modbus-RTU', gw: 'GW-01', sig: 3, hb: '8秒前', lat: 51, st: 'on' },
    { id: 'S-A2-01', barn: 'A2', type: '温湿度一体', proto: 'LoRa', gw: 'GW-03', sig: 2, hb: '1分钟前', lat: 236, st: 'warn' },
    { id: 'S-A2-02', barn: 'A2', type: '光照度计', proto: 'LoRa', gw: 'GW-03', sig: 3, hb: '6秒前', lat: 198, st: 'on' },
    { id: 'S-A3-01', barn: 'A3', type: '温湿度一体', proto: 'Modbus-RTU', gw: 'GW-01', sig: 4, hb: '3秒前', lat: 48, st: 'on' },
    { id: 'S-A3-02', barn: 'A3', type: '粉尘传感器', proto: 'Modbus-RTU', gw: 'GW-01', sig: 3, hb: '4秒前', lat: 55, st: 'on' },
    { id: 'S-B1-01', barn: 'B1', type: '温湿度一体', proto: 'MQTT', gw: 'GW-01', sig: 4, hb: '2秒前', lat: 72, st: 'on' },
    { id: 'S-B1-02', barn: 'B1', type: '氨气变送器', proto: 'MQTT', gw: 'GW-01', sig: 3, hb: '7秒前', lat: 88, st: 'on' },
    { id: 'S-B2-01', barn: 'B2', type: '温湿度一体', proto: 'LoRa', gw: 'GW-03', sig: 2, hb: '12秒前', lat: 254, st: 'warn' },
    { id: 'S-C1-01', barn: 'C1', type: '温湿度一体', proto: 'Modbus-TCP', gw: 'GW-02', sig: 4, hb: '1秒前', lat: 31, st: 'on' },
    { id: 'S-C1-02', barn: 'C1', type: 'CO₂传感器', proto: 'Modbus-TCP', gw: 'GW-02', sig: 4, hb: '2秒前', lat: 38, st: 'on' },
    { id: 'S-D1-01', barn: 'D1', type: '温湿度一体', proto: 'LoRa', gw: 'GW-03', sig: 1, hb: '2小时前', lat: 0, st: 'off' },
    { id: 'S-D1-02', barn: 'D1', type: '氨气变送器', proto: 'LoRa', gw: 'GW-03', sig: 3, hb: '9秒前', lat: 187, st: 'on' },
    { id: 'S-E1-01', barn: 'E1', type: '温湿度一体', proto: 'MQTT', gw: 'GW-01', sig: 3, hb: '5秒前', lat: 79, st: 'on' },
    { id: 'S-E1-02', barn: 'E1', type: '粉尘传感器', proto: 'MQTT', gw: 'GW-01', sig: 3, hb: '6秒前', lat: 84, st: 'on' }
  ];

  // 采集任务
  const COLLECT_TASKS = [
    { name: 'A1 舍环境采集', barn: 'A1', params: '温湿度/氨气/CO₂', freq: '10秒/次', on: true, last: '08:31:22', today: '1.24万条' },
    { name: 'A2 舍环境采集', barn: 'A2', params: '温湿度/光照/PM2.5', freq: '10秒/次', on: true, last: '08:31:20', today: '1.18万条' },
    { name: 'A3 舍环境采集', barn: 'A3', params: '全参数', freq: '10秒/次', on: true, last: '08:31:21', today: '1.26万条' },
    { name: 'B1/B2 保育环境采集', barn: 'B1', params: '温湿度/氨气', freq: '15秒/次', on: true, last: '08:31:18', today: '0.92万条' },
    { name: 'C1 产房精细采集', barn: 'C1', params: '全参数', freq: '5秒/次', on: true, last: '08:31:22', today: '2.06万条' },
    { name: 'D1 隔离舍采集', barn: 'D1', params: '温湿度/氨气', freq: '30秒/次', on: false, last: '06:12:40', today: '0.12万条' }
  ];

  // 清洗规则
  const CLEAN_RULES = [
    { name: '异常值剔除', type: '规则过滤', desc: '超出物理量程或偏离均值 ±3σ 判为异常并剔除', hits: 842, on: true },
    { name: '缺失补全', type: '插值修复', desc: '短时缺失按前后 5 分钟线性插值补全', hits: 316, on: true },
    { name: '滑动平滑', type: '降噪处理', desc: '3 点滑动窗口均值滤波，抑制毛刺', hits: 2210, on: true },
    { name: '重复去重', type: '去重过滤', desc: '相同时间戳重复上报保留最后一条', hits: 96, on: true },
    { name: '时间校准', type: '对齐归一', desc: '统一对齐至整秒时间轴', hits: 1265, on: true }
  ];

  // 预警判定规则
  const JUDGE_RULES = [
    { param: '温度', cond: '> 32°C 且持续 5 分钟', level: '严重', on: true, hits: 36 },
    { param: '温度', cond: '< 16°C 且持续 10 分钟', level: '一般', on: true, hits: 12 },
    { param: '氨气', cond: '> 15 ppm 且持续 3 分钟', level: '严重', on: true, hits: 21 },
    { param: 'CO₂', cond: '> 3000 ppm 且持续 10 分钟', level: '一般', on: true, hits: 18 },
    { param: '湿度', cond: '> 80% 且持续 15 分钟', level: '提示', on: true, hits: 44 },
    { param: '数据异常', cond: '传感器 5 分钟无心跳', level: '紧急', on: true, hits: 3 }
  ];

  // 告警等级
  const LEVELS = [
    { name: '提示', color: 'info', sla: '2小时内响应', range: '值班员', month: 126 },
    { name: '一般', color: 'warn', sla: '1小时内响应', range: '值班员+技术员', month: 58 },
    { name: '严重', color: 'severe', sla: '15分钟内响应', range: '全员+短信推送', month: 12 },
    { name: '紧急', color: 'danger', sla: '5分钟内响应', range: '全员+电话+广播', month: 2 }
  ];

  // 推送渠道
  const CHANNELS = [
    { name: '短信', provider: '阿里云短信服务', on: true, sent: 1892, rate: 99.2, delay: '≈3秒' },
    { name: '电话语音', provider: '容联云通讯', on: true, sent: 56, rate: 98.1, delay: '≈8秒' },
    { name: '微信服务号', provider: '企业微信应用', on: true, sent: 2203, rate: 99.8, delay: '≈1秒' },
    { name: '邮件', provider: 'SMTP 邮件网关', on: false, sent: 341, rate: 96.5, delay: '≈12秒' },
    { name: '现场声光广播', provider: '栏舍本地设备', on: true, sent: 47, rate: 100, delay: '即时' }
  ];

  // 告警日志（静态）
  const ALARMS = [
    { t: '12-11 08:42', barn: 'A2', param: '温度', val: '36.2 °C', th: '> 32 °C 持续5min', lv: '严重', st: '已派单' },
    { t: '12-11 08:15', barn: 'B2', param: '氨气', val: '16.8 ppm', th: '> 15 ppm 持续3min', lv: '严重', st: '已确认' },
    { t: '12-11 07:56', barn: 'A2', param: 'CO₂', val: '3240 ppm', th: '> 3000 ppm 持续10min', lv: '一般', st: '已闭环' },
    { t: '12-11 06:30', barn: 'D1', param: '通信', val: 'S-D1-01 离线', th: '5分钟无心跳', lv: '紧急', st: '已派单' },
    { t: '12-10 23:41', barn: 'B1', param: '湿度', val: '82 %', th: '> 80% 持续15min', lv: '提示', st: '已闭环' },
    { t: '12-10 21:08', barn: 'E1', param: '温度', val: '34.7 °C', th: '> 32 °C 持续5min', lv: '严重', st: '已闭环' },
    { t: '12-10 18:22', barn: 'A1', param: 'PM2.5', val: '96 μg/m³', th: '> 80 μg/m³ 持续10min', lv: '一般', st: '已闭环' },
    { t: '12-10 15:47', barn: 'B2', param: '温度', val: '33.1 °C', th: '> 32 °C 持续5min', lv: '严重', st: '已闭环' },
    { t: '12-10 11:30', barn: 'C1', param: 'CO₂', val: '2870 ppm', th: '> 2500 ppm 持续10min', lv: '提示', st: '已闭环' },
    { t: '12-09 22:15', barn: 'A3', param: '氨气', val: '17.2 ppm', th: '> 15 ppm 持续3min', lv: '严重', st: '已闭环' },
    { t: '12-09 14:02', barn: 'B1', param: '湿度', val: '84 %', th: '> 80% 持续15min', lv: '提示', st: '已闭环' },
    { t: '12-09 09:26', barn: 'A2', param: '温度', val: '35.8 °C', th: '> 32 °C 持续5min', lv: '严重', st: '已闭环' },
    { t: '12-08 20:44', barn: 'E1', param: 'CO₂', val: '3120 ppm', th: '> 3000 ppm 持续10min', lv: '一般', st: '已闭环' },
    { t: '12-08 08:12', barn: 'B2', param: '氨气', val: '15.6 ppm', th: '> 15 ppm 持续3min', lv: '一般', st: '已闭环' }
  ];

  // 工单（看板）
  const ORDERS = {
    todo: [
      { id: 'WO-1211-06', title: 'A2舍温度超限现场核查', barn: 'A2', lv: '严重', t: '08:45', src: '告警自动生成' },
      { id: 'WO-1211-05', title: 'D1舍 S-D1-01 传感器离线检修', barn: 'D1', lv: '紧急', t: '06:35', src: '告警自动生成' },
      { id: 'WO-1211-04', title: 'B2舍通风量调优', barn: 'B2', lv: '一般', t: '08:10', src: '值班员手动创建' }
    ],
    doing: [
      { id: 'WO-1211-03', title: 'B2舍氨气超标排查', barn: 'B2', lv: '严重', who: '李工（技术员）', t: '08:20', src: '告警自动生成' },
      { id: 'WO-1210-09', title: 'A1舍3号风机异响检查', barn: 'A1', lv: '一般', who: '张伟（维修）', t: '昨天 16:40', src: '手动创建' },
      { id: 'WO-1210-08', title: 'E1舍湿帘水泵压力异常', barn: 'E1', lv: '严重', who: '张伟（维修）', t: '昨天 14:12', src: '告警自动生成' }
    ],
    check: [
      { id: 'WO-1210-07', title: 'A2舍卷帘电机卡滞维修', barn: 'A2', lv: '一般', who: '张伟（维修）', t: '昨天 10:05', src: '手动创建' },
      { id: 'WO-1210-06', title: 'C1舍温度探头校准', barn: 'C1', lv: '提示', who: '李工（技术员）', t: '昨天 09:30', src: '手动创建' }
    ],
    done: [
      { id: 'WO-1210-05', title: 'E1舍温度超限应急处理', barn: 'E1', lv: '严重', who: '李工', t: '12-10 21:08', dur: '42分钟', star: 5 },
      { id: 'WO-1209-04', title: 'A3舍氨气超标通风处置', barn: 'A3', lv: '严重', who: '王强', t: '12-09 22:15', dur: '28分钟', star: 5 },
      { id: 'WO-1209-03', title: 'B1舍湿度超标除湿', barn: 'B1', lv: '提示', who: '小陈', t: '12-09 14:02', dur: '66分钟', star: 4 },
      { id: 'WO-1208-02', title: 'B2舍料线堵料清理', barn: 'B2', lv: '一般', who: '张伟', t: '12-08 11:20', dur: '35分钟', star: 5 }
    ]
  };

  // 联动策略
  const LINK_RULES = [
    { name: '高温自动通风', trig: '温度 > 32°C 持续 3 分钟', act: '开启对应栏舍全部风机（3 档）', on: true, runs: 38, succ: 37, last: '今天 08:42' },
    { name: '低温热风补给', trig: '温度 < 16°C 持续 10 分钟', act: '启动热风炉（2 档）', on: true, runs: 6, succ: 6, last: '12-08 05:12' },
    { name: '氨气超标排风', trig: '氨气 > 15 ppm 持续 2 分钟', act: '加大通风 + 开启湿帘', on: true, runs: 21, succ: 19, last: '今天 08:15' },
    { name: '光照自动补光', trig: '光照 < 50 lx 且在补光时段', act: '开启照明至 60% 亮度', on: false, runs: 12, succ: 12, last: '12-05 17:30' }
  ];
  const AUTO_LOGS = [
    { t: '08:42:15', rule: '高温自动通风', act: 'A2舍 4 台风机开启至 3 档', res: '成功', cost: '1.2秒' },
    { t: '08:15:33', rule: '氨气超标排风', act: 'B2舍通风量提升至 80%', res: '成功', cost: '0.9秒' },
    { t: '07:58:02', rule: '高温自动通风', act: 'A2舍风机档位下调至 2 档', res: '成功', cost: '1.1秒' },
    { t: '06:30:47', rule: '传感器离线应急', act: 'D1舍备用风机手动提醒值班员', res: '成功', cost: '0.4秒' },
    { t: '05:12:20', rule: '低温热风补给', act: 'C1舍热风炉启动 2 档', res: '成功', cost: '1.3秒' },
    { t: '04:40:11', rule: '光照自动补光', act: 'E1舍照明开启 60%', res: '策略已停用', cost: '-' }
  ];

  // 设备台账
  const DEVICES = [
    { id: 'FAN-A1-01', name: 'A1舍 1号风机', type: '风机', model: 'TF-750W', barn: 'A1', date: '2025-03-12', st: 'on', run: '1,256h' },
    { id: 'FAN-A1-02', name: 'A1舍 2号风机', type: '风机', model: 'TF-750W', barn: 'A1', date: '2025-03-12', st: 'off', run: '1,102h' },
    { id: 'FAN-A2-01', name: 'A2舍 1号风机', type: '风机', model: 'TF-750W', barn: 'A2', date: '2025-03-12', st: 'on', run: '1,489h' },
    { id: 'FAN-A2-02', name: 'A2舍 2号风机', type: '风机', model: 'TF-750W', barn: 'A2', date: '2025-03-12', st: 'on', run: '1,388h' },
    { id: 'FAN-B1-01', name: 'B1舍 1号风机', type: '风机', model: 'TF-550W', barn: 'B1', date: '2025-05-20', st: 'on', run: '964h' },
    { id: 'PUMP-A1-01', name: 'A1舍湿帘水泵', type: '水泵', model: 'SB-2200', barn: 'A1', date: '2025-03-15', st: 'off', run: '420h' },
    { id: 'PUMP-E1-01', name: 'E1舍湿帘水泵', type: '水泵', model: 'SB-2200', barn: 'E1', date: '2025-05-22', st: 'fault', run: '517h' },
    { id: 'CUR-A2-01', name: 'A2舍北侧卷帘机', type: '卷帘机', model: 'CJ-120', barn: 'A2', date: '2024-11-08', st: 'off', run: '388h' },
    { id: 'CUR-B2-01', name: 'B2舍南侧卷帘机', type: '卷帘机', model: 'CJ-120', barn: 'B2', date: '2024-11-08', st: 'on', run: '356h' },
    { id: 'LIT-A1-01', name: 'A1舍照明组', type: '照明', model: 'LED-40W×12', barn: 'A1', date: '2025-01-18', st: 'on', run: '2,210h' },
    { id: 'LIT-C1-01', name: 'C1舍保温灯组', type: '照明', model: 'IR-175W×8', barn: 'C1', date: '2025-01-18', st: 'on', run: '3,120h' },
    { id: 'HUM-B1-01', name: 'B1舍加湿器', type: '加湿器', model: 'JS-900', barn: 'B1', date: '2025-06-30', st: 'off', run: '128h' },
    { id: 'FEE-A1-01', name: 'A1舍喂料线', type: '喂料线', model: 'SL-320', barn: 'A1', date: '2024-09-02', st: 'on', run: '1,845h' },
    { id: 'FEE-B1-01', name: 'B1舍喂料线', type: '喂料线', model: 'SL-320', barn: 'B1', date: '2024-09-02', st: 'on', run: '1,620h' },
    { id: 'HEA-C1-01', name: 'C1舍热风炉', type: '热风炉', model: 'RF-150', barn: 'C1', date: '2024-10-15', st: 'off', run: '566h' },
    { id: 'CAM-A1', name: 'A1舍东通道摄像头', type: '摄像头', model: 'HV-4MP', barn: 'A1', date: '2025-08-11', st: 'on', run: '2,845h' },
    { id: 'CAM-B1', name: 'B1舍产床摄像头', type: '摄像头', model: 'HV-4MP', barn: 'B1', date: '2025-08-11', st: 'on', run: '2,845h' },
    { id: 'CAM-C1', name: 'C1舍分娩区摄像头', type: '摄像头', model: 'HV-4MP', barn: 'C1', date: '2025-08-12', st: 'on', run: '2,840h' },
    { id: 'CAM-D1', name: 'D1舍隔离区摄像头', type: '摄像头', model: 'HV-4MP', barn: 'D1', date: '2025-08-12', st: 'off', run: '2,102h' }
  ];

  // 设备故障
  const FAULTS = [
    { dev: 'PUMP-E1-01', name: 'E1舍湿帘水泵', type: '电机过载', t: '12-11 05:12', lv: '严重', st: '处理中', order: 'WO-1210-08' },
    { dev: 'S-D1-01', name: 'D1舍温湿度传感器', type: '通信中断', t: '12-11 06:25', lv: '紧急', st: '待处理', order: 'WO-1211-05' },
    { dev: 'FAN-A1-03', name: 'A1舍 3号风机', type: '轴承异响', t: '12-10 16:35', lv: '一般', st: '处理中', order: 'WO-1210-09' },
    { dev: 'CUR-A2-01', name: 'A2舍北侧卷帘机', type: '限位失效', t: '12-10 10:02', lv: '一般', st: '待验收', order: 'WO-1210-07' },
    { dev: 'FEE-B1-02', name: 'B1舍 2号喂料线', type: '下料口堵塞', t: '12-08 11:18', lv: '一般', st: '已闭环', order: 'WO-1208-02' },
    { dev: 'LIT-B2-02', name: 'B2舍照明组', type: '驱动电源故障', t: '12-07 19:40', lv: '提示', st: '已闭环', order: 'WO-1207-01' }
  ];

  // 畜禽批次
  const growth = n => walk(n, 20, 8, 6, 120).map((v, i) => +(20 + i * 9 + (v % 6)).toFixed(1));
  const BATCHES = [
    { id: 'PC-2603-A1', barn: 'A1', species: '育肥猪（长白×大约克）', in: '2026-03-02', days: 284, count: 572, w: 112.4, health: 94, vac: '全部完成', growth: [22, 34, 47, 58, 69, 80, 90, 101, 112] },
    { id: 'PC-2604-A2', barn: 'A2', species: '育肥猪（杜长大）', in: '2026-04-11', days: 244, count: 588, w: 98.2, health: 88, vac: '已完成 2/3', growth: [21, 33, 45, 56, 66, 76, 85, 92, 98] },
    { id: 'PC-2605-A3', barn: 'A3', species: '育肥猪（长白×大约克）', in: '2026-05-06', days: 219, count: 540, w: 84.6, health: 92, vac: '已完成 2/3', growth: [20, 31, 42, 52, 61, 70, 78, 82, 85] },
    { id: 'PB-2608-B1', barn: 'B1', species: '保育猪（杜长大）', in: '2026-08-18', days: 114, count: 396, w: 32.8, health: 96, vac: '全部完成', growth: [7.2, 12, 17, 22, 26, 29, 31, 32, 33] },
    { id: 'PB-2609-B2', barn: 'B2', species: '保育猪（长白×大约克）', in: '2026-09-02', days: 100, count: 380, w: 28.4, health: 90, vac: '已完成 2/3', growth: [6.8, 11, 15, 19, 23, 26, 27.5, 28, 28.4] },
    { id: 'PS-2612-C1', barn: 'C1', species: '哺乳母猪+仔猪', in: '2026-12-02', days: 9, count: 128, w: 6.2, health: 93, vac: '按程序进行', growth: [1.5, 2.4, 3.4, 4.3, 5.1, 5.7, 6.0, 6.1, 6.2] },
    { id: 'PI-2611-D1', barn: 'D1', species: '隔离观察猪', in: '2026-11-11', days: 30, count: 46, w: 18.6, health: 85, vac: '待观察', growth: [12, 13.5, 15, 16, 17, 17.8, 18.2, 18.4, 18.6] },
    { id: 'PG-2607-E1', barn: 'E1', species: '后备母猪', in: '2026-07-22', days: 141, count: 214, w: 62.3, health: 95, vac: '全部完成', growth: [28, 36, 43, 50, 55, 59, 61, 62, 62.3] }
  ];

  // 栏舍分区（B1 示例）
  const ZONES = [
    { barn: 'B1', name: 'B1-01 保育区A', cap: 80, count: 76, w: 31.2, days: 114 },
    { barn: 'B1', name: 'B1-02 保育区B', cap: 80, count: 80, w: 33.5, days: 112 },
    { barn: 'B1', name: 'B1-03 保育区C', cap: 80, count: 72, w: 30.8, days: 116 },
    { barn: 'B1', name: 'B1-04 隔离观察区', cap: 60, count: 48, w: 34.1, days: 110 },
    { barn: 'B1', name: 'B1-05 病弱护理区', cap: 40, count: 22, w: 29.6, days: 118 },
    { barn: 'B1', name: 'B1-06 备用空栏', cap: 80, count: 0, w: '-', days: '-' }
  ];

  // 饲喂
  const FEED_PLAN = [
    { t: '06:30', barn: 'A1', feed: '育肥料 ②号', amt: '320 kg', st: 'done', who: '自动料线' },
    { t: '07:00', barn: 'B1', feed: '保育料 ①号', amt: '86 kg', st: 'done', who: '自动料线' },
    { t: '08:00', barn: 'B1', feed: '保育料 ①号', amt: '84 kg', st: 'doing', who: '自动料线' },
    { t: '08:30', barn: 'C1', feed: '哺乳母猪料', amt: '126 kg', st: 'doing', who: '人工投喂' },
    { t: '11:30', barn: 'A1', feed: '育肥料 ②号', amt: '300 kg', st: 'todo', who: '自动料线' },
    { t: '14:00', barn: 'B2', feed: '保育料 ①号', amt: '78 kg', st: 'todo', who: '自动料线' },
    { t: '16:30', barn: 'A1', feed: '育肥料 ②号', amt: '280 kg', st: 'todo', who: '自动料线' },
    { t: '19:00', barn: 'C1', feed: '哺乳母猪料', amt: '110 kg', st: 'todo', who: '人工投喂' }
  ];
  const FEED_STOCK = [
    { name: '育肥料 ②号', total: 8.2, unit: '吨', used: 34, warn: 2, supplier: '新希望饲料' },
    { name: '保育料 ①号', total: 3.6, unit: '吨', used: 52, warn: 1.5, supplier: '新希望饲料' },
    { name: '哺乳母猪料', total: 1.8, unit: '吨', used: 61, warn: 1, supplier: '正大集团' },
    { name: '后备料 ③号', total: 4.4, unit: '吨', used: 18, warn: 1.5, supplier: '禾丰牧业' }
  ];
  const FEED_WEEK = { x: week, y1: [12.6, 12.9, 12.2, 13.1, 12.8, 13.4, 6.1] };

  // 饮水
  const WATER_24 = { x: hours, a: walk(24, 2.1, 0.9, 0.6, 4.2), b: walk(24, 1.6, 0.8, 0.4, 3.4), c: walk(24, 1.2, 0.6, 0.3, 2.6) };
  const WATER_BAD = [
    { barn: 'B2', dev: '水表 WB-B2-02', issue: '凌晨 02:10-03:40 流量归零，疑似水管堵塞', t: '今天 03:41', lv: '一般' },
    { barn: 'D1', dev: '水表 WB-D1-01', issue: '夜间流量较基线上升 180%，疑似跑冒滴漏', t: '今天 05:12', lv: '一般' }
  ];

  // 能耗
  const ENERGY = {
    e24: walk(24, 42, 22, 12, 88).map(v => +v.toFixed(0)),
    w24: walk(24, 5.2, 2.4, 1.2, 9.8),
    barnE: [186, 242, 158, 122, 148, 96, 42, 118],
    barnW: [21.4, 26.8, 18.2, 12.6, 14.9, 8.8, 3.2, 9.6],
    price: 0.72
  };

  // 趋势（30 天）
  const TREND30 = { x: days, temp: walk(30, 27, 4, 16, 38), hum: walk(30, 64, 8, 48, 88).map(v => +v.toFixed(0)), nh3: walk(30, 9, 4, 3, 20) };

  // 告警统计
  const ALARM_WEEK = {
    x: week,
    series: [
      { name: '提示', data: [18, 22, 15, 20, 16, 19, 8] },
      { name: '一般', data: [8, 10, 6, 9, 7, 8, 4] },
      { name: '严重', data: [3, 2, 4, 1, 3, 2, 2] },
      { name: '紧急', data: [0, 1, 0, 0, 0, 0, 1] }
    ]
  };
  const ALARM_TOP = [
    { barn: 'A2 育肥舍', n: 38, lv: '严重×6', rate: '82%' },
    { barn: 'B2 保育舍', n: 24, lv: '严重×4', rate: '88%' },
    { barn: 'E1 后备舍', n: 17, lv: '严重×3', rate: '94%' },
    { barn: 'B1 保育舍', n: 12, lv: '严重×1', rate: '96%' },
    { barn: 'A1 育肥舍', n: 9, lv: '—', rate: '98%' }
  ];

  // 用户/角色
  const USERS = [
    { acc: 'admin', name: '王强', role: '系统管理员', dept: '场部办公室', phone: '138****2211', on: true, last: '今天 08:02' },
    { acc: 'farm01', name: '王强', role: '场长', dept: '生产管理部', phone: '139****8802', on: true, last: '今天 07:45' },
    { acc: 'tech01', name: '李工', role: '技术员', dept: '设备技术部', phone: '137****3345', on: true, last: '今天 08:30' },
    { acc: 'duty01', name: '小陈', role: '值班员', dept: '生产管理部', phone: '135****9012', on: true, last: '今天 08:12' },
    { acc: 'duty02', name: '小刘', role: '值班员', dept: '生产管理部', phone: '136****7789', on: false, last: '昨天 20:31' },
    { acc: 'vet01', name: '孙倩', role: '兽医', dept: '防疫兽医部', phone: '133****5566', on: true, last: '今天 06:58' },
    { acc: 'feed01', name: '赵敏', role: '饲养组长', dept: '生产管理部', phone: '132****4432', on: true, last: '昨天 17:22' },
    { acc: 'guest', name: '参观访客', role: '访客', dept: '-', phone: '-', on: false, last: '12-05 10:15' }
  ];
  const ROLES = [
    { name: '系统管理员', n: 2, desc: '全部权限，含系统配置、备份恢复、人员管理' },
    { name: '场长', n: 1, desc: '全部业务查看 + 审批，不含系统底层配置' },
    { name: '技术员/维修', n: 2, desc: '设备管理、联动策略、工单处置' },
    { name: '值班员', n: 2, desc: '实时监控、告警确认、工单创建' },
    { name: '访客', n: 1, desc: '仅驾驶舱与统计报表只读展示' }
  ];
  const MATRIX = {
    cols: ['管理员', '场长', '技术员', '值班员', '访客'],
    rows: [
      { g: '环境感知与数据采集', vals: [1, 1, 1, 1, 1] },
      { g: '预警告警与工单处置', vals: [1, 1, 1, 1, 0] },
      { g: '设备监控与联动控制', vals: [1, 1, 1, 0, 0] },
      { g: '养殖业务管理', vals: [1, 1, 1, 1, 0] },
      { g: '数据统计与报表分析', vals: [1, 1, 1, 1, 1] },
      { g: '系统基础支撑', vals: [1, 0, 0, 0, 0] }
    ]
  };

  // 审计日志
  const AUDIT = [
    { t: '12-11 08:31', user: '李工', module: '设备远程控制', act: '下发「A2舍风机 3 档」控制指令', ip: '192.168.1.36', res: '成功' },
    { t: '12-11 08:20', user: '小陈', module: '预警工单创建', act: '创建工单 WO-1211-04', ip: '192.168.1.52', res: '成功' },
    { t: '12-11 08:02', user: '王强', module: '系统基础配置', act: '修改告警推送时段为 06:00-23:00', ip: '192.168.1.10', res: '成功' },
    { t: '12-11 07:45', user: '王强', module: '登录', act: '账号密码登录系统', ip: '192.168.1.10', res: '成功' },
    { t: '12-10 22:14', user: '小刘', module: '告警日志', act: '确认告警 AL-1210-89（A2 温度）', ip: '192.168.1.51', res: '成功' },
    { t: '12-10 17:36', user: '李工', module: '阈值参数配置', act: '调整 B2 舍温度上限 32→33°C', ip: '192.168.1.36', res: '成功' },
    { t: '12-10 16:40', user: '张伟', module: '预警工单', act: '接单 WO-1210-09 并开始处理', ip: '192.168.1.44', res: '成功' },
    { t: '12-10 15:02', user: '王强', module: '人员权限管理', act: '停用账号 duty02（休假）', ip: '192.168.1.10', res: '成功' },
    { t: '12-10 11:26', user: '孙倩', module: '疫病异常上报', act: '上报 D1 舍隔离猪异常记录', ip: '192.168.1.61', res: '成功' },
    { t: '12-10 09:15', user: '系统', module: '系统备份', act: '执行每日自动备份', ip: '127.0.0.1', res: '成功' },
    { t: '12-09 20:44', user: '小陈', module: '登录', act: '登录失败（密码错误 2 次）', ip: '192.168.1.52', res: '失败' },
    { t: '12-09 18:02', user: '王强', module: '系统备份与恢复', act: '手动触发全量备份', ip: '192.168.1.10', res: '成功' }
  ];

  // 备份
  const BACKUPS = [
    { t: '12-11 04:00', size: '1.86 GB', type: '自动（增量）', st: '成功', keep: '30天' },
    { t: '12-10 04:00', size: '1.82 GB', type: '自动（增量）', st: '成功', keep: '30天' },
    { t: '12-09 04:00', size: '1.79 GB', type: '自动（增量）', st: '成功', keep: '30天' },
    { t: '12-09 18:02', size: '3.42 GB', type: '手动（全量）', st: '成功', keep: '90天' },
    { t: '12-08 04:00', size: '1.75 GB', type: '自动（增量）', st: '成功', keep: '30天' },
    { t: '12-03 04:00', size: '3.28 GB', type: '手动（全量）', st: '成功', keep: '90天' }
  ];

  // 视频联动记录
  const CAM_LOGS = [
    { t: '08:42', barn: 'A2', act: '温度严重告警 → 自动调取 A2舍东通道画面并 10 秒录像', res: '成功' },
    { t: '08:15', barn: 'B2', act: '氨气告警 → 联动 B1舍产床摄像头轮巡', res: '成功' },
    { t: '06:30', barn: 'D1', act: '传感器离线 → 调取 D1舍隔离区画面辅助人工核查', res: '成功' },
    { t: '12-10 21:08', barn: 'E1', act: '温度告警 → 自动录像存档 3 分钟', res: '成功' }
  ];

  // 疫病上报
  const DISEASES = [
    { id: 'EP-1210-02', barn: 'D1', type: '疑似病例', desc: '隔离猪群 2 头食欲下降、体温 40.1°C，已采样送检', t: '12-10 11:26', by: '孙倩', st: '已核实', act: '采样送检 + 临时隔离' },
    { id: 'EP-1208-01', barn: 'B2', type: '异常死亡', desc: '保育猪 1 头猝死，剖检疑似链球菌感染', t: '12-08 09:40', by: '孙倩', st: '处置中', act: '全舍消毒 + 同栏投药预防' },
    { id: 'EP-1205-03', barn: 'A1', type: '群体异常', desc: '采食量下降 8%，无明显体温异常', t: '12-05 15:12', by: '赵敏', st: '已解除', act: '调整饲料配方后恢复' },
    { id: 'EP-1201-01', barn: 'C1', type: '疑似病例', desc: '仔猪 2 头腹泻，已隔离治疗', t: '12-01 08:22', by: '孙倩', st: '已解除', act: '对症治疗 + 环境升温' }
  ];

  // 报表中心
  const REPORTS = [
    { name: '环境监测日报', desc: '各栏舍全参数日汇总、超标明细、达标率', period: '每日 07:30 自动生成', last: '今天 07:30', size: '412 KB' },
    { name: '环境监测周报', desc: '周趋势对比、超标统计、环比变化', period: '每周一 08:00 自动生成', last: '12-08 08:00', size: '1.2 MB' },
    { name: '告警处置周报', desc: '告警分布、响应时效、工单闭环率', period: '每周一 08:10 自动生成', last: '12-08 08:10', size: '686 KB' },
    { name: '能耗分析月报', desc: '水电能耗、分舍对比、费用与节能建议', period: '每月 1 日 08:00 自动生成', last: '12-01 08:00', size: '2.1 MB' },
    { name: '生产业务月报', desc: '存栏、均重、死淘率、饲喂与饮水汇总', period: '每月 1 日 08:20 自动生成', last: '12-01 08:20', size: '1.8 MB' },
    { name: '疫病防疫月报', desc: '免疫计划执行、异常上报与处置汇总', period: '每月 1 日 08:30 自动生成', last: '12-01 08:30', size: '920 KB' }
  ];

  // 历史查询示例
  const HISTORY_Q = { x: hours.slice(0, 24), a: walk(24, 26.5, 3, 18, 36), b: walk(24, 27.2, 3, 18, 36) };
  const QUERY_ROWS = (() => {
    const rows = [];
    const v1 = walk(24, 26.5, 2.4, 18, 36), v2 = walk(24, 63, 6, 48, 88);
    for (let i = 0; i < 24; i++) {
      rows.push({ t: '12-11 ' + String(i).padStart(2, '0') + ':00', barn: 'A1', temp: v1[i] + ' °C', hum: v2[i] + ' %', nh3: (6 + (i % 5) * 0.7).toFixed(1) + ' ppm', co2: 1700 + (i % 8) * 90 + ' ppm', ok: v1[i] > 32 ? '超标' : '正常' });
    }
    return rows;
  })();

  const RECENT_ALARMS = ALARMS.slice(0, 5);

  return { hours, days, week, PARAMS, BARNS, TEMPLATES, GATEWAYS, SENSORS, COLLECT_TASKS, CLEAN_RULES, JUDGE_RULES, LEVELS, CHANNELS, ALARMS, ORDERS, LINK_RULES, AUTO_LOGS, DEVICES, FAULTS, BATCHES, ZONES, FEED_PLAN, FEED_STOCK, FEED_WEEK, WATER_24, WATER_BAD, ENERGY, TREND30, ALARM_WEEK, ALARM_TOP, USERS, ROLES, MATRIX, AUDIT, BACKUPS, CAM_LOGS, DISEASES, REPORTS, HISTORY_Q, QUERY_ROWS, RECENT_ALARMS };
})();
