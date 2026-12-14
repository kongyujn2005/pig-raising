/* ============ ECharts 助手 + UI 组件助手 ============ */
window.CH = (() => {
  const css = getComputedStyle(document.documentElement);
  const V = n => css.getPropertyValue(n).trim();
  const C = {
    accent: V('--accent'), accent2: V('--accent2'), ok: V('--ok'), warn: V('--warn'),
    danger: V('--danger'), info: V('--info'), ink: V('--ink'), muted: V('--muted'),
    rule: V('--rule'), rule2: V('--rule2'), bg2: V('--bg2'), bg3: V('--bg3'),
    severe: '#ff8a4d'
  };
  const PALETTE = [C.accent, C.ok, C.warn, C.info, C.accent2, C.danger, C.severe, C.muted];
  const FONT = "'PingFang SC','Microsoft YaHei',sans-serif";
  const registry = new Map();
  let uid = 0;

  function axis(extra) {
    return Object.assign({
      axisLine: { lineStyle: { color: C.rule2 } },
      axisLabel: { color: C.muted, fontSize: 10.5, fontFamily: FONT },
      axisTick: { show: false },
      splitLine: { lineStyle: { color: C.rule, type: 'dashed' } }
    }, extra || {});
  }

  function tip(extra) {
    return Object.assign({
      trigger: 'axis',
      appendToBody: true,
      backgroundColor: C.bg3,
      borderColor: C.rule2,
      textStyle: { color: C.ink, fontSize: 12, fontFamily: FONT },
      axisPointer: { lineStyle: { color: C.rule2 } }
    }, extra || {});
  }

  function base(el, option, h) {
    if (typeof el === 'string') el = document.getElementById(el);
    if (!el) return null;
    if (h) el.style.height = h + 'px';
    el.style.width = '100%';
    const chart = echarts.init(el, null, { renderer: 'svg' });
    option.color = option.color || PALETTE;
    option.textStyle = Object.assign({ fontFamily: FONT }, option.textStyle || {});
    chart.setOption(option);
    registry.set(++uid, chart);
    return chart;
  }

  // 折线 / 多序列折线
  function line(el, { x, series, h = 280, area = true, smooth = true, stack = null, legend = true, dl = 4 }) {
    return base(el, {
      tooltip: tip(),
      legend: legend ? { textStyle: { color: C.muted, fontSize: 11 }, itemWidth: 14, itemHeight: 8, top: 0, icon: 'roundRect' } : undefined,
      grid: { left: 8, right: 14, top: legend ? 34 : 20, bottom: 4, containLabel: true },
      xAxis: axis({ type: 'category', data: x, boundaryGap: false }),
      yAxis: axis({ type: 'value' }),
      series: series.map(s => ({
        type: 'line', smooth, symbol: 'circle', symbolSize: 5, showSymbol: false,
        stack: stack || undefined,
        areaStyle: area ? { opacity: s.areaOpacity != null ? s.areaOpacity : 0.12 } : undefined,
        lineStyle: { width: 2 },
        emphasis: { focus: 'series' },
        ...s
      })),
      dataZoom: x.length > 48 && dl ? [{ type: 'inside' }] : undefined
    }, h);
  }

  // 柱状
  function bar(el, { x, series, h = 280, stack = false, vertical = false, legend = true }) {
    return base(el, {
      tooltip: tip(),
      legend: legend ? { textStyle: { color: C.muted, fontSize: 11 }, itemWidth: 14, itemHeight: 8, top: 0, icon: 'roundRect' } : undefined,
      grid: { left: 8, right: 14, top: legend ? 34 : 20, bottom: 4, containLabel: true },
      xAxis: axis({ type: vertical ? 'value' : 'category', data: vertical ? undefined : x, axisLabel: { color: C.muted, fontSize: 10.5 } }),
      yAxis: axis({ type: vertical ? 'category' : 'value', data: vertical ? x : undefined }),
      series: series.map(s => ({
        type: 'bar', stack: stack ? 'total' : undefined,
        barMaxWidth: 18, itemStyle: { borderRadius: stack ? 0 : [4, 4, 0, 0] },
        ...s
      }))
    }, h);
  }

  // 饼 / 环形
  function pie(el, { data, h = 260, ring = true, center = ['50%', '52%'], legend = 'right', label }) {
    const legRight = legend === 'right';
    return base(el, {
      tooltip: { trigger: 'item', appendToBody: true, backgroundColor: C.bg3, borderColor: C.rule2, textStyle: { color: C.ink, fontSize: 12 } },
      legend: legend ? {
        orient: legRight ? 'vertical' : 'horizontal', right: legRight ? 6 : 'center', top: legRight ? 'middle' : 'bottom',
        textStyle: { color: C.muted, fontSize: 11 }, itemWidth: 10, itemHeight: 10, icon: 'circle'
      } : undefined,
      series: [{
        type: 'pie', radius: ring ? ['48%', '72%'] : '72%', center,
        avoidLabelOverlap: true, itemStyle: { borderColor: C.bg2, borderWidth: 2 },
        label: label === false ? { show: false } : { color: C.muted, fontSize: 11, formatter: '{b} {c}' },
        labelLine: { lineStyle: { color: C.rule2 } },
        emphasis: { scaleSize: 4 },
        data
      }]
    }, h);
  }

  // 仪表盘
  function gauge(el, { val, min = 0, max = 100, unit = '', name = '', h = 190, band = null, color = null, dec = 1 }) {
    const zone = band || [[0.55, C.ok], [0.8, C.warn], [1, C.danger]];
    return base(el, {
      series: [{
        type: 'gauge', min, max, startAngle: 210, endAngle: -30,
        radius: '92%', center: ['50%', '62%'],
        progress: { show: true, width: 9, roundCap: true, itemStyle: { color: color || C.accent } },
        axisLine: { lineStyle: { width: 9, color: color ? [[1, C.rule]] : zone } },
        pointer: { show: false },
        axisTick: { show: false }, splitLine: { show: false },
        axisLabel: { show: false },
        anchor: { show: false },
        title: { show: true, offsetCenter: [0, '38%'], color: C.muted, fontSize: 11 },
        detail: {
          valueAnimation: false, offsetCenter: [0, '5%'],
          color: C.ink, fontSize: 22, fontWeight: 700, fontFamily: 'Consolas,Cascadia Code,monospace',
          formatter: v => v.toFixed(dec) + (unit ? '\n' : '')
        },
        data: [{ value: val, name }]
      }]
    }, h);
  }

  // 雷达
  function radar(el, { ind, series, h = 280 }) {
    return base(el, {
      tooltip: tip({ trigger: 'item' }),
      legend: { textStyle: { color: C.muted, fontSize: 11 }, top: 0, itemWidth: 12, itemHeight: 8, icon: 'roundRect' },
      radar: {
        indicator: ind, radius: '62%', center: ['50%', '56%'],
        axisName: { color: C.muted, fontSize: 11 },
        splitArea: { areaStyle: { color: ['transparent'] } },
        splitLine: { lineStyle: { color: C.rule } },
        axisLine: { lineStyle: { color: C.rule2 } }
      },
      series: [{ type: 'radar', areaStyle: { opacity: 0.15 }, lineStyle: { width: 2 }, symbolSize: 4, data: series }]
    }, h);
  }

  // 散点
  function scatter(el, { data, x, y, h = 280, mark = null }) {
    return base(el, {
      tooltip: tip(),
      grid: { left: 8, right: 20, top: 24, bottom: 8, containLabel: true },
      xAxis: axis({ type: 'value', name: x, nameTextStyle: { color: C.muted, fontSize: 10 } }),
      yAxis: axis({ type: 'value', name: y, nameTextStyle: { color: C.muted, fontSize: 10 } }),
      series: [{
        type: 'scatter', symbolSize: 11, data,
        itemStyle: { opacity: 0.85 },
        markLine: mark ? { silent: true, symbol: 'none', lineStyle: { color: C.warn, type: 'dashed' }, data: mark, label: { color: C.warn, fontSize: 10 } } : undefined
      }]
    }, h);
  }

  function disposeAll() { registry.forEach(c => { try { c.dispose(); } catch (e) { } }); registry.clear(); }
  window.addEventListener('resize', () => registry.forEach(c => { try { c.resize(); } catch (e) { } }));

  return { C, PALETTE, base, line, bar, pie, gauge, radar, scatter, disposeAll };
})();

/* ============ UI 组件助手 ============ */
window.UI = (() => {
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
  const demo = "App.demo()";

  const badge = (t, c = 'plain') => `<span class="badge ${c}">${esc(t)}</span>`;
  const btn = (t, fn = demo, cls = '') => `<button class="btn ${cls}" onclick="${fn}">${t}</button>`;
  const btnSm = (t, fn = demo, cls = '') => `<button class="btn sm ${cls}" onclick="${fn}">${t}</button>`;
  const btnXs = (t, fn = demo, cls = '') => `<button class="btn xs ${cls}" onclick="${fn}">${t}</button>`;

  const kpi = o => `
    <div class="kpi ${o.color ? 'c-' + o.color : ''}">
      ${o.icon ? `<div class="k-ico">${o.icon}</div>` : ''}
      <div class="k-label">${o.label}</div>
      <div class="k-val">${o.value}${o.unit ? `<small>${o.unit}</small>` : ''}</div>
      <div class="k-foot">${o.foot || ''}</div>
    </div>`;

  const trend = (dir, txt) => `<span class="trend ${dir}">${dir === 'up' ? '▲' : dir === 'down' ? '▼' : '◆'} ${txt}</span>`;

  const card = (title, body, o = {}) => `
    <div class="card">
      <div class="card-h">
        <h3>${title}</h3>
        ${o.sub ? `<span class="h-sub">${o.sub}</span>` : ''}
        <span class="h-sp"></span>
        ${o.right || ''}
      </div>
      ${body}
    </div>`;

  // cols: [{t,w}] 或 ['列名',...]；rows: 二维数组
  function table(cols, rows, o = {}) {
    const th = cols.map(c => typeof c === 'string' ? `<th>${c}</th>` : `<th style="${c.w ? 'width:' + c.w + ';' : ''}">${c.t}</th>`).join('');
    const trs = rows.map((r, i) => `<tr class="${o.clickable ? 'clickable' : ''} ${i === rows.length - 1 ? 'last' : ''}" ${o.click ? `onclick="${o.click}"` : ''}>${r.map(td => `<td>${td}</td>`).join('')}</tr>`).join('');
    return `<div class="table-wrap"${o.h ? ` style="max-height:${o.h}px"` : ''}><table class="tb"><thead><tr>${th}</tr></thead><tbody>${trs}</tbody></table></div>`;
  }

  const pager = (cur, total) => {
    let h = `<div class="pager"><span>共 ${total} 条 · 每页 10 条</span><span style="width:8px"></span>`;
    const pg = i => `<button class="pg ${i === cur ? 'on' : ''}" onclick="App.demo()">${i}</button>`;
    h += `<button class="pg" onclick="App.demo()">‹</button>`;
    for (let i = 1; i <= total; i++) if (i <= 3 || i === total) h += pg(i);
    if (total > 4) h += `<span>…</span>`;
    h += `<button class="pg" onclick="App.demo()">›</button></div>`;
    return h;
  };

  const sw = on => `<span class="switch ${on ? 'on' : ''}" onclick="App.demo()"></span>`;
  const swLg = on => `<span class="switch lg ${on ? 'on' : ''}" onclick="App.demo()"></span>`;
  const progress = (v, cls = '', thin = false) => `<div class="progress-row"><div class="progress ${cls} ${thin ? 'thin' : ''}"><i style="width:${v}%"></i></div><span>${v}%</span></div>`;
  const stars = n => `<span class="stars">${[1, 2, 3, 4, 5].map(i => `<svg onclick="App.demo()" width="14" height="14" viewBox="0 0 24 24" fill="${i <= n ? 'var(--warn)' : 'none'}" stroke="${i <= n ? 'var(--warn)' : 'var(--rule2)'}" stroke-width="2"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01z"/></svg>`).join('')}</span>`;
  const sig = n => `<span class="sig s${n}"><i></i><i></i><i></i><i></i></span>`;
  const empty = t => `<div class="empty"><svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="11" cy="11" r="7"/><path d="m21 21-4-4"/></svg>${t}</div>`;
  const chip = (t, on, extra = '') => `<span class="chip ${on ? 'on' : ''}" ${extra} onclick="App.demo()">${t}</span>`;

  // 状态徽标映射
  const ST = {
    dev: { on: badge('运行', 'ok'), off: badge('停机', 'plain'), fault: badge('故障', 'danger') },
    alarm: { '未确认': badge('未确认', 'danger'), '已确认': badge('已确认', 'warn'), '已派单': badge('已派单', 'accent'), '已闭环': badge('已闭环', 'ok') },
    order: { '待分派': badge('待分派', 'danger'), '处理中': badge('处理中', 'warn'), '待验收': badge('待验收', 'info'), '已闭环': badge('已闭环', 'ok') },
    online: { on: badge('在线', 'ok'), off: badge('离线', 'plain'), warn: badge('信号弱', 'warn') }
  };
  const lvBadge = lv => badge(lv, lv === '紧急' ? 'danger' : lv === '严重' ? 'danger' : lv === '一般' ? 'warn' : 'info');

  return { esc, demo, badge, btn, btnSm, btnXs, kpi, trend, card, table, pager, sw, swLg, progress, stars, sig, empty, chip, ST, lvBadge };
})();
