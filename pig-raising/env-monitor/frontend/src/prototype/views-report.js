/* ============ 视图：数据统计与报表分析子系统 ============ */
(() => {
  const { C } = CH, U = UI;

  /* ---------------- 数据查询导出 ---------------- */
  VIEWS['report.query'] = {
    t: '数据查询导出', d: '多维数据检索与标准格式导出',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <select class="inp"><option>环境监测数据</option><option>告警记录</option><option>设备运行数据</option><option>饲喂记录</option></select>
        <select class="inp"><option>A1 育肥舍</option><option>全部栏舍</option></select>
        <select class="inp"><option>温度</option><option>湿度</option><option>氨气</option><option>全部参数</option></select>
        <input class="inp" value="2026-12-11 00:00 ~ 08:00" style="width:200px">
        <select class="inp"><option>原始粒度</option><option>分钟聚合</option><option>小时聚合</option></select>
        ${U.btn('查询', 'App.toast(\'查询完成：命中 2,880 条（演示）\',\'ok\')', 'primary')}
        ${U.btn('重置')}
        <span class="sp"></span>
        ${U.btn('导出 CSV', 'App.toast(\'CSV 导出已开始下载（演示）\',\'ok\')')}
        ${U.btn('导出 Excel', 'App.toast(\'Excel 导出（演示）\',\'ok\')')}
      </div>

      ${U.kpi({ label: '查询命中', value: '2,880', unit: '条', color: 'accent', foot: '查询耗时 0.24 秒' })}
      ${U.kpi({ label: '均值 / 峰值', value: '26.8 / 34.1', unit: '°C', color: 'ok', foot: '温度 · 08:42 达峰' })}
      ${U.kpi({ label: '超标时段', value: 3, unit: '段', color: 'warn', foot: '累计 26 分钟' })}
      ${U.kpi({ label: '本月导出', value: 18, unit: '次', color: 'accent', foot: 'CSV 12 · Excel 6' })}

      <div class="grid g2" style="margin-top:14px;grid-template-columns:3fr 2fr">
        ${U.card('查询结果（前 10 条 / 共 2,880 条）', U.table(
          ['时间', '栏舍', '温度', '湿度', '氨气', 'CO₂', '状态'],
          DATA.QUERY_ROWS.slice(0, 10).map(r => [
            `<span class="num">${r.t}</span>`, r.barn, `<span class="num">${r.temp}</span>`, `<span class="num">${r.hum}</span>`,
            `<span class="num">${r.nh3}</span>`, `<span class="num">${r.co2}</span>`,
            r.ok === '超标' ? U.badge('超标', 'danger') : U.badge('正常', 'ok')
          ]), { h: 320 }) + U.pager(1, 288))}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('结果预览', '<div id="qChart" style="height:240px"></div>')}
          ${U.card('最近查询历史', `<div style="display:flex;flex-direction:column;gap:7px;font-size:12.5px">
            ${[['A1 · 温湿度 · 今日', '0.2s'], ['A2 · 氨气 · 近7天', '0.3s'], ['全部栏舍 · CO₂ · 昨天', '0.4s'], ['C1 · 全参数 · 12-09', '0.3s']].map(([q, t]) =>
      `<div class="mini-item"><span style="flex:1">${q}</span><span class="mi-t">${t}</span></div>`).join('')}
          </div>`)}
        </div>
      </div>`;

      CH.line('qChart', { x: DATA.HISTORY_Q.x, h: 236, series: [
        { name: '温度 °C', data: DATA.HISTORY_Q.a, areaOpacity: .1 }
      ] });
    }
  };

  /* ---------------- 统计分析报表 ---------------- */
  VIEWS['report.center'] = {
    t: '统计分析报表', d: '周期性报表自动生成、在线预览与下载',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12.5px;color:var(--muted)">6 类周期报表 · 自动生成后推送至值班群与邮箱</span>
        <span class="sp"></span>
        ${U.btn('全部下载')}
      </div>

      <div class="grid g3">
        ${DATA.REPORTS.map(r => U.card(r.name, `
          <div style="display:flex;flex-direction:column;gap:9px">
            <span style="font-size:12.3px;color:var(--muted);min-height:34px">${r.desc}</span>
            <div style="display:flex;justify-content:space-between;font-size:11.5px;color:var(--muted)">
              <span>${r.period}</span><span class="num">${r.size}</span>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;font-size:12px">
              <span style="color:var(--muted)">最近：${r.last}</span>${U.badge('已生成', 'ok')}
            </div>
            <div style="display:flex;gap:8px">
              ${U.btnXs('预览', 'App.toast(\'报表在线预览（演示）\',\'ok\')', 'primary')}
              ${U.btnXs('下载')}
              ${U.btnXs('立即生成', 'App.toast(\'报表生成任务已提交（演示）\',\'ok\')')}
            </div>
          </div>`)).join('')}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('报表生成记录', U.table(
          ['报表名称', '统计周期', '生成时间', '生成方式', '大小', { t: '操作' }],
          [
            ['环境监测日报', '12-10', '12-11 07:30', U.badge('自动', 'accent'), '408 KB', U.btnXs('下载')],
            ['告警处置周报', '12-02 ~ 12-08', '12-08 08:10', U.badge('自动', 'accent'), '686 KB', U.btnXs('下载')],
            ['环境监测周报', '12-02 ~ 12-08', '12-08 08:00', U.badge('自动', 'accent'), '1.2 MB', U.btnXs('下载')],
            ['能耗分析月报', '2026-11', '12-01 08:00', U.badge('自动', 'accent'), '2.1 MB', U.btnXs('下载')],
            ['生产业务月报', '2026-11', '12-01 08:20', U.badge('自动', 'accent'), '1.8 MB', U.btnXs('下载')],
            ['环境监测日报', '12-09', '12-10 07:30', U.badge('自动', 'accent'), '402 KB', U.btnXs('下载')]
          ], { h: 260 }))}
        ${U.card('日报指标快照 · 12-10', `
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
            ${[['平均温度', '27.1°C', 'ok'], ['平均湿度', '63%', 'ok'], ['氨气峰值', '17.2ppm', 'warn'], ['CO₂ 峰值', '3240ppm', 'warn'], ['环境达标率', '93.6%', 'ok'], ['告警总数', '32 条', 'accent']].map(([n, v, c]) =>
      `<div class="b-env-cell ${c === 'ok' ? 'g' : c === 'warn' ? 'w' : ''}" style="padding:12px 14px"><span>${n}</span><b style="font-size:17px">${v}</b></div>`).join('')}
          </div>
          <div style="display:flex;gap:8px;margin-top:12px">${U.btnXs('查看完整日报')}</div>
        `)}
      </div>`;
    }
  };

  /* ---------------- 能耗统计 ---------------- */
  VIEWS['report.energy'] = {
    t: '能耗统计', d: '水电气能耗统计、费用估算与节能分析',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <div class="tabs" style="margin-bottom:0;border:none">
          <span class="tab on" onclick="App.demo()">用电</span>
          <span class="tab" onclick="App.demo()">用水</span>
          <span class="tab" onclick="App.demo()">燃气</span>
        </div>
        <span class="sp"></span>
        <select class="inp"><option>近 24 小时</option><option>近 7 天</option><option>本月</option></select>
        ${U.btn('导出能耗报表')}
      </div>

      ${U.kpi({ label: '今日用电', value: '486', unit: 'kWh', color: 'accent', foot: `${U.trend('up', '+3.2%')} · 高温通风增加` })}
      ${U.kpi({ label: '今日用水', value: '18.4', unit: 'm³', color: 'info', foot: `${U.trend('flat', '环比持平')}` })}
      ${U.kpi({ label: '今日电费', value: '349.9', unit: '元', color: 'warn', foot: '电价 0.72 元/kWh · 峰谷优化中' })}
      ${U.kpi({ label: '万头能耗成本', value: '122.1', unit: '元/日', color: 'ok', foot: `${U.trend('down', '-4.6%')} · 联动调控贡献` })}

      <div class="grid g2" style="margin-top:14px">
        ${U.card('24 小时用电负荷', '<div id="enLine" style="height:270px"></div>', { sub: 'kWh/h · 峰谷时段标注' })}
        ${U.card('分栏舍用电对比 · 本月', '<div id="enBar" style="height:270px"></div>', { sub: 'kWh · 育肥舍通风负荷为主' })}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('费用构成估算', `
          <div style="display:flex;flex-direction:column;gap:12px">
            ${[['通风降温（风机）', 286, 58.4, 'accent'], ['照明', 42, 8.6, 'ok'], ['料线与水泵', 88, 18.0, 'info'], ['热风炉（燃气折算）', 74, 15.1, 'warn']].map(([n, v, p, c]) => `
              <div>
                <div style="display:flex;justify-content:space-between;font-size:12.5px;margin-bottom:5px"><span>${n}</span><span class="num">${v} kWh · ${p}%</span></div>
                ${U.progress(p, c)}
              </div>`).join('')}
            <div style="border-top:1px dashed var(--rule);padding-top:10px;display:flex;justify-content:space-between;font-size:13px">
              <span>今日合计</span><b class="num" style="font-size:16px">490 kWh · 352.8 元</b>
            </div>
          </div>`)}
        ${U.card('节能建议', `<div class="mini-list">
          ${[['优化峰谷用电', '风机预冷提前至谷电时段（22:00-06:00），预计月省 380 元', 'accent'],
      ['风机变频改造', 'A2/A3 舍风机加装变频器，预计节能 18%', 'ok'],
      ['湿帘联动优化', '将湿帘开启阈值与温度曲线绑定，减少无效开启', 'info']].map(([t, d, c]) =>
      `<div class="mini-item"><span class="mi-dot" style="background:var(--${c === 'accent' ? 'accent' : c})"></span>
            <div style="flex:1"><b style="font-weight:600">${t}</b><div style="font-size:11.5px;color:var(--muted)">${d}</div></div>${U.btnXs('采纳')}</div>`).join('')}
        </div>`)}
      </div>`;

      CH.line('enLine', { x: DATA.hours, h: 266, series: [
        { name: '用电负荷', data: DATA.ENERGY.e24, areaOpacity: .12, markLine: { silent: true, symbol: 'none', data: [
      { xAxis: '08:00', lineStyle: { color: C.warn, type: 'dashed' }, label: { formatter: '峰时', color: C.warn, fontSize: 10 } },
      { xAxis: '22:00', lineStyle: { color: C.ok, type: 'dashed' }, label: { formatter: '谷时', color: C.ok, fontSize: 10 } }
    ] } }
      ] });
      CH.bar('enBar', { x: ['A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'D1', 'E1'], h: 266, legend: false, series: [
        { name: '用电量', data: DATA.ENERGY.barnE, itemStyle: { color: C.accent, borderRadius: [4, 4, 0, 0] } }
      ] });
    }
  };

  /* ---------------- 环境趋势分析 ---------------- */
  VIEWS['report.trend'] = {
    t: '环境趋势分析', d: '长周期环境参数趋势、统计与相关性洞察',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12px;color:var(--muted)">参数：</span>
        ${U.chip('温度', true)}${U.chip('湿度', true)}${U.chip('氨气')}${U.chip('CO₂')}
        <span style="width:10px"></span>
        <span style="font-size:12px;color:var(--muted)">范围：</span>
        ${U.chip('近 30 天', true)}${U.chip('近 7 天')}${U.chip('近 24 小时')}
        <span class="sp"></span>
        <select class="inp"><option>全部栏舍均值</option><option>A1 育肥舍</option><option>B1 保育舍</option></select>
        ${U.btn('导出分析')}
      </div>

      ${U.kpi({ label: '温度趋势', value: '+1.2°C', color: 'warn', foot: '30 日线性回归斜率 · 缓慢上行' })}
      ${U.kpi({ label: '湿度趋势', value: '-2.4%', color: 'ok', foot: '30 日环比 · 秋冬干燥' })}
      ${U.kpi({ label: '氨气趋势', value: '+0.6ppm', color: 'warn', foot: '与存栏密度正相关 r=0.71' })}
      ${U.kpi({ label: '超标天数', value: 4, unit: '天', color: 'danger', foot: '温度超限 3 天 · 氨气 1 天' })}

      <div style="margin-top:14px">
        ${U.card('环境参数趋势 · 近 30 天', '<div id="trendLine" style="height:300px"></div>', { sub: '全场加权均值 · 阴影带为 ±1σ 波动区间' })}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('趋势统计表', U.table(
          ['参数', '均值', '最大值', '最小值', '标准差', '超标次数', '环比'],
          [
            ['温度 °C', '27.2', '36.2', '17.8', '2.8', '9', U.trend('up', '+1.2')],
            ['湿度 %', '62.8', '84', '51', '6.1', '5', U.trend('down', '-2.4')],
            ['氨气 ppm', '9.4', '17.2', '4.2', '2.3', '3', U.trend('up', '+0.6')],
            ['CO₂ ppm', '1980', '3240', '1210', '340', '7', U.trend('up', '+120')],
            ['PM2.5 μg/m³', '41', '96', '18', '12', '4', U.trend('down', '-6')]
          ]))}
        ${U.card('智能洞察（演示）', `
          <div style="font-size:12.8px;line-height:2;color:var(--muted)">
            <p>· <b style="color:var(--ink)">温度 × 氨气</b> 呈显著正相关（r=0.68）：高温时段通风不足时氨气同步升高，建议高温日预先提升基础通风量</p>
            <p>· <b style="color:var(--ink)">每日 13:00-15:00</b> 为温度超标高发时段，占全部超限时长 62%，可配置「午后预通风」策略</p>
            <p>· A2 舍温控表现弱于同型栏舍（残差 +1.8°C），建议检修卷帘密封与风机皮带</p>
          </div>
          <div style="display:flex;gap:8px">${U.btnXs('生成优化建议')}</div>
        `)}
      </div>`;

      CH.line('trendLine', { x: DATA.TREND30.x, h: 296, series: [
        { name: '温度 °C', data: DATA.TREND30.temp, areaOpacity: .1 },
        { name: '湿度 %', data: DATA.TREND30.hum, areaOpacity: .08 },
        { name: '氨气 ppm', data: DATA.TREND30.nh3.map(v => v * 3), areaOpacity: .06 }
      ] });
    }
  };

  /* ---------------- 告警统计分析 ---------------- */
  VIEWS['report.alarmstat'] = {
    t: '告警统计分析', d: '告警多维统计、响应时效与高发点位分析',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '本月告警总数', value: 198, unit: '条', color: 'warn', foot: `${U.trend('down', '环比 -14%')} · 治理见效` })}
      ${U.kpi({ label: '严重+紧急占比', value: '7.1', unit: '%', color: 'danger', foot: '14 条 · 全部闭环' })}
      ${U.kpi({ label: '平均响应时长', value: '4.2', unit: '分钟', color: 'ok', foot: 'SLA 达成率 96%' })}
      ${U.kpi({ label: '误报率', value: '2.8', unit: '%', color: 'ok', foot: `${U.trend('down', '-1.2%')} · 规则优化` })}

      <div class="grid g2" style="margin-top:14px;grid-template-columns:2fr 3fr">
        ${U.card('告警级别构成 · 本月', '<div id="asPie" style="height:266px"></div>')}
        ${U.card('近 7 日告警趋势', '<div id="asBar" style="height:266px"></div>', { sub: '按级别堆叠' })}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('告警类型分布', '<div id="asType" style="height:250px"></div>')}
        ${U.card('告警高发栏舍 TOP5', U.table(
          ['栏舍', '告警数', '其中严重', '闭环率', '主要诱因', { t: '建议' }],
          DATA.ALARM_TOP.map(t => [
            `<b>${t.barn}</b>`, `<span class="num">${t.n}</span>`, `<span style="color:${t.lv.includes('严重') ? 'var(--danger)' : 'var(--muted)'}">${t.lv}</span>`,
            `<span class="num" style="color:var(--ok)">${t.rate}</span>`,
            ['通风量不足', '密度偏高', '设备老化', '湿度控制', '常规'][DATA.ALARM_TOP.indexOf(t)],
            U.btnXs('查看')
          ]), { h: 250 }))}
      </div>

      ${U.card('响应时效分布', '<div id="asResp" style="height:240px"></div>', { sub: '从告警触发到人工确认的时长分布（分钟）' })}
      </div>`;

      CH.pie('asPie', { h: 262, data: [
        { name: '提示', value: 126, itemStyle: { color: C.info } },
        { name: '一般', value: 58, itemStyle: { color: C.warn } },
        { name: '严重', value: 12, itemStyle: { color: C.severe } },
        { name: '紧急', value: 2, itemStyle: { color: C.danger } }
      ], legend: 'right' });
      CH.bar('asBar', { x: DATA.ALARM_WEEK.x, h: 262, stack: true, series: DATA.ALARM_WEEK.series.map((s, i) => ({ name: s.name, data: s.data, itemStyle: { color: [C.info, C.warn, C.severe, C.danger][i] } })) });
      CH.pie('asType', { h: 246, data: [
        { name: '温度超限', value: 68, itemStyle: { color: C.accent } },
        { name: '氨气超限', value: 41, itemStyle: { color: C.warn } },
        { name: 'CO₂ 超限', value: 35, itemStyle: { color: C.info } },
        { name: '湿度超限', value: 28, itemStyle: { color: C.ok } },
        { name: '设备/通信', value: 18, itemStyle: { color: C.danger } },
        { name: '其他', value: 8, itemStyle: { color: C.muted } }
      ], legend: 'right' });
      CH.bar('asResp', { x: ['≤2min', '2~5min', '5~15min', '15~30min', '>30min'], h: 236, legend: false, series: [
        { name: '告警条数', data: [86, 74, 24, 9, 5], itemStyle: { color: C.accent, borderRadius: [4, 4, 0, 0] }, label: { show: true, position: 'top', color: C.muted, fontSize: 10 } }
      ] });
    }
  };
})();
