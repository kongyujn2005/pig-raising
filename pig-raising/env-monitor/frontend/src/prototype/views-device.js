/* ============ 视图：设备监控与联动控制子系统 ============ */
(() => {
  const { C } = CH, U = UI;
  const devIcon = t => ({
    风机: '<path d="M12 12c-2-2.5-3-5-2-7 1-1.7 3.5-1.5 4 .5.6 2-1 4.5-2 6.5z"/><path d="M12 12c2.5-2 5-3 7-2 1.7 1 1.5 3.5-.5 4-2 .6-4.5-1-6.5-2z"/><path d="M12 12c2 2.5 3 5 2 7-1 1.7-3.5 1.5-4-.5-.6-2 1-4.5 2-6.5z"/><path d="M12 12c-2.5 2-5 3-7 2-1.7-1-1.5-3.5.5-4 2-.6 4.5 1 6.5 2z"/>',
    水泵: '<circle cx="12" cy="13" r="7"/><path d="M12 10v6M9 13h6"/>',
    卷帘机: '<rect x="3" y="4" width="18" height="3" rx="1"/><path d="M6 7v9M18 7v9M6 16h12"/>',
    照明: '<circle cx="12" cy="12" r="4"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1"/>',
    加湿器: '<path d="M12 3c2 3 4 5.5 4 8a4 4 0 1 1-8 0c0-2.5 2-5 4-8z"/>',
    喂料线: '<rect x="4" y="6" width="16" height="4" rx="2"/><circle cx="8" cy="16" r="2.5"/><circle cx="16" cy="16" r="2.5"/>',
    热风炉: '<rect x="5" y="4" width="14" height="16" rx="2"/><path d="M12 9c-1.5 2-2.5 3-2.5 4.5a2.5 2.5 0 0 0 5 0C14.5 12 13.5 11 12 9z"/>',
    摄像头: '<rect x="2" y="7" width="13" height="10" rx="2"/><path d="m15 10 7-3v10l-7-3"/>'
  }[t] || '<circle cx="12" cy="12" r="8"/>');

  function devCard(d) {
    const stCls = d.st === 'fault' ? 'fault' : d.st === 'off' ? 'off' : '';
    const stTxt = d.st === 'fault' ? ['故障', 'danger'] : d.st === 'off' ? ['待机', 'plain'] : ['运行', 'ok'];
    return `<div class="dev-card ${stCls}" onclick="App.toast('设备详情（演示）：${d.id} ${d.name}')">
      <div class="d-top"><div class="d-ico"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${devIcon(d.type)}</svg></div>
      <span class="st-dot ${d.st === 'fault' ? 'fault' : d.st === 'off' ? 'off' : 'on'}"></span></div>
      <div class="d-name">${d.name}</div>
      <div class="d-meta"><span class="d-id">${d.id}</span><span class="badge ${stTxt[1]}" style="font-size:10px;padding:1px 7px">${stTxt[0]}</span></div>
      <div class="d-meta"><span>累计 ${d.run}</span><span>${d.model}</span></div>
    </div>`;
  }

  /* ---------------- 自动调控联动 ---------------- */
  VIEWS['device.auto'] = {
    t: '自动调控联动', d: '联动引擎运行状态、自动调控记录与执行日志',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '引擎状态', value: '运行中', color: 'ok', foot: '连续运行 32 天 · 3 条策略启用' })}
      ${U.kpi({ label: '今日自动调控', value: 38, unit: '次', color: 'accent', foot: `成功率 97.4% · ${U.trend('up', '环比 +6 次')}` })}
      ${U.kpi({ label: '平均执行耗时', value: '1.1', unit: '秒', color: 'ok', foot: '指令下发→设备动作反馈' })}
      ${U.kpi({ label: '今日节电', value: '12.6', unit: 'kWh', color: 'warn', foot: '对比手动调控基线估算' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('今日自动调控记录', U.table(
          ['时间', '触发策略', '执行动作', '执行耗时', '结果', { t: '详情' }],
          DATA.AUTO_LOGS.map(l => [
            `<span class="num">${l.t}</span>`, `<b>${l.rule}</b>`, l.act, `<span class="num">${l.cost}</span>`,
            l.res === '成功' ? U.badge('成功', 'ok') : U.badge(l.res, 'plain'), U.btnXs('查看')
          ]), { h: 292 }))}
        ${U.card('引擎运行监控', `
          <div id="autoGauge" style="height:170px"></div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:6px">
            ${[['策略命中', '41 次'], ['指令下发', '39 条'], ['反馈超时', '1 条'], ['人工接管', '0 次']].map(([k, v]) =>
      `<div class="b-env-cell" style="padding:9px 12px"><span>${k}</span><b class="num" style="font-size:14px">${v}</b></div>`).join('')}
          </div>
          <div style="display:flex;gap:8px;margin-top:12px">${U.btnXs('暂停引擎', '', 'danger')}${U.btnXs('引擎配置')}</div>
        `)}
      </div>

      <div style="margin-top:14px">
        ${U.card('自动调控执行量 · 近 7 日', '<div id="autoBar" style="height:240px"></div>', { sub: '按策略类型统计执行次数' })}
      </div>`;

      CH.gauge('autoGauge', { val: 97.4, h: 166, name: '今日成功率', unit: '', color: C.ok, dec: 1 });
      CH.bar('autoBar', { x: DATA.week, h: 236, stack: true, series: [
        { name: '高温通风', data: [12, 8, 10, 6, 14, 11, 5], itemStyle: { color: C.accent } },
        { name: '氨气排风', data: [6, 5, 4, 7, 5, 8, 4], itemStyle: { color: C.warn } },
        { name: '低温热风', data: [2, 1, 0, 2, 1, 0, 0], itemStyle: { color: C.info } }
      ] });
    }
  };

  /* ---------------- 联动策略配置 ---------------- */
  VIEWS['device.strategy'] = {
    t: '联动策略配置', d: '「条件 → 动作」式联动策略可视化编排',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12.5px;color:var(--muted)">共 ${DATA.LINK_RULES.length} 条策略 · 启用 ${DATA.LINK_RULES.filter(r => r.on).length} 条</span>
        <span class="sp"></span>
        ${U.btn('新建策略', 'App.toast(\'新建策略（演示）：将打开条件-动作编排器\')', 'primary')}
      </div>

      <div class="grid g2">
        ${DATA.LINK_RULES.map(r => U.card(`<span style="display:inline-flex;align-items:center;gap:8px">${r.name}${r.on ? U.badge('已启用', 'ok') : U.badge('已停用', 'plain')}</span>`, `
          <div style="display:flex;align-items:stretch;gap:10px;margin:4px 0 12px">
            <div style="flex:1;background:var(--bg3);border:1px solid var(--rule);border-radius:8px;padding:10px 12px">
              <span style="font-size:10.5px;color:var(--warn);letter-spacing:.08em;font-weight:700">IF 触发条件</span>
              <div style="font-size:12.8px;margin-top:4px" class="num">${r.trig}</div>
            </div>
            <div style="align-self:center;color:var(--accent);font-weight:800">→</div>
            <div style="flex:1;background:var(--accent-soft);border:1px solid var(--accent);border-radius:8px;padding:10px 12px">
              <span style="font-size:10.5px;color:var(--accent);letter-spacing:.08em;font-weight:700">THEN 执行动作</span>
              <div style="font-size:12.8px;margin-top:4px">${r.act}</div>
            </div>
          </div>
          <div style="display:flex;align-items:center;gap:14px;font-size:12px;color:var(--muted)">
            <span>累计执行 <b class="num" style="color:var(--ink)">${r.runs}</b> 次</span>
            <span>成功 <b class="num" style="color:var(--ok)">${r.succ}</b> 次</span>
            <span>最近 ${r.last}</span>
            <span style="margin-left:auto">${U.sw(r.on)}</span>
          </div>
          <div style="display:flex;gap:8px;margin-top:12px">${U.btnXs('编辑')}${U.btnXs('复制')}${U.btnXs('执行记录')}${U.btnXs('删除', 'App.toast(\'删除操作需二次确认（演示）\',\'warn\')', 'danger')}</div>
        `)).join('')}
      </div>

      ${U.card('策略执行时间线 · 今日', `
        <div class="timeline">
          ${DATA.AUTO_LOGS.slice(0, 5).map(l => `<div class="tl-item ${l.res === '成功' ? 'ok' : 'warn'}"><div class="tl-time">${l.t}</div><div class="tl-txt"><b>${l.rule}</b> · ${l.act} <span style="color:var(--muted)">（耗时 ${l.cost}）</span></div></div>`).join('')}
        </div>`)}
      </div>`;
    }
  };

  /* ---------------- 设备台账管理 ---------------- */
  VIEWS['device.ledger'] = {
    t: '设备台账管理', d: '全场设备资产档案与生命周期管理',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <div class="search-inp"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><circle cx="11" cy="11" r="7"/><path d="m21 21-4-4"/></svg><input class="inp" placeholder="搜索设备编号 / 名称"></div>
        <select class="inp"><option>全部类型</option><option>风机</option><option>水泵</option><option>卷帘机</option><option>照明</option><option>摄像头</option></select>
        <select class="inp"><option>全部栏舍</option>${DATA.BARNS.map(b => `<option>${b.name.split(' ')[0]}</option>`).join('')}</select>
        <select class="inp"><option>全部状态</option><option>运行</option><option>待机</option><option>故障</option></select>
        <span class="sp"></span>
        ${U.btn('导出台账')}
        ${U.btn('新增设备', 'App.toast(\'新增设备（演示）：将打开设备登记表单\')', 'primary')}
      </div>

      ${U.kpi({ label: '设备总数', value: 132, unit: '台', color: 'accent', foot: '风机 24 · 水泵 12 · 卷帘 16 · 照明 28 · 其他 52' })}
      ${U.kpi({ label: '运行中', value: 118, unit: '台', color: 'ok', foot: '自动模式 86 台 · 手动 32 台' })}
      ${U.kpi({ label: '待机', value: 11, unit: '台', color: 'plain', foot: '按策略间歇启停' })}
      ${U.kpi({ label: '故障', value: 3, unit: '台', color: 'danger', foot: '2 台已建维修工单 · 1 台待配件' })}

      <div style="margin-top:14px">
        ${U.card('设备台账', U.table(
          ['设备编号', '设备名称', '类型', '型号', '所属栏舍', '投运日期', '累计运行', '状态', { t: '操作' }],
          DATA.DEVICES.map(d => [
            `<span class="num" style="color:var(--accent)">${d.id}</span>`, d.name, d.type, `<span class="num">${d.model}</span>`, d.barn,
            `<span class="num" style="color:var(--muted)">${d.date}</span>`, `<span class="num">${d.run}</span>`, U.ST.dev[d.st],
            `${U.btnXs('编辑')}${U.btnXs('详情')}${U.btnXs('报废', 'App.toast(\'报废需审批（演示）\',\'warn\')', 'danger')}`
          ]), { h: 420 }) + U.pager(1, 7))}
      </div>`;
    }
  };

  /* ---------------- 设备在线监测 ---------------- */
  VIEWS['device.online'] = {
    t: '设备在线监测', d: '设备实时在线状态、心跳与可用率监测',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span class="badge ok">在线率 94.7% · 目标 ≥ 95%</span>
        <span class="sp"></span>
        <select class="inp"><option>全部栏舍</option>${DATA.BARNS.map(b => `<option>${b.name.split(' ')[0]}</option>`).join('')}</select>
        <select class="inp"><option>全部状态</option><option>在线</option><option>离线</option><option>故障</option></select>
      </div>
      ${U.kpi({ label: '在线设备', value: 125, unit: '台', color: 'ok', foot: '心跳周期 10 秒 · 全部正常' })}
      ${U.kpi({ label: '离线设备', value: 4, unit: '台', color: 'plain', foot: 'D1 传感器 ×1 · D1 摄像头 ×1 · 计划停用 ×2' })}
      ${U.kpi({ label: '故障设备', value: 3, unit: '台', color: 'danger', foot: '平均故障响应 18 分钟' })}
      ${U.kpi({ label: '30 天可用率', value: '99.2', unit: '%', color: 'accent', foot: `${U.trend('up', '+0.3%')} · 计划维护除外` })}

      <div class="grid g2" style="margin-top:14px;grid-template-columns:3fr 2fr">
        ${U.card('设备墙', `<div class="dev-grid">${DATA.DEVICES.map(devCard).join('')}</div>`, { sub: '点击卡片查看详情（演示）' })}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('状态分布', '<div id="onPie" style="height:200px"></div>')}
          ${U.card('离线设备清单', `<div class="mini-list">
            <div class="mini-item"><span class="st-dot off"></span><b style="font-weight:600">S-D1-01 温湿度传感器</b><span class="mi-t">2 小时前</span></div>
            <div class="mini-item"><span class="st-dot off"></span><b style="font-weight:600">CAM-D1 摄像头</b><span class="mi-t">昨天 22:41</span></div>
            <div class="mini-item"><span class="st-dot fault"></span><b style="font-weight:600">PUMP-E1-01 水泵</b><span class="mi-t">今天 05:12</span></div>
          </div>`)}
        </div>
      </div>`;

      CH.pie('onPie', { h: 196, legend: false, data: [
        { name: '在线运行', value: 118, itemStyle: { color: C.ok } },
        { name: '在线待机', value: 11, itemStyle: { color: C.accent } },
        { name: '离线', value: 4, itemStyle: { color: C.muted } },
        { name: '故障', value: 3, itemStyle: { color: C.danger } }
      ], label: { show: false } });
    }
  };

  /* ---------------- 设备远程控制 ---------------- */
  VIEWS['device.remote'] = {
    t: '设备远程控制', d: '风机 / 水泵 / 卷帘 / 照明等设备远程开关与调节',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span class="badge accent">当前模式：远程手动</span>
        ${U.chip('全部', true)}${U.chip('风机')}${U.chip('水泵')}${U.chip('卷帘机')}${U.chip('照明')}
        <span class="sp"></span>
        <span style="font-size:12px;color:var(--muted)">控制指令需二次确认，全程留痕审计</span>
        ${U.btn('切换自动模式', 'App.toast(\'模式切换需场长授权（演示）\',\'warn\')')}
      </div>

      <div class="grid g3">
        ${[
      ['FAN-A2-01', 'A2舍 1号风机', '风机', true, '风速档位', 3, ['1 档', '2 档', '3 档']],
      ['FAN-A2-02', 'A2舍 2号风机', '风机', true, '风速档位', 2, ['1 档', '2 档', '3 档']],
      ['FAN-B1-01', 'B1舍 1号风机', '风机', false, '风速档位', 1, ['1 档', '2 档', '3 档']],
      ['PUMP-A1-01', 'A1舍湿帘水泵', '水泵', false, '水压', 60, ['低', '中', '高']],
      ['HUM-B1-01', 'B1舍加湿器', '加湿器', false, '雾化量', 45, ['低', '中', '高']],
      ['CUR-B2-01', 'B2舍南侧卷帘机', '卷帘机', true, '开启度', 40, ['25%', '50%', '75%']],
      ['LIT-A1-01', 'A1舍照明组', '照明', true, '亮度', 70, ['30%', '60%', '100%']],
      ['HEA-C1-01', 'C1舍热风炉', '热风炉', false, '目标温度', 26, ['24°C', '26°C', '28°C']],
      ['FEE-A1-01', 'A1舍喂料线', '喂料线', true, '下料速度', 80, ['慢', '中', '快']]
    ].map(([id, name, type, on, pl, v, marks]) => `
      <div class="card">
        <div class="card-h" style="margin-bottom:10px">
          <div class="d-ico" style="width:30px;height:30px;border-radius:8px;background:var(--accent-soft);color:var(--accent);display:flex;align-items:center;justify-content:center">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${devIcon(type)}</svg>
          </div>
          <div><b style="font-size:13.5px">${name}</b><div style="font-size:10.5px;color:var(--muted);font-family:var(--mono)">${id}</div></div>
          <span class="h-sp"></span>${U.swLg(on)}
        </div>
        <div style="font-size:11.5px;color:var(--muted);margin-bottom:6px">${pl}</div>
        <input type="range" class="range" min="0" max="100" value="${v}" ${on ? '' : 'disabled'}>
        <div style="display:flex;justify-content:space-between;font-size:10.5px;color:var(--muted);margin-top:2px">${marks.map(m => `<span>${m}</span>`).join('')}</div>
        <div style="display:flex;align-items:center;gap:8px;margin-top:12px">
          <span class="badge ${on ? 'ok' : 'plain'}">${on ? '运行中' : '已停机'}</span>
          <span class="sp" style="flex:1"></span>
          ${U.btnXs('下发指令', "App.toast('控制指令已下发，设备反馈正常（演示）','ok')", 'primary')}
          ${U.btnXs('定时任务')}
        </div>
      </div>`).join('')}
      </div>

      ${U.card('最近控制指令记录', U.table(
        ['时间', '设备', '指令', '下发人', '方式', '设备反馈', '结果'],
        [
          ['08:42:15', 'FAN-A2-01', '开启至 3 档', '联动引擎', '自动', '已运行 · 电流 2.1A', U.badge('成功', 'ok')],
          ['08:40:02', 'CUR-B2-01', '开启度 40%', '李工', '手动', '到位反馈正常', U.badge('成功', 'ok')],
          ['08:12:44', 'LIT-A1-01', '亮度 70%', '定时任务', '定时', '已生效', U.badge('成功', 'ok')],
          ['07:58:02', 'FAN-A2-01', '下调至 2 档', '联动引擎', '自动', '已运行', U.badge('成功', 'ok')],
          ['07:30:11', 'PUMP-A1-01', '启动', '小陈', '手动', '超时无反馈', U.badge('失败', 'danger')]
        ], { h: 240 }))}
      </div>`;
    }
  };

  /* ---------------- 设备故障告警 ---------------- */
  VIEWS['device.fault'] = {
    t: '设备故障告警', d: '设备故障实时告警、维修工单与故障分析',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '当前故障', value: 3, unit: '台', color: 'danger', foot: '严重 1 · 一般 2' })}
      ${U.kpi({ label: '本月故障', value: 17, unit: '次', color: 'warn', foot: `${U.trend('down', '环比 -22%')} · 老化设备为主` })}
      ${U.kpi({ label: '平均修复时长', value: '2.6', unit: '小时', color: 'accent', foot: '紧急故障 40 分钟内到场' })}
      ${U.kpi({ label: ' MTBF 平均无故障', value: '412', unit: '小时', color: 'ok', foot: '风机类设备均值' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('故障清单', U.table(
          ['设备编号', '设备名称', '故障类型', '发生时间', '级别', '状态', '关联工单', { t: '操作' }],
          DATA.FAULTS.map(f => [
            `<span class="num" style="color:var(--accent)">${f.dev}</span>`, f.name, f.type,
            `<span class="num" style="color:var(--muted)">${f.t}</span>`, U.lvBadge(f.lv),
            f.st === '已闭环' ? U.badge('已闭环', 'ok') : f.st === '处理中' ? U.badge('处理中', 'warn') : U.badge('待处理', 'danger'),
            `<span class="link">${f.order}</span>`,
            `${U.btnXs('详情')}${U.btnXs('建维修单')}`
          ]), { h: 300 }))}
        ${U.card('故障类型分布 · 本月', '<div id="faultPie" style="height:296px"></div>')}
      </div>

      ${U.card('故障高发设备 TOP5', U.table(
        ['设备', '栏舍', '类型', '本月故障次数', '累计运行时长', '建议'],
        [
          ['FAN-A1-03', 'A1', '风机', '4 次', '3,120h', U.badge('建议预防性更换轴承', 'warn')],
          ['PUMP-E1-01', 'E1', '水泵', '3 次', '517h', U.badge('电机绝缘检测不达标', 'danger')],
          ['CUR-A2-01', 'A2', '卷帘机', '2 次', '388h', U.badge('限位开关老化', 'warn')],
          ['FEE-B1-02', 'B1', '喂料线', '2 次', '1,455h', U.badge('下料口异物清理', 'info')],
          ['LIT-B2-02', 'B2', '照明', '2 次', '2,830h', U.badge('驱动电源更换', 'info')]
        ]))}
      </div>`;

      CH.pie('faultPie', { h: 292, data: [
        { name: '电机/传动类', value: 6, itemStyle: { color: C.accent } },
        { name: '电气类', value: 4, itemStyle: { color: C.warn } },
        { name: '通信类', value: 3, itemStyle: { color: C.info } },
        { name: '结构/堵塞类', value: 3, itemStyle: { color: C.ok } },
        { name: '其他', value: 1, itemStyle: { color: C.muted } }
      ], legend: 'right' });
    }
  };

  /* ---------------- 视频监控联动 ---------------- */
  VIEWS['device.video'] = {
    t: '视频监控联动', d: '栏舍视频监控、云台控制与告警联动录像',
    render(el) {
      const camScene = cam => `
        <div class="cam-view">
          <div class="cam-scene"></div>
          <div class="cam-objs">
            <div class="cam-obj" data-l="猪群 · 识别正常" style="left:18%;top:48%;width:22%;height:26%"></div>
            <div class="cam-obj" data-l="饮水器 · 正常" style="left:64%;top:30%;width:10%;height:22%"></div>
            <div class="cam-obj" data-l="栏门 · 已关闭" style="left:44%;top:66%;width:16%;height:14%"></div>
          </div>
          <div class="scan"></div><div class="sweep"></div>
          <div class="cam-bar"><span>CAM-${cam.id} · ${cam.res}</span><span>2026-12-11 08:31:22</span></div>
        </div>`;
      const cams = [
        { id: 'CAM-A1', name: 'A1舍东通道', on: true },
        { id: 'CAM-B1', name: 'B1舍产床区', on: true },
        { id: 'CAM-C1', name: 'C1舍分娩区', on: true },
        { id: 'CAM-D1', name: 'D1舍隔离区', on: false }
      ];
      el.innerHTML = `
      <div class="toolbar">
        <span class="badge ok">在线 3 / 4 · 录像存储保留 30 天</span>
        <span class="sp"></span>
        ${U.btn('轮巡模式', 'App.toast(\'已开启 4 分屏轮巡（演示）\',\'ok\')')}
        ${U.btn('录像回放')}
        ${U.btn('告警联动设置')}
      </div>

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        <div class="grid g2" style="gap:12px">
          ${cams.map(cam => `
            <div>
              <div class="cam-frame ${cam.on ? '' : 'cam-off'}">
                ${cam.on ? camScene(cam) : `<div class="cam-view-off"><svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="2" y="7" width="13" height="10" rx="2"/><path d="m15 10 7-3v10l-7-3"/></svg>设备离线<br><span style="font-size:10.5px">最后在线 昨天 22:41</span></div>`}
              </div>
              <div class="cam-foot">
                <b style="font-size:12.8px">${cam.name}</b>
                <span style="margin-left:auto">${cam.on ? U.badge('在线', 'ok') : U.badge('离线', 'plain')}</span>
                ${U.btnXs('抓拍', "App.toast('抓拍成功并已存档（演示）','ok')")}
                ${U.btnXs(cam.on ? '关闭' : '打开')}
              </div>
            </div>`).join('')}
        </div>
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('云台控制 · CAM-A1', `
            <div style="display:flex;gap:16px;align-items:flex-start">
              <div class="ptz">
                <button onclick="App.demo()">↖</button><button onclick="App.demo()">↑</button><button onclick="App.demo()">↗</button>
                <button onclick="App.demo()">←</button><button class="pc" onclick="App.toast('回到预置位（演示）','ok')">◎</button><button onclick="App.demo()">→</button>
                <button onclick="App.demo()">↙</button><button onclick="App.demo()">↓</button><button onclick="App.demo()">↘</button>
              </div>
              <div style="flex:1;display:flex;flex-direction:column;gap:10px">
                <div><div style="font-size:11.5px;color:var(--muted);margin-bottom:5px">变焦</div><input type="range" class="range" min="0" max="100" value="35"></div>
                <div><div style="font-size:11.5px;color:var(--muted);margin-bottom:5px">预置位列表</div>
                  <div style="display:flex;flex-direction:column;gap:6px;font-size:12px">
                    <span class="chip" style="justify-content:space-between">① 东通道全景</span>
                    <span class="chip" style="justify-content:space-between">② 风机窗口</span>
                    <span class="chip" style="justify-content:space-between">③ 栏门入口</span>
                  </div>
                </div>
              </div>
            </div>
            <div style="display:flex;gap:8px;margin-top:12px">${U.btnXs('开始录像', "App.toast('手动录像已开始（演示）','ok')", 'primary')}${U.btnXs('对讲')}</div>
          `)}
          ${U.card('告警联动录像记录', `<div class="mini-list">
            ${DATA.CAM_LOGS.map(l => `<div class="mini-item"><span class="mi-t">${l.t}</span><b style="font-weight:600;flex:1">${l.act}</b>${l.res === '成功' ? U.badge('成功', 'ok') : U.badge('失败', 'danger')}</div>`).join('')}
          </div>`)}
          ${U.card('存储概览', `
            <div style="font-size:12.5px;color:var(--muted);margin-bottom:8px">录像存储：2.1 TB / 4 TB · 保留 30 天</div>
            ${U.progress(52, 'accent')}
            <div style="display:flex;gap:8px;margin-top:12px">${U.btnXs('清理策略')}</div>
          `)}
        </div>
      </div>`;
    }
  };
})();
