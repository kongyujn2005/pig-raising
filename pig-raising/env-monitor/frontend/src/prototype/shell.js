/* 原型页面外壳（登录页 + 应用框架） */
export default `
<!-- 登录页 -->
<div id="loginScreen">
  <div class="lg-wrap">
    <div class="lg-hero">
      <h1>智慧养殖<br><em>环境监控与预警</em>一体化平台</h1>
      <p>覆盖环境感知采集、预警告警与工单处置、设备联动控制、养殖业务管理、统计报表分析、系统基础支撑六大子系统的数字化管理平台。</p>
      <div class="lg-feats">
        <div class="lg-feat" id="f1"><b>实时监测</b><span>温湿度 / 氨气 / 二氧化碳全参数感知</span></div>
        <div class="lg-feat" id="f2"><b>智能预警</b><span>阈值判定 · 多渠道推送 · 工单闭环</span></div>
        <div class="lg-feat" id="f3"><b>自动联动</b><span>风机 / 水泵 / 卷帘远程与自动调控</span></div>
        <div class="lg-feat" id="f4"><b>数据驱动</b><span>趋势分析 · 能耗统计 · 报表导出</span></div>
      </div>
    </div>
    <div class="lg-card">
      <div class="lg-logo">
        <div class="logo" style="width:36px;height:36px;border-radius:10px;background:linear-gradient(135deg,var(--accent),var(--accent2));display:flex;align-items:center;justify-content:center">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3c-3 0-5 2-5 5v3l-2 3h4v4a3 3 0 0 0 6 0v-4h4l-2-3V8c0-3-2-5-5-5z"/></svg>
        </div>
        <div><h2>登录系统</h2></div>
      </div>
      <div class="lg-sub">Smart Farm Monitoring &amp; Early Warning System</div>
      <div class="lg-field">
        <label>账号</label>
        <div class="lg-input">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
          <input id="lgUser" value="admin" placeholder="请输入账号">
        </div>
      </div>
      <div class="lg-field">
        <label>密码</label>
        <div class="lg-input">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
          <input id="lgPass" type="password" value="123456" placeholder="请输入密码">
        </div>
      </div>
      <div class="lg-row">
        <label style="display:flex;align-items:center;gap:6px;cursor:pointer"><input type="checkbox" checked style="accent-color:var(--accent)"> 记住密码</label>
        <span class="link" onclick="App.toast('请联系系统管理员重置密码','warn')">忘记密码？</span>
      </div>
      <button class="lg-btn" id="lgBtn" onclick="App.login()">登 录</button>
      <div class="lg-err" id="lgErr"></div>
      <div class="lg-quick">
        <p>演示账号快捷体验（密码均为 123456）：</p>
        <div class="q-chips">
          <span class="chip" onclick="App.quickLogin('admin','场长 王强')">场长</span>
          <span class="chip" onclick="App.quickLogin('tech01','技术员 李工')">技术员</span>
          <span class="chip" onclick="App.quickLogin('duty02','值班员 小陈')">值班员</span>
        </div>
      </div>
    </div>
  </div>
</div>

<!-- 应用主体 -->
<div class="app" id="appRoot">
  <header class="topbar">
    <div class="tb-left">
      <button class="icon-btn" id="sidebarToggle" title="收起/展开导航" aria-label="导航开关">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M3 6h18M3 12h18M3 18h18"/></svg>
      </button>
      <div class="brand">
        <div class="logo">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3c-3 0-5 2-5 5v3l-2 3h4v4a3 3 0 0 0 6 0v-4h4l-2-3V8c0-3-2-5-5-5z"/></svg>
        </div>
        <div><b>智慧养殖环境监控与预警系统</b><span>Smart Farm · V2.6.0</span></div>
      </div>
    </div>
    <div class="tb-right">
      <div class="tb-weather">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--warn)"><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>
        <span id="tbWeather">晴 26°C · 东南风2级</span>
      </div>
      <div class="tb-clock"><b id="clockTime">--:--:--</b><span id="clockDate">----</span></div>
      <div class="tb-sep"></div>
      <button class="icon-btn" id="themeBtn" title="主题切换" aria-label="主题切换">
        <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>
      </button>
      <button class="icon-btn" id="fsBtn" title="全屏" aria-label="全屏">
        <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"/></svg>
      </button>
      <button class="icon-btn bell" id="bellBtn" title="告警中心" aria-label="告警中心">
        <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>
        <i class="bell-badge" id="bellBadge">0</i>
      </button>
      <div class="tb-user" id="userBtn">
        <div class="avatar" id="uAvatar">王</div>
        <div class="u-meta"><b id="uName">王强</b><span id="uRole">场长 · 管理员</span></div>
        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><path d="m6 9 6 6 6-6"/></svg>
      </div>
    </div>
  </header>

  <aside class="sidebar" id="sidebar">
    <div class="sb-search">
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><circle cx="11" cy="11" r="7"/><path d="m21 21-4-4"/></svg>
      <input id="navSearch" placeholder="搜索功能模块（按 / 聚焦）">
    </div>
    <nav class="sb-nav" id="sbNav"></nav>
    <div class="sb-foot">
      <div class="sb-stat"><div class="row"><span>设备在线率</span><b id="sbOnline">--</b></div><div class="mini-bar"><i id="sbOnlineBar" style="width:0%"></i></div></div>
      <div class="sb-stat"><div class="row"><span>环境达标率</span><b id="sbEnv">--</b></div><div class="mini-bar"><i id="sbEnvBar" style="width:0%"></i></div></div>
      <div class="sb-stat"><div class="row"><span>今日告警</span><b id="sbAlarms">--</b></div><div class="mini-bar"><i id="sbAlarmBar" style="width:0%;background:linear-gradient(90deg,var(--warn),var(--danger))"></i></div></div>
    </div>
  </aside>
  <div class="sb-mask" id="sbMask"></div>

  <main class="main">
    <div class="crumb" id="crumb"></div>
    <div class="view" id="view"></div>
  </main>
</div>

<div class="drop" id="bellDrop"></div>
<div class="drop" id="userDrop"></div>

<div id="toastWrap" aria-live="polite"></div>
<div id="modalRoot"></div>
<div id="drawerRoot"></div>
<div id="ctxLayer"></div>
`;
