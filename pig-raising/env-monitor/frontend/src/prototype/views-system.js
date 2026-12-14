/* ============ 视图：系统基础支撑子系统 ============ */
(() => {
  const { C } = CH, U = UI;

  /* ---------------- 人员权限管理 ---------------- */
  VIEWS['sys.user'] = {
    t: '人员权限管理', d: '账号生命周期与权限分配管理',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <div class="search-inp"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><circle cx="11" cy="11" r="7"/><path d="m21 21-4-4"/></svg><input class="inp" placeholder="搜索姓名 / 账号"></div>
        <select class="inp"><option>全部角色</option>${DATA.ROLES.map(r => `<option>${r.name}</option>`).join('')}</select>
        <select class="inp"><option>全部状态</option><option>启用</option><option>停用</option></select>
        <span class="sp"></span>
        ${U.btn('导出名单')}
        ${U.btn('新增用户', 'App.toast(\'新增用户（演示）：将打开账号登记表单\')', 'primary')}
      </div>

      ${U.kpi({ label: '账号总数', value: 8, unit: '个', color: 'accent', foot: '启用 6 · 停用 2' })}
      ${U.kpi({ label: '今日登录', value: 5, unit: '人次', color: 'ok', foot: '登录成功率 96%' })}
      ${U.kpi({ label: '在线用户', value: 3, unit: '人', color: 'accent', foot: '会话超时：30 分钟' })}
      ${U.kpi({ label: '密码策略', value: '强', color: 'ok', foot: '90 天强制更换 · 双因子可选' })}

      <div style="margin-top:14px">
        ${U.card('账号列表', U.table(
          ['账号', '姓名', '角色', '部门', '联系电话', '状态', '最后登录', { t: '操作' }],
          DATA.USERS.map(u => [
            `<span class="num" style="color:var(--accent)">${u.acc}</span>`, `<b>${u.name}</b>`, u.role, u.dept,
            `<span class="num">${u.phone}</span>`, U.sw(u.on), `<span class="num" style="color:var(--muted)">${u.last}</span>`,
            `${U.btnXs('编辑')}${U.btnXs('权限')}${U.btnXs('重置密码', 'App.toast(\'重置密码链接已发送（演示）\',\'ok\')')}`
          ]), { h: 360 }))}
      </div>

      ${U.card('权限说明', `
        <div style="font-size:12.8px;line-height:1.9;color:var(--muted)">
          · 用户权限由 <b style="color:var(--ink)">角色</b> 决定，支持按用户单独覆盖（需管理员审批）<br>
          · 停用账号立即失效并强制下线；所有登录与敏感操作写入审计日志
        </div>`)}
      </div>`;
    }
  };

  /* ---------------- 角色定义管理 ---------------- */
  VIEWS['sys.role'] = {
    t: '角色定义管理', d: '角色维护与子系统级权限矩阵',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <span style="font-size:12.5px;color:var(--muted)">共 ${DATA.ROLES.length} 个角色 · 权限实时生效</span>
        <span class="sp"></span>
        ${U.btn('新增角色', 'App.toast(\'新增角色（演示）\')', 'primary')}
      </div>

      <div class="grid g5">
        ${DATA.ROLES.map(r => U.card(r.name, `
          <div style="display:flex;flex-direction:column;gap:9px">
            <span style="font-size:12px;color:var(--muted);min-height:50px">${r.desc}</span>
            <div style="display:flex;justify-content:space-between;align-items:center;font-size:12px">
              <span style="color:var(--muted)">用户数</span><b class="num" style="font-size:15px">${r.n}</b>
            </div>
            <div style="display:flex;gap:6px">${U.btnXs('编辑')}${U.btnXs('成员')}</div>
          </div>`)).join('')}
      </div>

      <div style="margin-top:14px">
        ${U.card('子系统权限矩阵', U.table(
          ['子系统', ...DATA.MATRIX.cols, { t: '操作' }],
          DATA.MATRIX.rows.map(r => [
            `<b>${r.g}</b>`,
            ...r.vals.map(v => v ? `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--ok)" stroke-width="2.5" style="margin:0 auto"><path d="M20 6 9 17l-5-5"/></svg>` : `<span style="color:var(--rule2)">—</span>`),
            U.btnXs('编辑矩阵')
          ])))}
      </div>

      ${U.card('说明', `
        <div style="font-size:12.8px;line-height:1.9;color:var(--muted)">
          · 权限粒度到<b style="color:var(--ink)">子系统级</b>，子系统内模块跟随子系统权限；支持对「工单审批」「系统配置」等敏感功能单独设权<br>
          · 访客角色仅开放驾驶舱与统计报表的只读视图
        </div>`)}
      </div>`;
    }
  };

  /* ---------------- 操作日志审计 ---------------- */
  VIEWS['sys.audit'] = {
    t: '操作日志审计', d: '全平台操作留痕与敏感行为审计',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        <select class="inp"><option>全部用户</option>${DATA.USERS.map(u => `<option>${u.name}</option>`).join('')}</select>
        <select class="inp"><option>全部模块</option><option>设备远程控制</option><option>系统基础配置</option><option>人员权限管理</option><option>登录</option></select>
        <select class="inp"><option>全部结果</option><option>成功</option><option>失败</option></select>
        <input class="inp" value="最近 7 天" style="width:120px">
        <span class="sp"></span>
        ${U.btn('导出日志')}
      </div>

      ${U.kpi({ label: '今日操作', value: 268, unit: '条', color: 'accent', foot: '含系统自动记录' })}
      ${U.kpi({ label: '敏感操作', value: 12, unit: '条', color: 'warn', foot: '控制指令 / 配置变更 / 权限调整' })}
      ${U.kpi({ label: '失败操作', value: 2, unit: '条', color: 'danger', foot: '登录失败 1 · 控制超时 1' })}
      ${U.kpi({ label: '日志保留', value: 180, unit: '天', color: 'plain', foot: '到期自动归档至冷存储' })}

      <div style="margin-top:14px">
        ${U.card('审计日志', U.table(
          ['时间', '用户', '功能模块', '操作内容', '来源 IP', '结果'],
          DATA.AUDIT.map(a => [
            `<span class="num">${a.t}</span>`, `<b>${a.user}</b>`, a.module,
            `<span style="font-size:12.3px">${a.act}</span>`, `<span class="num" style="color:var(--muted)">${a.ip}</span>`,
            a.res === '成功' ? U.badge('成功', 'ok') : U.badge('失败', 'danger')
          ]), { h: 420 }) + U.pager(1, 23))}
      </div>`;
    }
  };

  /* ---------------- 系统基础配置 ---------------- */
  VIEWS['sys.config'] = {
    t: '系统基础配置', d: '系统参数、采集策略与告警策略基础配置',
    render(el) {
      el.innerHTML = `
      <div class="grid g2">
        ${U.card('基础信息', `
          <div class="form-item"><label>系统名称</label><input class="inp full" value="智慧养殖环境监控与预警系统"></div>
          <div class="form-grid">
            <div class="form-item"><label>所属单位</label><input class="inp full" value="××牧业 · 数字化示范场"></div>
            <div class="form-item"><label>场区地址</label><input class="inp full" value="××省××市××县现代农业园区 6 号"></div>
          </div>
          <div class="form-grid">
            <div class="form-item"><label>场区坐标</label><input class="inp full num" value="116.397,E 39.909,N"></div>
            <div class="form-item"><label>系统语言</label><select class="inp full"><option>简体中文</option><option>English</option></select></div>
          </div>
        `)}
        ${U.card('采集与通信', `
          <div class="form-grid">
            <div class="form-item"><label>默认采集频率</label><select class="inp full"><option>5 秒</option><option selected>10 秒</option><option>30 秒</option></select></div>
            <div class="form-item"><label>设备心跳周期</label><select class="inp full"><option selected>10 秒</option><option>30 秒</option></select></div>
            <div class="form-item"><label>离线判定时长</label><input class="inp full num" value="60">秒</div>
            <div class="form-item"><label>断网续传</label><div style="margin-top:6px">${U.sw(true)}</div></div>
          </div>
          <div style="font-size:11.5px;color:var(--muted)">修改后将于下一采集周期生效，不影响历史数据</div>
        `)}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('告警与推送策略', `
          <div class="form-grid">
            <div class="form-item"><label>推送时段</label><input class="inp full" value="06:00 ~ 23:00"></div>
            <div class="form-item"><label>免打扰时段</label><input class="inp full" value="23:00 ~ 06:00（仅严重/紧急）"></div>
            <div class="form-item"><label>现场声光广播</label><div style="margin-top:6px">${U.sw(true)}</div></div>
            <div class="form-item"><label>告警音量</label><input type="range" class="range" min="0" max="100" value="70"></div>
          </div>
        `)}
        ${U.card('界面与个性化', `
          <div class="form-grid">
            <div class="form-item"><label>主题模式</label>
              <div style="display:flex;gap:8px;margin-top:4px">
                ${U.chip('深色科技', true, `onclick="App.setTheme('dark')"`)}
                ${U.chip('浅色清爽', false, `onclick="App.setTheme('light')"`)}
              </div>
            </div>
            <div class="form-item"><label>驾驶舱自动轮巡</label><div style="margin-top:6px">${U.sw(false)}</div></div>
            <div class="form-item"><label>表格密度</label><select class="inp full"><option>标准</option><option>紧凑</option></select></div>
            <div class="form-item"><label>时钟显示秒</label><div style="margin-top:6px">${U.sw(true)}</div></div>
          </div>
        `)}
      </div>

      <div style="margin-top:14px;display:flex;gap:10px;justify-content:flex-end">
        ${U.btn('恢复默认', 'App.toast(\'恢复默认需二次确认（演示）\',\'warn\')')}
        ${U.btn('保存全部配置', 'App.toast(\'配置已保存并生效（演示）\',\'ok\')', 'primary')}
      </div>`;
    }
  };

  /* ---------------- 系统备份与恢复 ---------------- */
  VIEWS['sys.backup'] = {
    t: '系统备份与恢复', d: '自动备份策略、备份档案与灾难恢复',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '备份总数', value: 42, unit: '份', color: 'accent', foot: '全量 6 · 增量 36' })}
      ${U.kpi({ label: '最近备份', value: '今天 04:00', color: 'ok', foot: '自动增量 · 1.86 GB · 成功' })}
      ${U.kpi({ label: '备份存储占用', value: '68', unit: '%', color: 'warn', foot: 'NAS 4TB · 自动轮换清理' })}
      ${U.kpi({ label: '恢复演练', value: '11-30', color: 'ok', foot: '季度演练通过 · RTO 25 分钟' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('备份档案', U.table(
          ['备份时间', '大小', '类型', '保留期', '状态', { t: '操作' }],
          DATA.BACKUPS.map(b => [
            `<span class="num">${b.t}</span>`, `<span class="num">${b.size}</span>`,
            b.type.includes('全量') ? U.badge('全量', 'accent') : U.badge('增量', 'plain'),
            `<span class="num" style="color:var(--muted)">${b.keep}</span>`, U.badge('成功', 'ok'),
            `${U.btnXs('下载')}${U.btnXs('恢复', 'App.toast(\'恢复操作需管理员授权并二次确认（演示）\',\'warn\')', 'danger')}`
          ]), { h: 280 }))}
        ${U.card('自动备份策略', `
          <div class="form-item"><label>备份频率</label>
            <div style="display:flex;gap:8px;flex-wrap:wrap">${U.chip('每日增量', true)}${U.chip('每周全量')}${U.chip('每月归档')}</div>
          </div>
          <div class="form-grid">
            <div class="form-item"><label>执行时间</label><input class="inp full num" value="04:00"></div>
            <div class="form-item"><label>保留期限</label>
              <div style="display:flex;align-items:center;gap:8px"><input class="inp num" value="30" style="width:70px">天（增量）</div>
            </div>
            <div class="form-item"><label>全量保留</label>
              <div style="display:flex;align-items:center;gap:8px"><input class="inp num" value="90" style="width:70px">天</div>
            </div>
            <div class="form-item"><label>异地容灾</label><div style="margin-top:6px">${U.sw(true)}</div></div>
          </div>
          <div style="display:flex;gap:8px;margin-top:8px">
            ${U.btn('立即备份', 'App.toast(\'全量备份任务已启动（演示）\',\'ok\')', 'primary')}
            ${U.btn('保存策略', 'App.toast(\'备份策略已保存（演示）\',\'ok\')')}
          </div>
        `)}
      </div>

      ${U.card('恢复操作（演示）', `
        <div class="form-grid" style="max-width:820px">
          <div class="form-item"><label>选择备份点</label><select class="inp full"><option>12-09 18:02 全量（3.42 GB）</option><option>12-11 04:00 增量（1.86 GB）</option></select></div>
          <div class="form-item"><label>恢复范围</label>
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:4px">${U.chip('全部数据', true)}${U.chip('仅环境数据')}${U.chip('仅业务数据')}</div>
          </div>
        </div>
        <div style="display:flex;align-items:center;gap:12px">
          ${U.btn('执行恢复', 'App.toast(\'恢复前请确认：将回滚至所选时间点（演示）\',\'warn\')', 'danger')}
          <span style="font-size:12px;color:var(--muted)">恢复期间系统进入只读模式，预计耗时 18 分钟</span>
        </div>
      `)}
      </div>`;
    }
  };
})();
