/* ============ 视图：综合驾驶舱 + 环境感知与数据采集子系统 ============ */
(() => {
  const { C } = CH, U = UI;
  const envSt = b => b.st === 'danger' ? U.badge('超标', 'danger') : b.st === 'warn' ? U.badge('临界', 'warn') : U.badge('正常', 'ok');

  function barnCard(b) {
    const e = b.env;
    const cell = (label, val, unit, st) => `<div class="b-env-cell ${st}"><span>${label}</span><b>${val}<small> ${unit}</small></b></div>`;
    const tSt = e.temp > 32 ? 'd' : e.temp > 30 ? 'w' : 'g';
    const hSt = e.nh3 > 15 ? 'd' : e.nh3 > 12 ? 'w' : 'g';
    const cSt = e.co2 > 3000 ? 'd' : e.co2 > 2500 ? 'w' : 'g';
    return `<div class="barn-card" onclick="App.go('env.realtime')">
      <div class="b-head"><b>${b.name}</b>${envSt(b)}</div>
      <div class="b-env">
        ${cell('温度', e.temp.toFixed(1), '°C', tSt)}
        ${cell('氨气', e.nh3.toFixed(1), 'ppm', hSt)}
        ${cell('CO₂', e.co2, 'ppm', cSt)}
      </div>
      <div class="b-foot"><span>存栏 ${b.count}/${b.cap}</span><span>湿度 ${e.hum}%</span><span class="sp"></span><span class="link">实时详情 →</span></div>
    </div>`;
  }

  /* ---------------- 综合驾驶舱 ---------------- */
  VIEWS.dashboard = {
    t: '综合驾驶舱', d: '全场运行状态总览',
    render(el) {
      const online = DATA.DEVICES.filter(d => d.st !== 'fault').length;
      el.innerHTML = `
      ${U.kpi({ label: '接入设备总数', value: 132, unit: '台', color: 'accent', foot: `${U.trend('up', '在线 ' + Math.round(online / 132 * 100) + '%')} · 3 台离线检修中` })}
      ${U.kpi({ label: '未处理告警', value: 5, unit: '条', color: 'danger', foot: `${U.trend('down', '较昨日 -3')} · 2 条严重` })}
      ${U.kpi({ label: '今日工单', value: 6, unit: '单', color: 'warn', foot: `处理中 3 · 待验收 2 · 待分派 1` })}
      ${U.kpi({ label: '平均栏舍温度', value: '27.5', unit: '°C', color: 'ok', foot: `${U.trend('up', '+0.8°C')} · 1 舍超温` })}
      ${U.kpi({ label: '环境达标率', value: '92.4', unit: '%', color: 'accent', foot: `${U.trend('up', '+1.2%')} · 30 天滑动` })}

      <div class="alarm-banner">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="var(--danger)" stroke-width="2"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>
        <div><b>当前最高级别告警：D1 舍 S-D1-01 传感器离线（紧急）</b><span>已于 06:35 自动生成工单 WO-1211-05 并电话通知值班员</span></div>
        <span class="sp"></span>
        <button class="btn sm primary" onclick="App.go('alarm.log')">查看告警</button>
        <button class="btn sm" onclick="App.go('order.flow')">处置工单</button>
      </div>

      <div class="grid g4" style="grid-template-columns:2fr 1fr">
        ${U.card('各栏舍温度 · 近 24 小时', '<div id="dashTemp" class="chart" style="height:262px"></div>', { sub: '单位 °C · 点击图例筛选栏舍', right: U.btnSm('导出', '', '') })}
        ${U.card('告警等级分布 · 本月', '<div id="dashLv" class="chart" style="height:262px"></div>', { sub: '共 198 条', right: U.btnSm('统计', '', '') })}
      </div>

      <div class="grid g4" style="margin-top:14px;grid-template-columns:repeat(4,1fr)">
        ${DATA.BARNS.map(barnCard).join('')}
      </div>

      <div class="grid g3" style="margin-top:14px">
        ${U.card('最近告警', `<div class="mini-list">${DATA.RECENT_ALARMS.map(a => `
          <div class="mini-item"><span class="mi-dot" style="background:${a.lv === '严重' || a.lv === '紧急' ? C.danger : a.lv === '一般' ? C.warn : C.info}"></span>
          <b style="font-weight:600">${a.barn} · ${a.param} ${a.val}</b><span style="color:var(--muted)">${a.lv}</span><span class="mi-t">${a.t}</span></div>`).join('')}</div>`,
        { right: `<span class="link" onclick="App.go('alarm.log')">全部 →</span>` })}
        ${U.card('设备在线概览', '<div id="dashDev" class="chart" style="height:218px"></div>', { right: `<span class="link" onclick="App.go('device.online')">设备墙 →</span>` })}
        ${U.card('待办工单', `<div class="mini-list">${[...DATA.ORDERS.todo, ...DATA.ORDERS.doing].slice(0, 5).map(o => `
          <div class="mini-item">${U.lvBadge(o.lv)}<b style="font-weight:600">${o.title}</b><span class="mi-t">${o.id}</span></div>`).join('')}</div>`,
        { right: `<span class="link" onclick="App.go('order.flow')">看板 →</span>` })}
      </div>`;

      const x = DATA.hours;
      CH.line('dashTemp', { x, h: 258, legend: true, series: [
        { name: 'A1', data: DATA.HISTORY_Q.a, areaOpacity: .05 },
        { name: 'A2', data: DATA.HISTORY_Q.b.map(v => Math.min(36, v + 3.2)), areaOpacity: .05 },
        { name: 'B1', data: DATA.HISTORY_Q.a.map(v => v > 26 ? v - 1.4 : v + .6), areaOpacity: .05 },
        { name: 'C1', data: DATA.HISTORY_Q.a.map(v => v > 26 ? v - 2.8 : v - .4), areaOpacity: .05 }
      ] });
      CH.pie('dashLv', { h: 258, data: [
        { name: '提示', value: 126, itemStyle: { color: C.info } },
        { name: '一般', value: 58, itemStyle: { color: C.warn } },
        { name: '严重', value: 12, itemStyle: { color: C.severe } },
        { name: '紧急', value: 2, itemStyle: { color: C.danger } }
      ] });
      CH.pie('dashDev', { h: 218, legend: 'right', data: [
        { name: '在线运行', value: 118, itemStyle: { color: C.ok } },
        { name: '在线待机', value: 11, itemStyle: { color: C.accent } },
        { name: '离线检修', value: 3, itemStyle: { color: C.danger } }
      ] });
    }
  };

  /* ---------------- 传感器通信对接 ---------------- */
  VIEWS['env.comm'] = {
    t: '传感器通信对接', d: '网关接入、通信链路与传感设备连接状态',
    render(el) {
      const api = window.API_DATA || {};
      const gws = api.gateways || DATA.GATEWAYS;
      const sns = api.sensors || DATA.SENSORS;
      el.innerHTML = `
      ${U.kpi({ label: '通信网关', value: 3, unit: '台', color: 'accent', foot: 'MQTT ×1 · Modbus ×1 · LoRa ×1' })}
      ${U.kpi({ label: '接入传感器', value: 56, unit: '个', color: 'ok', foot: `${U.trend('up', '在线 55')} · 1 个离线` })}
      ${U.kpi({ label: '平均通信时延', value: '96', unit: 'ms', color: 'ok', foot: `${U.trend('down', '-12ms')} · LoRa 占比高` })}
      ${U.kpi({ label: '今日丢包率', value: '0.4', unit: '%', color: 'ok', foot: '阈值 ≤ 2% · 正常' })}

      <div class="grid g3">
        ${gws.map(g => U.card(g.id, `
          <div style="display:flex;flex-direction:column;gap:10px">
            <div style="display:flex;align-items:center;gap:10px">
              <div class="d-ico" style="width:34px;height:34px;border-radius:9px;background:var(--accent-soft);color:var(--accent);display:flex;align-items:center;justify-content:center">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="7" width="20" height="10" rx="2"/><path d="M6 17v2M12 17v2M18 17v2M6 11h2M11 11h2M16 11h2"/></svg>
              </div>
              <div><b style="font-size:13.5px">${g.proto}</b><div style="font-size:11px;color:var(--muted);font-family:var(--mono)">${g.ip}</div></div>
              <span style="margin-left:auto">${g.on ? U.badge('在线', 'ok') : U.badge('离线', 'plain')}</span>
            </div>
            <div style="display:flex;gap:14px;font-size:12px;color:var(--muted)">
              <span>接入设备 <b style="color:var(--ink)">${g.devs}</b></span>
              <span>时延 <b style="color:var(--ink);font-family:var(--mono)">${g.lat}ms</b></span>
              <span>连续在线 <b style="color:var(--ink)">${g.up}</b></span>
            </div>
            <div style="display:flex;gap:8px">${U.btnXs('重启网关')}${U.btnXs('查看日志')}</div>
          </div>`)).join('')}
      </div>

      <div class="grid g2" style="margin-top:14px;grid-template-columns:3fr 2fr">
        ${U.card('通信时延趋势 · 近 24 小时', '<div id="commLat" class="chart" style="height:250px"></div>', { sub: '按协议类型统计' })}
        ${U.card('协议接入分布', '<div id="commProto" class="chart" style="height:250px"></div>')}
      </div>

      <div style="margin-top:14px">
        ${U.card('传感器通信状态', U.table(
          [{ t: '传感器编号' }, '所属栏舍', '类型', '通信协议', '所属网关', '信号强度', '最后心跳', { t: '时延', w: '80px' }, '状态', { t: '操作' }],
          sns.map(s => [
            `<span style="font-family:var(--mono);font-size:12px">${s.id}</span>`, s.barn, s.type, s.proto, s.gw,
            U.sig(s.sig), s.hb, `<span class="num">${s.st === 'off' ? '—' : s.lat + 'ms'}</span>`,
            s.st === 'off' ? U.badge('离线', 'plain') : s.st === 'warn' ? U.badge('信号弱', 'warn') : U.badge('正常', 'ok'),
            `${U.btnXs('诊断')}${U.btnXs('重启')}`
          ]), { h: 320 }))}
      </div>`;

      CH.line('commLat', { x: DATA.hours, h: 246, series: [
        { name: 'MQTT（4G）', data: DATA.HISTORY_Q.a.map(v => +(80 + (v - 26) * 4).toFixed(0)), areaOpacity: .06 },
        { name: 'Modbus-TCP', data: DATA.HISTORY_Q.a.map(v => +(40 + (v - 26) * 1.6).toFixed(0)), areaOpacity: .06 },
        { name: 'LoRa 470MHz', data: DATA.HISTORY_Q.b.map(v => +(190 + (v - 63) * 2.4).toFixed(0)), areaOpacity: .06 }
      ] });
      CH.pie('commProto', { h: 246, data: [
        { name: 'Modbus-RTU/TCP', value: 24, itemStyle: { color: C.accent } },
        { name: 'MQTT（4G）', value: 18, itemStyle: { color: C.ok } },
        { name: 'LoRa 无线', value: 14, itemStyle: { color: C.accent2 } }
      ] });
    }
  };

  /* ---------------- 环境数据采集 ---------------- */
  VIEWS['env.collect'] = {
    t: '环境数据采集', d: '采集任务调度、点位分布与入库情况',
    render(el) {
      const api = window.API_DATA || {};
      el.innerHTML = `
      ${U.kpi({ label: '今日累计采集', value: '48.6', unit: '万条', color: 'accent', foot: `${U.trend('up', '+2.1万')} · 全参数点位` })}
      ${U.kpi({ label: '采集点位', value: 56, unit: '个', color: 'ok', foot: '温湿度 16 · 氨气 8 · CO₂ 8 · 其他 24' })}
      ${U.kpi({ label: '采集频率', value: '5-30', unit: '秒/次', color: 'accent', foot: '产房 5s · 育肥 10s · 隔离 30s' })}
      ${U.kpi({ label: '采集成功率', value: '99.6', unit: '%', color: 'ok', foot: `${U.trend('flat', '稳定')} · 失败自动重传` })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('采集任务', U.table(
          ['任务名称', '栏舍', '采集参数', '频率', '今日采集', '最后采集', '状态', { t: '操作' }],
          (api.tasks || DATA.COLLECT_TASKS).map(t => [
            `<b>${t.name}</b>`, t.barn, t.params, `<span class="num">${t.freq}</span>`, `<span class="num">${t.today}</span>`,
            `<span class="num" style="color:var(--muted)">${t.last}</span>`, t.on ? U.badge('运行中', 'ok') : U.badge('已暂停', 'plain'),
            `${U.btnXs('详情')}${U.btnXs(t.on ? '暂停' : '启动')}`
          ]), { h: 280 })) }
        ${U.card('采集点位分布', `
          <div style="display:flex;flex-direction:column;gap:9px">
            ${DATA.BARNS.map(b => {
              const n = b.id === 'C1' ? 10 : b.id === 'D1' ? 4 : 7;
              return `<div style="display:flex;align-items:center;gap:10px;font-size:12.5px">
                <b style="width:82px">${b.name.split(' ')[0]}</b>
                <div class="progress thin" style="flex:1"><i style="width:${n * 10}%"></i></div>
                <span class="num" style="color:var(--muted);width:64px;text-align:right">${n} 个点位</span>
              </div>`;
            }).join('')}
            <div style="border-top:1px dashed var(--rule);padding-top:10px;margin-top:2px;display:flex;justify-content:space-between;font-size:12px;color:var(--muted)">
              <span>共 56 个点位 · 覆盖 8 栋栏舍</span><span class="link">新增点位</span>
            </div>
          </div>`)}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('数据入库速率 · 近 24 小时', '<div id="collectRate" class="chart" style="height:250px"></div>', { sub: '条/分钟' })}
        ${U.card('采集异常统计', U.table(
          ['时间', '栏舍', '异常类型', '处理方式', '影响'],
          [
            ['08:12', 'A2', '单次读取超时', '自动重传成功', '无'],
            ['06:31', 'D1', '传感器离线', '切换备用通道失败', '该点位 06:31 起停采'],
            ['03:05', 'B1', '数据帧校验错误', '丢弃并计入坏帧', '无'],
            ['01:47', 'E1', '网关缓存满', '自动扩容缓冲', '延迟 12 秒入库']
          ]))}
      </div>`;

      CH.bar('collectRate', { x: DATA.hours, h: 246, stack: true, series: [
        { name: '温湿度', data: DATA.HISTORY_Q.a.map(v => Math.round(60 + (v - 18) * 8)), itemStyle: { color: C.accent } },
        { name: '气体类', data: DATA.HISTORY_Q.b.map(v => Math.round(40 + (v - 48) * 2.2)), itemStyle: { color: C.ok } },
        { name: '其他', data: DATA.HISTORY_Q.a.map(v => Math.round(24 + (v - 18) * 2)), itemStyle: { color: C.accent2 } }
      ] });
    }
  };

  /* ---------------- 数据清洗过滤 ---------------- */
  VIEWS['env.clean'] = {
    t: '数据清洗过滤', d: '清洗规则配置、原始数据修复与质量评估',
    render(el) {
      const api = window.API_DATA || {};
      el.innerHTML = `
      ${U.kpi({ label: '原始数据入库', value: '48.6', unit: '万条', color: 'accent', foot: '今日 00:00 起累计' })}
      ${U.kpi({ label: '剔除异常值', value: '842', unit: '条', color: 'danger', foot: `占比 1.7% · ${U.trend('down', '较昨日 -0.3%')}` })}
      ${U.kpi({ label: '插值补全', value: '316', unit: '条', color: 'warn', foot: '短时缺失（≤5min）线性补全' })}
      ${U.kpi({ label: '数据质量评分', value: '98.2', unit: '分', color: 'ok', foot: `${U.trend('up', '+0.4')} · 完整性/一致性/及时性加权` })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('清洗规则', U.table(
          ['规则名称', '类型', '处理逻辑', '今日命中', '状态', { t: '操作' }],
          (api.cleanRules || DATA.CLEAN_RULES).map(r => [
            `<b>${r.name}</b>`, U.badge(r.type, 'accent'), `<span style="color:var(--muted);font-size:12px">${r.desc}</span>`,
            `<span class="num">${r.hits}</span>`, U.sw(r.on), U.btnXs('配置')
          ]), { h: 268 })) }
        ${U.card('综合质量评分', `
          <div style="display:flex;align-items:center;gap:6px">
            <div style="flex:1">
              <div id="cleanGauge" style="height:190px"></div>
            </div>
            <div style="flex:1;display:flex;flex-direction:column;gap:12px;padding:0 6px">
              ${[['完整性', 99.1, 'ok'], ['准确性', 97.8, 'ok'], ['及时性', 98.9, 'ok'], ['一致性', 96.4, 'warn']].map(([n, v, c]) =>
      `<div><div style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:4px"><span style="color:var(--muted)">${n}</span><b class="num">${v}</b></div>${U.progress(v, c)}</div>`).join('')}
            </div>
          </div>`)}
      </div>

      ${U.card('原始数据 vs 清洗后对比 · 今日 04:00-08:00', '<div id="cleanCmp" class="chart" style="height:260px"></div>', {
      sub: 'A2 舍温度（°C）· 04:12 毛刺剔除 / 05:30 缺失补全', right: U.btnSm('导出对比数据')
    })}
      </div>`;

      CH.gauge('cleanGauge', { val: 98.2, h: 186, dec: 1, name: '质量评分', color: C.ok });
      const x = ['04:00', '04:20', '04:40', '05:00', '05:20', '05:40', '06:00', '06:20', '06:40', '07:00', '07:20', '07:40', '08:00'];
      const raw = [26.8, 27.1, 26.9, 41.5, 27.3, null, null, 28.1, 28.4, 28.0, 27.6, 27.9, 28.2];
      const clean = [26.8, 27.1, 26.9, 27.25, 27.3, 27.6, 27.85, 28.1, 28.4, 28.0, 27.6, 27.9, 28.2];
      CH.line('cleanCmp', { x, h: 256, series: [
        { name: '原始数据', data: raw, areaOpacity: 0, itemStyle: { color: C.danger }, lineStyle: { type: 'dashed', color: C.danger } },
        { name: '清洗后', data: clean, areaOpacity: .1, itemStyle: { color: C.ok } }
      ] });
    }
  };

  /* ---------------- 实时数据展示 ---------------- */
  VIEWS['env.realtime'] = {
    t: '实时数据展示', d: '栏舍环境全参数实时读数与趋势曲线',
    render(el) {
      const api = window.API_DATA || {};
      const rt = api.realtime || null;
      const a1 = rt && rt.length ? (rt.find(b => b.barn === 'A1') || rt[0]) : null;
      const thList = api.thresholds || [];
      const thMap = {};
      thList.forEach(t => { if (t.barn === 'A1') thMap[t.param] = t; });
      const barn = DATA.BARNS[0];
      el.innerHTML = `
      <div class="toolbar">
        ${DATA.BARNS.map((b, i) => U.chip(`<span class="c-dot"></span>${b.name.split(' ')[0]} ${b.name.split(' ')[1]}`, i === 0)).join('')}
        <span class="sp"></span>
        <span class="badge ok">数据更新频率 10 秒</span>
        ${U.btn('全屏轮巡', '', 'primary')}
      </div>

      <div class="grid" style="grid-template-columns:repeat(6,1fr)">
        ${DATA.PARAMS.map(p => `<div class="card" style="padding:6px 4px 0"><div id="rt-${p.k}" style="height:172px"></div></div>`).join('')}
      </div>

      <div class="grid g2" style="margin-top:14px;grid-template-columns:3fr 2fr">
        ${U.card('实时环境曲线 · A1 育肥舍', '<div id="rtLine" class="chart" style="height:280px"></div>', { sub: a1 ? '数据来自 env_monitor 库 · 10 分钟粒度' : '演示数据 · 近 60 分钟' })}
        ${U.card('参数一览 · 当前读数', U.table(
          ['参数', '当前值', '阈值区间', '告警下限', '告警上限', '状态'],
          [['temp', '温度', '°C', 1], ['hum', '湿度', '%', 0], ['nh3', '氨气', 'ppm', 1], ['co2', 'CO₂', 'ppm', 0], ['lux', '光照', 'lx', 0], ['pm', 'PM2.5', 'μg/m³', 0]].map(([k, n, u, dec]) => {
            const th = thMap[k];
            const v = a1 && a1[k] != null ? +a1[k] : barn.env[k === 'pm' ? 'pm' : k];
            const lo = th && th.alarmLower != null ? th.alarmLower : (k === 'temp' ? 16 : k === 'hum' ? 45 : k === 'lux' ? 30 : '—');
            const hi = th && th.alarmUpper != null ? th.alarmUpper : (k === 'temp' ? 32 : k === 'hum' ? 75 : k === 'nh3' ? 15 : k === 'co2' ? 3000 : k === 'lux' ? 400 : 80);
            const suit = th ? (th.alarmLower != null ? th.alarmLower + ' ~ ' + th.alarmUpper + ' ' + u : '≤ ' + hi + ' ' + u) : (lo + ' ~ ' + hi + ' ' + u);
            const over = v > hi, under = v < lo;
            return [n, `<b class="num" style="font-size:15px">${v}</b> ${u}`, suit, `${lo} ${u}`, `${hi} ${u}`,
              over ? U.badge('超标', 'danger') : under ? U.badge('偏低', 'warn') : U.badge('正常', 'ok')];
          })))}
      </div>`;

      const vals = a1
        ? { temp: +a1.temp, hum: +a1.hum, nh3: +a1.nh3, co2: +a1.co2, lux: +a1.lux, pm: +a1.pm }
        : { temp: barn.env.temp, hum: barn.env.hum, nh3: barn.env.nh3, co2: barn.env.co2, lux: barn.env.lux, pm: barn.env.pm };
      DATA.PARAMS.forEach(p => {
        const v = vals[p.k];
        const col = p.k === 'temp' ? (v > 32 ? C.danger : v > 30 ? C.warn : C.accent)
          : p.k === 'nh3' ? (v > 15 ? C.danger : v > 12 ? C.warn : C.ok)
            : p.k === 'co2' ? (v > 3000 ? C.danger : v > 2500 ? C.warn : C.ok) : C.accent;
        CH.gauge('rt-' + p.k, { val: v, min: 0, max: p.k === 'co2' ? 5000 : p.k === 'lux' ? 1000 : p.k === 'pm' ? 150 : p.k === 'temp' ? 45 : p.k === 'hum' ? 100 : 40, unit: p.u, name: p.n, h: 168, color: col, dec: p.dec });
      });
      const hp = api.history && api.history.points && api.history.points.length ? api.history.points : null;
      const x = hp ? hp.map(p => p.t) : Array.from({ length: 60 }, (_, i) => { const m = (31 + i) % 60; return String(Math.floor((8 + Math.floor((31 + i) / 60)))).padStart(2, '0') + ':' + String(m).padStart(2, '0'); });
      CH.line('rtLine', { x, h: 276, series: hp ? [
        { name: '温度 °C', data: hp.map(p => p.temp), areaOpacity: .1 },
        { name: '湿度 %', data: hp.map(p => p.hum), areaOpacity: .1 },
        { name: '氨气 ppm', data: hp.map(p => p.nh3), areaOpacity: 0 }
      ] : [
        { name: '温度 °C', data: DATA.HISTORY_Q.a, areaOpacity: .1 },
        { name: '湿度 %', data: DATA.HISTORY_Q.b, areaOpacity: .1 },
        { name: '氨气 ppm', data: DATA.HISTORY_Q.b.map(v => +(v / 10).toFixed(1)), areaOpacity: 0 }
      ] });
    }
  };

  /* ---------------- 阈值参数配置 ---------------- */
  VIEWS['env.threshold'] = {
    t: '阈值参数配置', d: '按栏舍设置各参数预警/告警上下限',
    render(el) {
      const api = window.API_DATA || {};
      const thRows = (api.thresholds || []).filter(t => t.barn === 'A1');
      const rtRows = api.realtime || [];
      const a1rt = rtRows.length ? (rtRows.find(b => b.barn === 'A1') || rtRows[0]) : null;
      const rows = [
      ['温度', '°C', 16, 18, 32, 34, 26.4, 15, 40, 'temp'],
      ['湿度', '%', 45, 55, 75, 80, 63, 30, 95, 'hum'],
      ['氨气', 'ppm', 8, 10, 15, 18, 8.2, 0, 30, 'nh3'],
      ['CO₂', 'ppm', 2000, 2500, 3000, 3500, 1850, 0, 5000, 'co2'],
      ['光照', 'lx', 30, 50, 400, 500, 220, 0, 600, 'lux'],
      ['PM2.5', 'μg/m³', 50, 60, 80, 100, 42, 0, 150, 'pm']
      ].map(r => {
        const th = thRows.find(t => t.param === r[9]);
        if (th) { r[2] = th.alarmLower != null ? +th.alarmLower : r[2]; r[3] = th.warnLower != null ? +th.warnLower : r[3]; r[4] = th.alarmUpper != null ? +th.alarmUpper : r[4]; r[5] = th.warnUpper != null ? +th.warnUpper : r[5]; }
        if (a1rt && a1rt[r[9]] != null) r[6] = +a1rt[r[9]];
        return r;
      });
      el.innerHTML = `
      <div class="toolbar">
        ${U.chip('A1 育肥舍（当前编辑）', true)}
        ${U.chip('A2 育肥舍')}
        ${U.chip('B1 保育舍')}
        ${U.chip('C1 产房')}
        <span class="sp"></span>
        <span style="font-size:12px;color:var(--muted)">模板来源：育肥舍标准 TPL-01 · ${thRows.length ? '数据来自 env_monitor 库' : '演示数据'}</span>
        ${U.btn('从模板同步', '')}
        ${U.btn('保存配置', 'App.toast(\'阈值配置已保存并即时生效（演示）\',\'ok\')', 'primary')}
      </div>

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        <div style="display:flex;flex-direction:column;gap:14px">
          ${rows.map(([n, u, loW, loA, hiA, hiW, cur, mn, mx]) => `
      <div class="card" style="padding:14px 16px">
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:10px">
          <b style="font-size:13.5px">${n}</b><span style="font-size:11.5px;color:var(--muted)">单位 ${u}</span>
          <span style="margin-left:auto;font-size:12px;color:var(--muted)">当前读数 <b class="num" style="color:var(--ink)">${cur} ${u}</b></span>
        </div>
        <div class="th-strip" style="margin:6px 2px 12px">
          <span class="mk" style="left:${((loW - mn) / (mx - mn) * 100).toFixed(1)}%"></span>
          <span class="mk" style="left:${((loA - mn) / (mx - mn) * 100).toFixed(1)}%"></span>
          <span class="mk" style="left:${((hiA - mn) / (mx - mn) * 100).toFixed(1)}%"></span>
          <span class="mk" style="left:${((hiW - mn) / (mx - mn) * 100).toFixed(1)}%"></span>
          <span class="mk" style="left:${((cur - mn) / (mx - mn) * 100).toFixed(1)}%;background:var(--accent);width:2px;height:16px;top:-5px"></span>
        </div>
        <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:10px">
          ${[['低温预警', loW], ['低温告警', loA], ['高温告警', hiA], ['高温预警', hiW]].map(([lab, v]) => `
            <div class="form-item" style="margin:0">
              <label style="font-size:11px;margin-bottom:4px">${lab}（${u}）</label>
              <input class="inp full num" value="${v}" style="height:30px;font-family:var(--mono)">
            </div>`).join('')}
        </div>
        <div style="margin-top:8px;font-size:11.5px;color:var(--muted)">持续时长判定：超过阈值持续 <input class="inp num" value="5" style="height:26px;width:52px;padding:0 8px"> 分钟触发告警</div>
      </div>`).join('')}
        </div>
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('阈值生效说明', `
            <div style="font-size:12.8px;line-height:1.9;color:var(--muted)">
              <p>· <b style="color:var(--ink)">预警（黄色）</b>：进入临界区间，界面提示，不推送</p>
              <p>· <b style="color:var(--ink)">告警（红色）</b>：触发多渠道推送，并按等级生成/升级工单</p>
              <p>· 持续时长用于滤除瞬时波动，避免误报</p>
              <p>· 配置保存后 <b style="color:var(--accent)">30 秒内</b>同步至全部边缘网关</p>
            </div>`)}
          ${U.card('历史调整记录', `<div class="mini-list">
            ${[['12-10 17:36', '李工', 'B2 温度上限 32→33°C'], ['12-08 09:12', '王强', 'A2 氨气告警值 18→15 ppm'], ['12-05 14:20', '李工', 'C1 温度区间 22~27→22~26°C']].map(([t, w, s]) =>
      `<div class="mini-item"><span class="mi-t">${t}</span><b style="font-weight:600">${s}</b><span style="color:var(--muted)">${w}</span></div>`).join('')}
          </div>`)}
        </div>
      </div>`;
    }
  };

  /* ---------------- 阈值模板管理 ---------------- */
  VIEWS['env.template'] = {
    t: '阈值模板管理', d: '按养殖阶段维护阈值模板并批量应用',
    render(el) {
      const api = window.API_DATA || {};
      const tps = api.templates || DATA.TEMPLATES;
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12.5px;color:var(--muted)">共 ${tps.length} 个模板 · 覆盖 6 栋栏舍${api.templates ? ' · 数据来自 env_monitor 库' : ''}</span>
        <span class="sp"></span>
        ${U.btn('新建模板', 'App.toast(\'新建模板（演示）：将打开模板编辑表单\')')}
      </div>
      <div class="grid g3">
        ${tps.map(t => U.card(t.name, `
          <div style="display:flex;flex-direction:column;gap:12px">
            <span style="font-size:12px;color:var(--muted)">${t.desc}</span>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
              ${Object.entries(t.rules).map(([k, [lo, hi]]) => {
      const p = DATA.PARAMS.find(x => x.k === k);
      return `<div class="b-env-cell" style="padding:8px 10px"><span>${p ? p.n : k}</span><b style="font-size:12.5px">${lo} ~ ${hi}<small> ${p ? p.u : ''}</small></b></div>`;
    }).join('')}
            </div>
            <div style="font-size:11.5px;color:var(--muted)">已应用：<b style="color:var(--ink)">${t.applied.join('、')}</b> · 更新于 ${t.up}</div>
            <div style="display:flex;gap:8px">${U.btnXs('编辑规则')}${U.btnXs('应用到栏舍')}${U.btnXs('删除', 'App.toast(\'删除操作需二次确认（演示）\',\'warn\')', 'danger')}</div>
          </div>`)).join('')}
      </div>
      <div style="margin-top:14px">
        ${U.card('模板应用关系', U.table(
          ['栏舍', '当前模板', '同步时间', '本地覆盖项', '状态', { t: '操作' }],
          [
            ['A1 育肥舍', '育肥舍标准', '11-28 09:00', '无', U.badge('跟随模板', 'ok'), U.btnXs('解除')],
            ['A2 育肥舍', '育肥舍标准', '11-28 09:00', '氨气告警值 15 ppm', U.badge('存在覆盖', 'warn'), U.btnXs('查看')],
            ['A3 育肥舍', '育肥舍标准', '11-28 09:00', '无', U.badge('跟随模板', 'ok'), U.btnXs('解除')],
            ['B1 保育舍', '保育舍标准', '11-20 10:30', '无', U.badge('跟随模板', 'ok'), U.btnXs('解除')],
            ['B2 保育舍', '保育舍标准', '11-20 10:30', '温度上限 +1°C', U.badge('存在覆盖', 'warn'), U.btnXs('查看')],
            ['C1 产房', '产房专用', '12-02 08:15', '无', U.badge('跟随模板', 'ok'), U.btnXs('解除')]
          ]))}
      </div>`;
    }
  };

  /* ---------------- 历史数据存储 ---------------- */
  VIEWS['env.history'] = {
    t: '历史数据存储', d: '存储容量、保留策略与历史数据检索',
    render(el) {
      const api = window.API_DATA || {};
      const hp = api.history && api.history.points && api.history.points.length ? api.history.points : null;
      el.innerHTML = `
      ${U.kpi({ label: '累计存储', value: '2.4', unit: 'TB', color: 'accent', foot: '原始 + 清洗后双写' })}
      ${U.kpi({ label: '今日入库', value: '48.6', unit: '万条', color: 'ok', foot: `约 4.2 GB · ${U.trend('up', '+2.1万')}` })}
      ${U.kpi({ label: '磁盘占用', value: '61', unit: '%', color: 'ok', foot: '4TB 数据盘 · 预计可用 14 个月' })}
      ${U.kpi({ label: '保留策略', value: '365', unit: '天', color: 'accent', foot: '清洗后明细 90 天 · 聚合 365 天' })}

      <div class="grid g2" style="grid-template-columns:2fr 3fr">
        ${U.card('存储构成与保留策略', `
          ${[['原始明细数据', 34, '90 天后自动降采样', 'accent'], ['清洗后明细', 28, '90 天', 'ok'], ['分钟聚合', 21, '365 天', 'info'], ['小时/日报表', 17, '永久保存', 'warn']].map(([n, v, p, c]) => `
            <div style="margin-bottom:14px">
              <div style="display:flex;justify-content:space-between;font-size:12.5px;margin-bottom:5px"><span>${n}</span><span style="color:var(--muted);font-size:11.5px">${p}</span></div>
              ${U.progress(v, c)}
            </div>`).join('')}
          <div style="display:flex;gap:8px;margin-top:4px">${U.btnXs('调整策略')}${U.btnXs('立即归档')}</div>
        `)}
        ${U.card('历史数据检索', `
          <div class="toolbar" style="margin-bottom:10px">
            <select class="inp"><option>A1 育肥舍</option><option>A2 育肥舍</option><option>B1 保育舍</option></select>
            <select class="inp"><option>温度</option><option>湿度</option><option>氨气</option></select>
            <input class="inp" value="2026-12-11 00:00 ~ 2026-12-11 08:00" style="width:220px">
            ${U.btn('查询', 'App.toast(\'检索完成：命中 2,880 条（演示数据）\',\'ok\')', 'primary')}
            ${U.btn('导出 CSV')}
          </div>
          <div id="histChart" style="height:210px"></div>
          <div style="font-size:11.5px;color:var(--muted);margin-top:6px">${hp ? '命中 ' + hp.length + ' 条 · 数据来自 env_monitor 库 · 可导出全量' : '命中 2,880 条 · 展示前 24 条聚合结果 · 可导出全量'}</div>
        `)}
      </div>

      <div style="margin-top:14px">
        ${U.card('检索结果明细' + (hp ? '（A1 舍 · 最近 24 小时）' : '（示例）'), U.table(
          ['时间', '栏舍', '温度', '湿度', '氨气', 'CO₂', '状态'],
          hp ? hp.slice(0, 10).map(p => [
            `<span class="num">${p.t}</span>`, 'A1', `<span class="num">${p.temp} °C</span>`, `<span class="num">${p.hum} %</span>`,
            `<span class="num">${p.nh3 != null ? p.nh3 : '-'} ppm</span>`, `<span class="num">${p.co2 != null ? Math.round(p.co2) : '-'} ppm</span>`,
            p.temp > 32 ? U.badge('超标', 'danger') : U.badge('正常', 'ok')
          ]) : DATA.QUERY_ROWS.slice(0, 10).map(r => [
            `<span class="num">${r.t}</span>`, r.barn, `<span class="num">${r.temp}</span>`, `<span class="num">${r.hum}</span>`,
            `<span class="num">${r.nh3}</span>`, `<span class="num">${r.co2}</span>`,
            r.ok === '超标' ? U.badge('超标', 'danger') : U.badge('正常', 'ok')
          ]), { h: 262 }) + U.pager(1, 12))}
      </div>`;

      CH.line('histChart', hp ? { x: hp.map(p => p.t), h: 206, series: [
        { name: 'A1 温度', data: hp.map(p => p.temp), areaOpacity: .08 },
        { name: 'A1 湿度', data: hp.map(p => p.hum), areaOpacity: .08 }
      ] } : { x: DATA.HISTORY_Q.x, h: 206, series: [
        { name: 'A1 温度', data: DATA.HISTORY_Q.a, areaOpacity: .08 },
        { name: 'A1 湿度', data: DATA.HISTORY_Q.b, areaOpacity: .08 }
      ] });
    }
  };
})();
