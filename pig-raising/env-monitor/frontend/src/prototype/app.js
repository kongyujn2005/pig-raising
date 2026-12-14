/* ============ 应用框架：登录 / 路由 / 导航 / 主题 ============ */
window.App = (() => {
  const U = UI;
  let current = 'dashboard';
  let clockTimer = null;

  /* ---------- 导航树 ---------- */
  const NAVDEF = [
    { key: 'dashboard', name: '综合驾驶舱', icon: 'home' },
    {
      name: '环境感知与数据采集', icon: 'thermometer', items: [
        { key: 'env.comm', name: '传感器通信对接' }, { key: 'env.collect', name: '环境数据采集' },
        { key: 'env.clean', name: '数据清洗过滤' }, { key: 'env.realtime', name: '实时数据展示' },
        { key: 'env.threshold', name: '阈值参数配置' }, { key: 'env.template', name: '阈值模板管理' },
        { key: 'env.history', name: '历史数据存储' }]
    },
    {
      name: '预警告警与工单处置', icon: 'bell', items: [
        { key: 'alarm.rules', name: '异常预警判定' }, { key: 'alarm.level', name: '告警等级划分' },
        { key: 'alarm.push', name: '多渠道告警推送' }, { key: 'alarm.log', name: '告警日志记录' },
        { key: 'alarm.create', name: '预警工单创建' }, { key: 'order.flow', name: '工单分派流转' },
        { key: 'order.close', name: '工单闭环处置' }]
    },
    {
      name: '设备监控与联动控制', icon: 'cpu', items: [
        { key: 'device.auto', name: '自动调控联动' }, { key: 'device.strategy', name: '联动策略配置' },
        { key: 'device.ledger', name: '设备台账管理' }, { key: 'device.online', name: '设备在线监测' },
        { key: 'device.remote', name: '设备远程控制' }, { key: 'device.fault', name: '设备故障告警' },
        { key: 'device.video', name: '视频监控联动' }]
    },
    {
      name: '养殖业务管理', icon: 'leaf', items: [
        { key: 'farm.barn', name: '养殖栏舍管理' }, { key: 'farm.zone', name: '栏舍分区管理' },
        { key: 'farm.animal', name: '畜禽档案管理' }, { key: 'farm.feed', name: '饲喂管理' },
        { key: 'farm.water', name: '饮水监测' }, { key: 'farm.health', name: '养殖健康分析' },
        { key: 'farm.disease', name: '疫病异常上报' }]
    },
    {
      name: '数据统计与报表分析', icon: 'chart', items: [
        { key: 'report.query', name: '数据查询导出' }, { key: 'report.center', name: '统计分析报表' },
        { key: 'report.energy', name: '能耗统计' }, { key: 'report.trend', name: '环境趋势分析' },
        { key: 'report.alarmstat', name: '告警统计分析' }]
    },
    {
      name: '系统基础支撑', icon: 'settings', items: [
        { key: 'sys.user', name: '人员权限管理' }, { key: 'sys.role', name: '角色定义管理' },
        { key: 'sys.audit', name: '操作日志审计' }, { key: 'sys.config', name: '系统基础配置' },
        { key: 'sys.backup', name: '系统备份与恢复' }]
    }
  ];

  const ICONS = {
    home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10h5v-6h4v6h5V10"/>',
    thermometer: '<path d="M14 14.76V5a2 2 0 0 0-4 0v9.76a4 4 0 1 0 4 0"/>',
    bell: '<path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
    cpu: '<rect x="4" y="4" width="16" height="16" rx="2"/><rect x="9" y="9" width="6" height="6"/><path d="M9 1v3M15 1v3M9 20v3M15 20v3M1 9h3M1 15h3M20 9h3M20 15h3"/>',
    leaf: '<path d="M11 20A7 7 0 0 1 4 13c0-6 6-9 16-9 0 10-4 14-9 16z"/><path d="M4 21c4-6 8-9 12-11"/>',
    chart: '<path d="M3 3v18h18"/><path d="M7 15v3M12 10v8M17 6v12"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M12 1v4M12 19v4M4.2 4.2l2.8 2.8M17 17l2.8 2.8M1 12h4M19 12h4M4.2 19.8l2.8-2.8M17 7l2.8-2.8"/>'
  };
  const icon = (n, s = 16) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICONS[n] || ''}</svg>`;
  const groupOf = key => NAVDEF.find(g => g.items && g.items.some(i => i.key === key));
  const itemOf = key => { const g = groupOf(key); return g ? g.items.find(i => i.key === key) : NAVDEF.find(n => n.key === key); };

  /* ---------- Toast ---------- */
  function toast(msg, type = '') {
    const wrap = document.getElementById('toastWrap');
    const t = document.createElement('div');
    t.className = 'toast ' + type;
    const ic = type === 'ok' ? '✓' : type === 'warn' ? '!' : type === 'danger' ? '✕' : 'ℹ';
    t.innerHTML = `<span style="flex:none;font-weight:800;color:var(--${type || 'accent'})">${ic}</span><div><b>提示</b><span>${UI.esc(msg)}</span></div>`;
    wrap.appendChild(t);
    setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 320); }, 2600);
    if (wrap.children.length > 4) wrap.firstChild.remove();
  }
  const demo = () => toast('演示环境：该按钮仅作界面展示，未接入实际业务', '');

  /* ---------- 侧边栏 ---------- */
  function renderSidebar() {
    const nav = document.getElementById('sbNav');
    let h = NAVDEF.map((g, gi) => {
      if (g.key) {
        return `<div class="sb-group open" data-g="${g.key}">
          <div class="sb-item ${gi === 0 ? 'on' : ''}" data-k="${g.key}" style="font-weight:600">${icon(g.icon, 15)}<span>${g.name}</span></div>
        </div>`;
      }
      return `<div class="sb-group open" data-g="g${gi}">
        <div class="sb-group-h" data-tg="g${gi}"><span class="g-ico">${icon(g.icon, 14)}</span><span>${g.name}</span>
          <svg class="g-arr" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m9 18 6-6-6-6"/></svg></div>
        <div class="sb-items">
          ${g.items.map(i => `<div class="sb-item" data-k="${i.key}"><span class="dot"></span><span>${i.name}</span></div>`).join('')}
        </div>
      </div>`;
    }).join('');
    nav.innerHTML = h;

    nav.addEventListener('click', e => {
      const tg = e.target.closest('[data-tg]');
      if (tg) { tg.closest('.sb-group').classList.toggle('open'); return; }
      const it = e.target.closest('.sb-item[data-k]');
      if (it) { go(it.dataset.k); closeMobileNav(); }
    });
  }

  function setActive(key) {
    document.querySelectorAll('.sb-item[data-k]').forEach(n => {
      const on = n.dataset.k === key;
      n.classList.toggle('on', on);
      if (on) n.setAttribute('aria-current', 'page'); else n.removeAttribute('aria-current');
    });
    const grp = groupOf(key);
    if (grp) {
      const gi = NAVDEF.indexOf(grp);
      const el = document.querySelector(`.sb-group[data-g="g${gi}"]`);
      if (el) el.classList.add('open');
    }
    document.querySelectorAll('#sbNav .sb-group').forEach(g => {
      if (g.querySelector('.sb-item[data-k]:not(.sb-group-h)')) return;
    });
  }

  /* ---------- 路由 ---------- */
  function go(key) {
    if (!VIEWS[key]) key = 'dashboard';
    current = key;
    location.hash = '#/' + key;
    const v = VIEWS[key];
    const grp = groupOf(key);
    const crumb = document.getElementById('crumb');
    crumb.innerHTML = `
      <span onclick="App.go('dashboard')" style="cursor:pointer">首页</span>
      ${grp ? `<span class="sep">/</span><span>${grp.name}</span>` : ''}
      <span class="sep">/</span><b>${v.t}</b>
      <span style="color:var(--muted);font-size:12px;margin-left:6px">${v.d || ''}</span>
      <span class="sp"></span>
      <span class="live-chip"><i></i>数据在线</span>`;
    CH.disposeAll();
    const view = document.getElementById('view');
    view.scrollTop = 0;
    v.render(view);
    setActive(key);
    document.title = v.t + ' · 智慧养殖环境监控与预警系统';
    document.querySelectorAll('#sbNav .sb-item').forEach(() => { });
  }

  /* ---------- 主题 ---------- */
  function setTheme(t) {
    document.documentElement.dataset.theme = t;
    try { localStorage.setItem('sfm-theme', t); } catch (e) { }
    const btn = document.getElementById('themeBtn');
    btn.classList.toggle('on', t === 'light');
    go(current); // 重新渲染以刷新图表配色
    toast(t === 'light' ? '已切换至浅色主题' : '已切换至深色主题', 'ok');
  }

  /* ---------- 时钟 ---------- */
  function startClock() {
    const upd = () => {
      const d = new Date();
      const p = n => String(n).padStart(2, '0');
      document.getElementById('clockTime').textContent = `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
      const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
      document.getElementById('clockDate').textContent = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${wd}`;
    };
    upd();
    clockTimer = setInterval(upd, 1000);
  }

  /* ---------- 登录 ---------- */
  function login() {
    const u = document.getElementById('lgUser').value.trim();
    const p = document.getElementById('lgPass').value.trim();
    const err = document.getElementById('lgErr');
    if (!u || !p) { err.textContent = '请输入账号和密码'; return; }
    if (p.length < 6) { err.textContent = '密码错误（演示密码：123456）'; return; }
    err.textContent = '';
    const names = { admin: ['王强', '场长 · 管理员'], tech01: ['李工', '技术员'], duty02: ['小陈', '值班员'] };
    const meta = names[u] || ['王强', '场长 · 管理员'];
    document.getElementById('uName').textContent = meta[0];
    document.getElementById('uAvatar').textContent = meta[0][0];
    document.getElementById('uRole').textContent = meta[1];
    const btn = document.getElementById('lgBtn');
    btn.disabled = true; btn.textContent = '正在进入系统…';
    setTimeout(() => {
      document.getElementById('loginScreen').style.display = 'none';
      document.getElementById('appRoot').classList.add('on');
      startClock();
      go(location.hash.replace('#/', '') || 'dashboard');
      toast('欢迎回来，' + meta[0] + '（演示环境 · 数据为示例数据）', 'ok');
    }, 500);
  }
  const quickLogin = (acc, name) => {
    document.getElementById('lgUser').value = acc;
    document.getElementById('lgPass').value = '123456';
    login();
  };
  const logout = () => {
    clearInterval(clockTimer);
    document.getElementById('appRoot').classList.remove('on');
    document.getElementById('loginScreen').style.display = 'flex';
    const btn = document.getElementById('lgBtn');
    btn.disabled = false; btn.textContent = '登 录';
    location.hash = '';
    document.getElementById('userDrop').classList.remove('show');
    document.getElementById('bellDrop').classList.remove('show');
  };

  /* ---------- 下拉面板 ---------- */
  function toggleDrop(id, btnId) {
    const d = document.getElementById(id);
    const show = !d.classList.contains('show');
    document.querySelectorAll('.drop').forEach(x => x.classList.remove('show'));
    if (show) {
      if (id === 'bellDrop') renderBell();
      d.classList.add('show');
      document.getElementById(btnId).classList.add('on');
    }
  }
  function renderBell() {
    const list = document.getElementById('bellList');
    list.innerHTML = DATA.RECENT_ALARMS.map(a => `
      <div class="bell-item" onclick="App.go('alarm.log')">
        <span class="bi-dot" style="background:${a.lv === '严重' || a.lv === '紧急' ? 'var(--danger)' : a.lv === '一般' ? 'var(--warn)' : 'var(--info)'}"></span>
        <div style="flex:1"><b>${a.barn} 舍 · ${a.param} ${a.val}</b><span>${a.t} · ${a.lv}告警 · ${a.st}</span></div>
      </div>`).join('');
  }

  /* ---------- 移动端 ---------- */
  const closeMobileNav = () => {
    document.getElementById('sidebar').classList.remove('open');
    document.getElementById('sbMask').classList.remove('show');
  };

  /* ---------- 初始化 ---------- */
  function init() {
    // 主题恢复
    let saved = 'dark';
    try { saved = localStorage.getItem('sfm-theme') || 'dark'; } catch (e) { }
    document.documentElement.dataset.theme = saved;
    document.getElementById('themeBtn').classList.toggle('on', saved === 'light');

    renderSidebar();

    // 顶栏事件
    document.getElementById('themeBtn').onclick = () => setTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
    document.getElementById('fsBtn').onclick = () => {
      if (!document.fullscreenElement) { document.documentElement.requestFullscreen && document.documentElement.requestFullscreen(); }
      else document.exitFullscreen && document.exitFullscreen();
    };
    document.getElementById('bellBtn').onclick = () => toggleDrop('bellDrop', 'bellBtn');
    document.getElementById('userBtn').onclick = () => toggleDrop('userDrop', 'userBtn');
    document.getElementById('sidebarToggle').onclick = () => {
      const sb = document.getElementById('sidebar');
      if (window.innerWidth <= 1024) {
        sb.classList.toggle('open');
        document.getElementById('sbMask').classList.toggle('show', sb.classList.contains('open'));
      } else {
        const collapsed = sb.style.transform === 'translateX(-100%)';
        sb.style.transform = collapsed ? '' : 'translateX(-100%)';
        document.querySelector('.main').style.marginLeft = collapsed ? '' : '0';
      }
    };
    document.getElementById('sbMask').onclick = closeMobileNav;
    document.addEventListener('click', e => {
      if (!e.target.closest('.drop') && !e.target.closest('#bellBtn') && !e.target.closest('#userBtn')) {
        document.querySelectorAll('.drop').forEach(x => x.classList.remove('show'));
        document.querySelectorAll('.icon-btn.on').forEach(x => x.classList.remove('on'));
      }
    });

    // 用户菜单
    const ud = document.getElementById('userDrop');
    if (ud && !ud.innerHTML) {
      ud.innerHTML = `
        <div class="drop-head"><b>王强</b><span style="font-size:11px;color:var(--muted)">admin</span></div>
        <div class="u-item" onclick="App.demo()">👤 个人中心</div>
        <div class="u-item" onclick="App.demo()">🔑 修改密码</div>
        <div class="u-item" onclick="App.go('sys.audit')">📋 我的操作日志</div>
        <div class="u-item danger" onclick="App.logout()">⏻ 退出登录</div>`;
    }
    // 告警面板头部
    const bd = document.getElementById('bellDrop');
    if (bd && !bd.innerHTML) {
      bd.innerHTML = `<div class="drop-head"><b>最新告警</b><a onclick="App.go('alarm.log')">查看全部 →</a></div><div id="bellList"></div>`;
    }

    // 侧边栏统计
    document.getElementById('sbOnline').textContent = '94.7%';
    document.getElementById('sbOnlineBar').style.width = '94.7%';
    document.getElementById('sbEnv').textContent = '92.4%';
    document.getElementById('sbEnvBar').style.width = '92.4%';
    document.getElementById('sbAlarms').textContent = '14 条';
    document.getElementById('sbAlarmBar').style.width = '30%';

    // 告警徽标
    const badge = document.getElementById('bellBadge');
    badge.textContent = '5'; badge.classList.remove('zero');

    // 搜索
    const search = document.getElementById('navSearch');
    search.addEventListener('input', () => {
      const q = search.value.trim().toLowerCase();
      document.querySelectorAll('.sb-item[data-k]').forEach(n => {
        const name = n.textContent.trim().toLowerCase();
        n.style.display = !q || name.includes(q) ? '' : 'none';
      });
      document.querySelectorAll('#sbNav .sb-group').forEach(g => {
        const items = [...g.querySelectorAll('.sb-item[data-k]')];
        const visible = items.some(i => i.style.display !== 'none');
        g.style.display = visible ? '' : 'none';
        if (q) g.classList.add('open');
      });
    });
    document.addEventListener('keydown', e => {
      if (e.key === '/' && document.activeElement.tagName !== 'INPUT' && document.activeElement.tagName !== 'TEXTAREA') {
        e.preventDefault(); search.focus();
      }
      if (e.key === 'Escape') { document.querySelectorAll('.drop').forEach(x => x.classList.remove('show')); closeMobileNav(); }
    });

    // 登录页回车
    document.getElementById('lgPass').addEventListener('keydown', e => { if (e.key === 'Enter') login(); });
    document.getElementById('lgUser').addEventListener('keydown', e => { if (e.key === 'Enter') document.getElementById('lgPass').focus(); });

    // 哈希路由
    window.addEventListener('hashchange', () => {
      const key = location.hash.replace('#/', '');
      if (key && key !== current && VIEWS[key]) go(key);
    });

    // 登录页特性图标着色
    document.querySelectorAll('.lg-feat svg').forEach(svg => svg.setAttribute('stroke', 'var(--accent)'));
  }

  return { init, go, toast, demo, login, quickLogin, logout, setTheme, current: () => current };
})();

/* 由 Vue 外壳在挂载后调用 window.App.init() */
