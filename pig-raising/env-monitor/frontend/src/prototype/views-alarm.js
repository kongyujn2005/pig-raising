/* ============ 视图：预警告警与工单处置子系统 ============ */
(() => {
  const { C } = CH, U = UI;

  /* ---------------- 异常预警判定 ---------------- */
  VIEWS['alarm.rules'] = {
    t: '异常预警判定', d: '判定规则配置与判定引擎运行状态',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '判定规则', value: DATA.JUDGE_RULES.length, unit: '条', color: 'accent', foot: `启用 ${DATA.JUDGE_RULES.filter(r => r.on).length} 条` })}
      ${U.kpi({ label: '今日判定次数', value: '18,422', unit: '次', color: 'ok', foot: '每 30 秒滚动窗口判定' })}
      ${U.kpi({ label: '触发告警', value: 14, unit: '次', color: 'warn', foot: '命中率 0.08% · 无误报集群' })}
      ${U.kpi({ label: '判定准确率', value: '97.8', unit: '%', color: 'ok', foot: `${U.trend('up', '+0.6%')} · 人工复核回溯` })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('判定规则', U.table(
          ['监测参数', '触发条件', '告警级别', '今日命中', '状态', { t: '操作' }],
          DATA.JUDGE_RULES.map(r => [
            `<b>${r.param}</b>`, `<span class="num" style="font-size:12px">${r.cond}</span>`, U.lvBadge(r.level),
            `<span class="num">${r.hits}</span>`, U.sw(r.on), U.btnXs('编辑')
          ]), { h: 278 }))}
        ${U.card('判定引擎状态', `
          <div style="display:flex;gap:18px;align-items:center;margin-bottom:14px">
            <div style="width:10px;height:10px;border-radius:50%;background:var(--ok);box-shadow:0 0 0 4px var(--ok-soft)"></div>
            <div><b style="font-size:14px">引擎运行中</b><div style="font-size:11.5px;color:var(--muted)">实时流计算 · Flink 窗口引擎</div></div>
            <span style="margin-left:auto">${U.badge('连续运行 32 天', 'ok')}</span>
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:14px">
            ${[['滚动窗口', '5 分钟'], ['判定周期', '30 秒'], ['吞吐', '4.2 万条/分'], ['积压', '0 条']].map(([k, v]) =>
      `<div class="b-env-cell" style="padding:9px 12px"><span>${k}</span><b class="num" style="font-size:14px">${v}</b></div>`).join('')}
          </div>
          <div style="display:flex;gap:8px">${U.btnXs('手动判定测试')}${U.btnXs('引擎参数')}${U.btnXs('规则日志')}</div>
        `)}
      </div>

      <div style="margin-top:14px">
        ${U.card('最近判定记录', U.table(
          ['时间', '栏舍', '判定内容', '原始值', '窗口均值', '判定结果', '动作'],
          [
            ['08:42:15', 'A2', '温度 > 32°C 持续 5 分钟', '36.2 °C', '34.8 °C', U.lvBadge('严重') + U.badge('触发告警', 'danger'), '推送 + 自动工单'],
            ['08:15:30', 'B2', '氨气 > 15 ppm 持续 3 分钟', '16.8 ppm', '15.9 ppm', U.lvBadge('严重') + U.badge('触发告警', 'danger'), '推送 + 自动工单'],
            ['08:12:00', 'A1', '温度 > 32°C 持续 5 分钟', '30.1 °C', '28.6 °C', U.badge('未触发', 'ok'), '—'],
            ['07:56:10', 'A2', 'CO₂ > 3000 ppm 持续 10 分钟', '3240 ppm', '3120 ppm', U.lvBadge('一般') + U.badge('触发告警', 'warn'), '推送'],
            ['07:30:45', 'B1', '湿度 > 80% 持续 15 分钟', '82 %', '81 %', U.lvBadge('提示') + U.badge('触发告警', 'info'), '界面提示'],
            ['07:00:00', 'D1', 'S-D1-01 5 分钟无心跳', '离线', '—', U.lvBadge('紧急') + U.badge('触发告警', 'danger'), '电话 + 广播 + 工单']
          ]))}
      </div>`;
    }
  };

  /* ---------------- 告警等级划分 ---------------- */
  VIEWS['alarm.level'] = {
    t: '告警等级划分', d: '四级告警体系、响应时效（SLA）与通知范围',
    render(el) {
      const colors = { info: C.info, warn: C.warn, severe: C.severe, danger: C.danger };
      el.innerHTML = `
      <div class="grid g4">
        ${DATA.LEVELS.map(l => U.card(`<span style="display:inline-flex;align-items:center;gap:8px"><i style="width:10px;height:10px;border-radius:50%;background:${colors[l.color]};display:inline-block"></i>${l.name}</span>`, `
          <div style="display:flex;flex-direction:column;gap:9px">
            <div style="display:flex;justify-content:space-between;font-size:12.5px"><span style="color:var(--muted)">响应时效</span><b>${l.sla}</b></div>
            <div style="display:flex;justify-content:space-between;font-size:12.5px"><span style="color:var(--muted)">通知范围</span><b>${l.range}</b></div>
            <div style="display:flex;justify-content:space-between;font-size:12.5px"><span style="color:var(--muted)">本月触发</span><b class="num" style="font-size:16px;color:${colors[l.color]}">${l.month} 次</b></div>
            <div>${U.btnXs('编辑等级')}</div>
          </div>`)).join('')}
      </div>

      <div class="grid g2" style="margin-top:14px;grid-template-columns:2fr 3fr">
        ${U.card('等级分布 · 本月', '<div id="lvPie" class="chart" style="height:262px"></div>')}
        ${U.card('等级定义与升级规则', U.table(
          ['级别', '判定来源', '响应 SLA', '超时动作', '通知渠道', '工单策略'],
          [
            [U.lvBadge('提示'), '参数临界 / 恢复通知', '2 小时', '界面提醒', '微信', '不自动建单'],
            [U.lvBadge('一般'), '单参数超限（短时）', '1 小时', '短信催办', '微信 + 短信', '值班员建单'],
            [U.lvBadge('严重'), '持续超限 / 设备异常', '15 分钟', '电话语音催办', '微信 + 短信 + 电话', '自动建单'],
            [U.lvBadge('紧急'), '通信中断 / 疑似疫病', '5 分钟', '场长短信 + 广播', '全渠道 + 声光广播', '自动建单 + 电话确认']
          ]))}
      </div>

      ${U.card('升级 / 降级规则说明', `
        <div style="font-size:12.8px;line-height:2;color:var(--muted)">
          <p>· 同一栏舍 <b style="color:var(--ink)">30 分钟内 3 次「一般」告警</b> → 自动升级为「严重」并合并建单</p>
          <p>· 「严重」告警 <b style="color:var(--ink)">15 分钟未确认</b> → 升级为「紧急」并电话通知场长</p>
          <p>· 告警恢复且持续 30 分钟正常 → 自动降级为「提示」并记录恢复时间</p>
        </div>`)}
      </div>`;

      CH.pie('lvPie', { h: 258, data: [
        { name: '提示', value: 126, itemStyle: { color: C.info } },
        { name: '一般', value: 58, itemStyle: { color: C.warn } },
        { name: '严重', value: 12, itemStyle: { color: C.severe } },
        { name: '紧急', value: 2, itemStyle: { color: C.danger } }
      ], legend: 'right' });
    }
  };

  /* ---------------- 多渠道告警推送 ---------------- */
  VIEWS['alarm.push'] = {
    t: '多渠道告警推送', d: '短信 / 电话 / 微信 / 邮件 / 现场广播推送管理',
    render(el) {
      const icons = {
        短信: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
        电话语音: '<path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.13 1 .36 2 .72 2.8a2 2 0 0 1-.45 2.1L8.1 9.9a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.45c.9.36 1.9.6 2.8.72A2 2 0 0 1 22 16.9z"/>',
        微信服务号: '<path d="M21 11.5a8.4 8.4 0 0 1-8.5 8.3 9 9 0 0 1-3.9-.9L4 20l1.2-3.5A8 8 0 0 1 4 11.5 8.4 8.4 0 0 1 12.5 3 8.4 8.4 0 0 1 21 11.5z"/>',
        邮件: '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-10 6L2 7"/>',
        现场声光广播: '<path d="M3 11 21 5v12L3 13v-2z"/><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6"/>'
      };
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12.5px;color:var(--muted)">推送时段 06:00 ~ 23:00 · 免打扰时段仅推送「严重/紧急」</span>
        <span class="sp"></span>
        ${U.btn('推送测试', 'App.toast(\'测试推送已发送至全部启用渠道（演示）\',\'ok\')')}
      </div>

      <div class="grid g5">
        ${DATA.CHANNELS.map(c => U.card(c.name, `
          <div style="display:flex;flex-direction:column;gap:10px">
            <div style="display:flex;align-items:center;gap:8px">
              <div style="width:32px;height:32px;border-radius:8px;background:var(--accent-soft);color:var(--accent);display:flex;align-items:center;justify-content:center">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${icons[c.name]}</svg>
              </div>
              <span style="margin-left:auto">${U.sw(c.on)}</span>
            </div>
            <div style="font-size:11.5px;color:var(--muted)">${c.provider}</div>
            <div style="display:flex;justify-content:space-between;font-size:12px"><span style="color:var(--muted)">累计推送</span><b class="num">${c.sent}</b></div>
            <div style="display:flex;justify-content:space-between;font-size:12px"><span style="color:var(--muted)">到达率</span><b class="num" style="color:var(--ok)">${c.rate}%</b></div>
            <div style="display:flex;justify-content:space-between;font-size:12px"><span style="color:var(--muted)">送达耗时</span><b class="num">${c.delay}</b></div>
            <div>${U.btnXs('发送测试')}</div>
          </div>`)).join('')}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('推送到达率 · 本月', '<div id="pushPie" class="chart" style="height:250px"></div>')}
        ${U.card('推送记录', U.table(
          ['时间', '级别', '告警内容', '渠道', '接收人', '结果'],
          [
            ['08:42', U.lvBadge('严重'), 'A2 温度 36.2°C 超限', '微信+短信+电话', '值班员/场长/技术员', U.badge('全部到达', 'ok')],
            ['08:15', U.lvBadge('严重'), 'B2 氨气 16.8ppm 超限', '微信+短信', '值班员/技术员', U.badge('全部到达', 'ok')],
            ['06:30', U.lvBadge('紧急'), 'D1 传感器离线', '全渠道+广播', '全员', U.badge('全部到达', 'ok')],
            ['07:56', U.lvBadge('一般'), 'A2 CO₂ 3240ppm 超限', '微信', '值班员', U.badge('已到达', 'ok')],
            ['12-10 23:41', U.lvBadge('提示'), 'B1 湿度 82% 超限', '微信', '值班员', U.badge('免打扰-次日送达', 'warn')]
          ], { h: 250 }))}
      </div>`;

      CH.pie('pushPie', { h: 246, data: [
        { name: '微信服务号', value: 2203, itemStyle: { color: C.ok } },
        { name: '短信', value: 1892, itemStyle: { color: C.accent } },
        { name: '邮件', value: 341, itemStyle: { color: C.info } },
        { name: '声光广播', value: 47, itemStyle: { color: C.warn } },
        { name: '电话语音', value: 56, itemStyle: { color: C.accent2 } }
      ], legend: 'right' });
    }
  };

  /* ---------------- 告警日志记录 ---------------- */
  VIEWS['alarm.log'] = {
    t: '告警日志记录', d: '告警全生命周期记录与检索追溯',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <select class="inp"><option>全部级别</option><option>紧急</option><option>严重</option><option>一般</option><option>提示</option></select>
        <select class="inp"><option>全部栏舍</option>${DATA.BARNS.map(b => `<option>${b.name}</option>`).join('')}</select>
        <select class="inp"><option>全部状态</option><option>未确认</option><option>已确认</option><option>已派单</option><option>已闭环</option></select>
        <input class="inp" value="最近 7 天" style="width:130px">
        <span class="sp"></span>
        ${U.btn('导出 Excel')}
        ${U.btn('告警规则', '', '')}
      </div>

      ${U.kpi({ label: '近 7 天告警', value: 198, unit: '条', color: 'warn', foot: `严重 12 · 紧急 2 · ${U.trend('down', '环比 -14%')}` })}
      ${U.kpi({ label: '平均确认时长', value: '4.2', unit: '分钟', color: 'ok', foot: 'SLA 内确认率 96%' })}
      ${U.kpi({ label: '平均闭环时长', value: '38', unit: '分钟', color: 'accent', foot: '严重告警闭环 32 分钟' })}
      ${U.kpi({ label: '待处理告警', value: 5, unit: '条', color: 'danger', foot: '含 2 条严重 · 1 条紧急' })}

      <div style="margin-top:14px">
        ${U.card('告警日志', U.table(
          ['时间', '栏舍', '参数', '触发值', '判定条件', '级别', '状态', { t: '关联工单' }, { t: '操作' }],
          DATA.ALARMS.map(a => {
            const wo = a.st === '已派单' ? 'WO-1211-06' : a.st === '已确认' ? 'WO-1211-05' : 'WO-1211-04';
            return [
              `<span class="num">${a.t}</span>`, a.barn, a.param, `<b class="num">${a.val}</b>`,
              `<span style="font-size:11.5px;color:var(--muted)">${a.th}</span>`, U.lvBadge(a.lv), U.ST.alarm[a.st],
              a.st === '已闭环' ? `<span class="link">WO-1210-07</span>` : `<span class="link">${wo}</span>`,
              `${U.btnXs('详情')}${a.st === '已闭环' ? '' : U.btnXs('确认')}`
            ];
          }), { h: 430 }) + U.pager(1, 14))}
      </div>`;
    }
  };

  /* ---------------- 预警工单创建 ---------------- */
  VIEWS['alarm.create'] = {
    t: '预警工单创建', d: '告警自动建单与人工手动建单入口',
    render(el) {
      el.innerHTML = `
      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('手动创建工单', `
          <div class="form-grid">
            <div class="form-item"><label>工单标题<b class="req">*</b></label><input class="inp full" placeholder="例：A2舍温度超限现场核查"></div>
            <div class="form-item"><label>关联告警（可选）</label><select class="inp full"><option>不关联</option>${DATA.ALARMS.slice(0, 4).map(a => `<option>${a.t} ${a.barn} ${a.param} ${a.val}</option>`).join('')}</select></div>
            <div class="form-item"><label>所属栏舍<b class="req">*</b></label><select class="inp full"><option>${DATA.BARNS.map(b => b.name).join('</option><option>')}</select></div>
            <div class="form-item"><label>工单级别<b class="req">*</b></label><select class="inp full"><option>提示</option><option>一般</option><option>严重</option><option>紧急</option></select></div>
            <div class="form-item"><label>指派给</label><select class="inp full"><option>自动分配（按值班表）</option><option>李工（技术员）</option><option>张伟（维修）</option><option>小陈（值班员）</option></select></div>
            <div class="form-item"><label>要求完成时间</label><input class="inp full" value="今天 18:00"></div>
          </div>
          <div class="form-item"><label>问题描述</label><textarea class="inp full" rows="4" placeholder="补充现场情况、初步判断、所需物料等……"></textarea></div>
          <div style="display:flex;gap:10px">
            ${U.btn('提交工单', 'App.toast(\'工单已创建并推送至被指派人（演示）\',\'ok\')', 'primary')}
            ${U.btn('存为草稿', 'App.toast(\'已存入草稿箱（演示）\')')}
          </div>
        `, { sub: '带 * 为必填' })}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('工单生命周期', `
            <div style="display:flex;align-items:center;gap:4px;flex-wrap:wrap;font-size:12px;margin:6px 0 14px">
              ${['创建', '分派', '接单处理', '提交验收', '验收闭环'].map((s, i) => `
                ${i > 0 ? '<span style="color:var(--rule2)">→</span>' : ''}
                <span style="padding:5px 12px;border-radius:99px;background:${i === 0 ? 'var(--accent-soft)' : 'var(--bg3)'};color:${i === 0 ? 'var(--accent)' : 'var(--muted)'};font-weight:${i === 0 ? 700 : 400}">${i + 1}. ${s}</span>`).join('')}
            </div>
            <div style="font-size:12.5px;line-height:1.9;color:var(--muted)">
              <p>· 严重/紧急告警触发后 <b style="color:var(--ink)">60 秒内</b>自动生成工单，按栏舍-类型匹配负责人</p>
              <p>· 值班员可手动建单，需选择栏舍与级别；紧急级别需填写处置预案</p>
              <p>· 工单全程留痕，验收通过后自动归档并计入统计</p>
            </div>`)}
          ${U.card('今日自动生成工单', `<div class="mini-list">
            ${DATA.ORDERS.todo.map(o => `<div class="mini-item">${U.lvBadge(o.lv)}<b style="font-weight:600">${o.title}</b><span class="mi-t">${o.t}</span></div>`).join('')}
            ${DATA.ORDERS.doing.slice(0, 1).map(o => `<div class="mini-item">${U.lvBadge(o.lv)}<b style="font-weight:600">${o.title}</b><span class="mi-t">${o.t}</span></div>`).join('')}
          </div>`)}
          ${U.card('本月建单统计', '<div id="createStat" style="height:180px"></div>')}
        </div>
      </div>`;

      CH.bar('createStat', { x: ['第1周', '第2周', '第3周', '第4周'], h: 176, legend: false, series: [
        { name: '自动建单', data: [18, 15, 21, 9], stack: 't', itemStyle: { color: C.accent } },
        { name: '手动建单', data: [6, 9, 7, 3], stack: 't', itemStyle: { color: C.warn } }
      ] });
    }
  };

  /* ---------------- 工单分派流转 ---------------- */
  VIEWS['order.flow'] = {
    t: '工单分派流转', d: '看板式工单流转：待分派 → 处理中 → 待验收 → 已闭环',
    render(el) {
      const cols = [
        { key: 'todo', name: '待分派', tip: '点击卡片进行分派' },
        { key: 'doing', name: '处理中', tip: '处理完成后提交验收' },
        { key: 'check', name: '待验收', tip: '场长/创建人验收' },
        { key: 'done', name: '已闭环', tip: '自动归档并统计' }
      ];
      const ops = {
        todo: U.btnXs('分派', "App.toast('已分派至 李工（技术员）（演示）','ok')", 'primary'),
        doing: U.btnXs('提交验收', "App.toast('已提交验收（演示）','ok')"),
        check: U.btnXs('验收通过', "App.toast('验收通过，工单闭环（演示）','ok')", 'primary') + U.btnXs('驳回', "App.toast('已驳回并退回处理人（演示）','warn')", 'danger'),
        done: ''
      };
      el.innerHTML = `
      <div class="toolbar">
        <span class="badge info">本月建单 47 · 闭环 41 · 闭环率 87.2%</span>
        <span class="sp"></span>
        <select class="inp"><option>全部级别</option><option>紧急</option><option>严重</option><option>一般</option><option>提示</option></select>
        ${U.btn('刷新看板')}
      </div>
      <div class="kanban">
        ${cols.map(c => `
          <div class="kb-col">
            <div class="kb-col-h">${c.name}<span class="n">${DATA.ORDERS[c.key].length}</span><span style="margin-left:auto;font-size:10.5px;color:var(--muted)">${c.tip}</span></div>
            ${DATA.ORDERS[c.key].map(o => `
              <div class="kb-card lv-${o.lv}" onclick="App.go('order.close')">
                <b>${o.title}</b>
                <div class="k-meta">
                  <span class="num" style="color:var(--accent)">${o.id}</span>
                  <span>${o.barn} 舍</span>
                  ${U.lvBadge(o.lv)}
                  ${o.who ? `<span>· ${o.who}</span>` : `<span>· 未指派</span>`}
                </div>
                <div class="k-meta"><span>${o.src}</span><span style="margin-left:auto">${o.t}</span></div>
                <div class="k-ops">${ops[c.key]}</div>
              </div>`).join('')}
          </div>`).join('')}
      </div>
      <div style="margin-top:14px">
        ${U.card('流转效率统计', '<div id="flowStat" style="height:240px"></div>', { sub: '各环节平均停留时长（分钟）' })}
      </div>`;

      CH.bar('flowStat', { x: ['分派响应', '接单响应', '现场处理', '等待验收'], h: 236, legend: false, series: [
        { name: '平均时长', data: [12, 8, 46, 15], itemStyle: { color: C.accent }, label: { show: true, position: 'top', color: C.muted, fontSize: 10 } }
      ] });
    }
  };

  /* ---------------- 工单闭环处置 ---------------- */
  VIEWS['order.close'] = {
    t: '工单闭环处置', d: '闭环归档、满意度评价与处置复盘',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '本月闭环工单', value: 41, unit: '单', color: 'ok', foot: `闭环率 87.2% · ${U.trend('up', '+4.1%')}` })}
      ${U.kpi({ label: '平均闭环时长', value: '38', unit: '分钟', color: 'accent', foot: 'SLA 达成率 93%' })}
      ${U.kpi({ label: '验收一次通过率', value: '95.1', unit: '%', color: 'ok', foot: '驳回 2 单 · 均当日重新闭环' })}
      ${U.kpi({ label: '处置满意度', value: '4.8', unit: '/5', color: 'warn', foot: '本月 36 条评价' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('已闭环工单归档', U.table(
          ['工单号', '标题', '级别', '处理人', '闭环时间', '处置时长', 'SLA', '满意度', { t: '复盘' }],
          DATA.ORDERS.done.map(o => [
            `<span class="num" style="color:var(--accent)">${o.id}</span>`, o.title, U.lvBadge(o.lv), o.who,
            `<span class="num" style="color:var(--muted)">${o.t}</span>`, `<span class="num">${o.dur}</span>`,
            U.badge('达成', 'ok'), U.stars(o.star), U.btnXs('查看')
          ]), { h: 300 }))}
        ${U.card('示例：WO-1210-05 处置复盘', `
          <div class="timeline" style="margin-top:4px">
            <div class="tl-item ok"><div class="tl-time">12-10 21:08</div><div class="tl-txt"><b>告警触发</b> · E1 舍温度 34.7°C 严重超限，自动生成工单并推送</div></div>
            <div class="tl-item"><div class="tl-time">12-10 21:11</div><div class="tl-txt"><b>接单响应</b> · 李工接单，2 分 54 秒（SLA 15 分钟内）</div></div>
            <div class="tl-item"><div class="tl-time">12-10 21:24</div><div class="tl-txt"><b>现场处置</b> · 开启备用风机 3 档 + 湿帘降温，联动策略同步执行</div></div>
            <div class="tl-item warn"><div class="tl-time">12-10 21:36</div><div class="tl-txt"><b>温度回落</b> · 31.2°C 恢复正常区间，持续观察</div></div>
            <div class="tl-item ok"><div class="tl-time">12-10 21:50</div><div class="tl-txt"><b>验收闭环</b> · 场长验收通过，总时长 42 分钟，满意度 5/5</div></div>
          </div>
          <div style="display:flex;gap:8px;margin-top:6px">${U.btnXs('导出复盘报告')}${U.btnXs('相似案例')}</div>
        `)}
      </div>

      ${U.card('闭环时效趋势 · 近 7 日', '<div id="closeTrend" style="height:240px"></div>', { sub: '平均闭环时长（分钟）与 SLA 达成率（%）' })}
      </div>`;

      CH.line('closeTrend', { x: DATA.week, h: 236, series: [
        { name: '平均闭环时长', data: [45, 41, 39, 42, 36, 34, 38], areaOpacity: .08 },
        { name: 'SLA 达成率 %', data: [88, 90, 92, 91, 94, 95, 93], areaOpacity: .08 }
      ] });
    }
  };
})();
