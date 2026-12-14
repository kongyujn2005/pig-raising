/* ============ 视图：养殖业务管理子系统 ============ */
(() => {
  const { C } = CH, U = UI;
  const hSt = b => b.st === 'danger' ? U.badge('超标', 'danger') : b.st === 'warn' ? U.badge('临界', 'warn') : U.badge('正常', 'ok');

  /* ---------------- 养殖栏舍管理 ---------------- */
  VIEWS['farm.barn'] = {
    t: '养殖栏舍管理', d: '栏舍档案、存栏规模与环境状态总览',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '栏舍总数', value: 8, unit: '栋', color: 'accent', foot: '育肥 3 · 保育 2 · 产房 1 · 隔离 1 · 后备 1' })}
      ${U.kpi({ label: '当前存栏', value: '2,864', unit: '头', color: 'ok', foot: `满栏率 76.4% · ${U.trend('flat', '稳定')}` })}
      ${U.kpi({ label: '设计容量', value: '3,740', unit: '头', color: 'accent', foot: '空栏 1 栋 · B1-06 备用' })}
      ${U.kpi({ label: '环境异常栏舍', value: 1, unit: '栋', color: 'danger', foot: 'A2 育肥舍温度超标 · 已建工单' })}

      <div class="grid g4">
        ${DATA.BARNS.map(b => `
          <div class="barn-card" onclick="App.toast('栏舍详情（演示）：${b.name}')">
            <div class="b-head"><b>${b.name}</b>${hSt(b)}</div>
            <div style="display:flex;align-items:center;gap:14px;margin-top:10px">
              <div style="flex:1">
                <div style="font-size:11px;color:var(--muted)">存栏 / 容量</div>
                <div style="font-family:var(--mono);font-size:17px;font-weight:700">${b.count}<small style="color:var(--muted);font-size:11px"> / ${b.cap}</small></div>
              </div>
              <div class="progress thin" style="width:86px"><i style="width:${Math.round(b.count / b.cap * 100)}%"></i></div>
            </div>
            <div class="b-env" style="margin-top:11px">
              <div class="b-env-cell ${b.env.temp > 32 ? 'd' : b.env.temp > 30 ? 'w' : 'g'}"><span>温度</span><b>${b.env.temp}<small>°C</small></b></div>
              <div class="b-env-cell ${b.env.nh3 > 15 ? 'd' : b.env.nh3 > 12 ? 'w' : 'g'}"><span>氨气</span><b>${b.env.nh3}<small>ppm</small></b></div>
              <div class="b-env-cell"><span>湿度</span><b>${b.env.hum}<small>%</small></b></div>
            </div>
            <div class="b-foot"><span>负责人 ${b.mgr}</span><span class="sp"></span><span class="link">详情 →</span></div>
          </div>`).join('')}
      </div>

      <div style="margin-top:14px">
        ${U.card('栏舍档案', U.table(
          ['栏舍编号', '类型', '面积', '设计容量', '当前存栏', '负责人', '建成时间', '通风方式', '关联设备', { t: '操作' }],
          [
            ['A1', '育肥舍', '864 m²', 600, 572, '王强', '2024-06', '纵向通风+湿帘', '12 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['A2', '育肥舍', '864 m²', 600, 588, '王强', '2024-06', '纵向通风+湿帘', '12 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['A3', '育肥舍', '864 m²', 600, 540, '赵敏', '2024-06', '纵向通风+湿帘', '11 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['B1', '保育舍', '620 m²', 420, 396, '李娟', '2024-09', '屋顶通风+地暖', '10 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['B2', '保育舍', '620 m²', 420, 380, '李娟', '2024-09', '屋顶通风+地暖', '10 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['C1', '产房', '480 m²', 160, 128, '孙倩', '2023-12', '小窗通风+保温灯', '14 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['D1', '隔离舍', '260 m²', 120, 46, '周平', '2023-12', '独立通风', '6 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`],
            ['E1', '后备舍', '540 m²', 300, 214, '赵敏', '2025-03', '纵向通风', '9 台', `${U.btnXs('详情')}${U.btnXs('编辑')}`]
          ]))}
      </div>`;
    }
  };

  /* ---------------- 栏舍分区管理 ---------------- */
  VIEWS['farm.zone'] = {
    t: '栏舍分区管理', d: '栏舍内功能分区与分区存栏管理',
    render(el) {
      el.innerHTML = `
      <div class="toolbar">
        ${DATA.BARNS.slice(0, 4).map((b, i) => U.chip(`<span class="c-dot"></span>${b.name.split(' ')[0]} ${b.name.split(' ')[1]}`, i === 1)).join('')}
        <span class="sp"></span>
        ${U.btn('新增分区', 'App.toast(\'新增分区（演示）：将打开分区登记表单\')', 'primary')}
      </div>

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('分区布局 · B1 保育舍', `
          <div class="zone-map">
            ${DATA.ZONES.map((z, i) => `
              <div class="zone-block ${i === 1 ? 'on' : ''}" onclick="App.toast('分区详情（演示）：${z.name}')">
                <div class="z-fill" style="height:${z.cap ? Math.round(z.count / z.cap * 100) : 0}%"></div>
                <span class="z-cap">${z.count}/${z.cap}</span>
                <div class="z-body">
                  <b>${z.name.split(' ')[0]}</b>
                  <div class="z-meta">${z.name.split(' ')[1]}</div>
                  <div class="z-meta">均重 ${z.w} kg · 日龄 ${z.days}</div>
                </div>
              </div>`).join('')}
          </div>
          <div style="font-size:11.5px;color:var(--muted);margin-top:12px">色块高度表示分区满栏率 · 点击查看分区详情（演示）</div>
        `, { sub: '6 个分区 · 满栏率 82%' })}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('分区存栏明细', U.table(
            ['分区', '容量', '存栏', '满栏率', '均重', { t: '操作' }],
            DATA.ZONES.map(z => [
              `<b>${z.name}</b>`, z.cap, z.count,
              z.cap ? `<div class="progress-row">${U.progress(Math.round(z.count / z.cap * 100), z.count / z.cap > .95 ? 'warn' : 'ok')}</div>` : U.badge('空栏', 'plain'),
              z.w === '-' ? '—' : z.w + ' kg',
              `${U.btnXs('调栏')}${U.btnXs('详情')}`
            ]), { h: 236 }))}
          ${U.card('分区环境对比', '<div id="zoneEnv" style="height:190px"></div>')}
        </div>
      </div>`;

      CH.bar('zoneEnv', { x: DATA.ZONES.filter(z => z.count).map(z => z.name.split(' ')[0]), h: 186, legend: false, series: [
        { name: '温度 °C', data: [27.8, 28.4, 27.2, 28.9, 29.6], itemStyle: { color: C.accent } },
        { name: '湿度 %', data: [58, 60, 56, 62, 65], itemStyle: { color: C.ok } }
      ] });
    }
  };

  /* ---------------- 畜禽档案管理 ---------------- */
  VIEWS['farm.animal'] = {
    t: '畜禽档案管理', d: '批次建档、生长追踪与免疫记录',
    render(el) {
      const hBadge = h => h >= 92 ? U.badge(h + ' 优', 'ok') : h >= 88 ? U.badge(h + ' 良', 'warn') : U.badge(h + ' 关注', 'danger');
      el.innerHTML = `
      <div class="toolbar">
        <div class="search-inp"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--muted)"><circle cx="11" cy="11" r="7"/><path d="m21 21-4-4"/></svg><input class="inp" placeholder="搜索批次号"></div>
        <select class="inp"><option>全部栏舍</option>${DATA.BARNS.map(b => `<option>${b.name.split(' ')[0]}</option>`).join('')}</select>
        <span class="sp"></span>
        ${U.btn('导出档案')}
        ${U.btn('新增批次', 'App.toast(\'新增批次（演示）：将打开批次建档表单\')', 'primary')}
      </div>

      ${U.kpi({ label: '在养批次', value: 8, unit: '个', color: 'accent', foot: '覆盖 8 栋栏舍 2,864 头' })}
      ${U.kpi({ label: '平均健康分', value: '92.5', unit: '分', color: 'ok', foot: `${U.trend('up', '+0.8')} · 五维加权评分` })}
      ${U.kpi({ label: '免疫完成率', value: '94.6', unit: '%', color: 'ok', foot: '未完成 2 批次（按程序进行中）' })}
      ${U.kpi({ label: '本月转栏/出栏', value: 3, unit: '批次', color: 'warn', foot: '转栏 2 · 出栏 1（A0 批次）' })}

      <div style="margin-top:14px">
        ${U.card('批次档案', U.table(
          ['批次号', '栏舍', '品种', '入栏日期', '日龄', '存栏数', '平均体重', '健康分', '免疫状态', { t: '操作' }],
          DATA.BATCHES.map(b => [
            `<span class="num" style="color:var(--accent)">${b.id}</span>`, b.barn, b.species,
            `<span class="num" style="color:var(--muted)">${b.in}</span>`, `<span class="num">${b.days} 天</span>`,
            `<span class="num">${b.count}</span>`, `<span class="num">${b.w} kg</span>`, hBadge(b.health),
            b.vac === '全部完成' ? U.badge('全部完成', 'ok') : b.vac === '待观察' ? U.badge('待观察', 'plain') : U.badge(b.vac, 'warn'),
            U.btnXs('查看档案')
          ]), { h: 340 }))}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('批次均重增长曲线', '<div id="growLine" style="height:270px"></div>', { sub: '近 9 个生长节点（kg）' })}
        ${U.card('健康评分构成 · PC-2603-A1', '<div id="healthRadar" style="height:270px"></div>', { sub: '采食/饮水/活动/体温/呼吸 五维' })}
      </div>`;

      CH.line('growLine', { x: ['入栏', '20天', '40天', '60天', '80天', '100天', '120天', '140天', '160天'], h: 266, series: [
        { name: 'PC-2603-A1', data: DATA.BATCHES[0].growth, areaOpacity: .08 },
        { name: 'PB-2608-B1', data: DATA.BATCHES[3].growth, areaOpacity: .08 },
        { name: 'PG-2607-E1', data: DATA.BATCHES[7].growth, areaOpacity: .08 }
      ] });
      CH.radar('healthRadar', { h: 266, ind: [
        { name: '采食', max: 100 }, { name: '饮水', max: 100 }, { name: '活动量', max: 100 }, { name: '体温', max: 100 }, { name: '呼吸', max: 100 }
      ], series: [
        { name: '本批次', value: [96, 94, 91, 95, 94], areaStyle: { opacity: .18 }, lineStyle: { color: C.accent }, itemStyle: { color: C.accent } },
        { name: '全场基线', value: [90, 91, 89, 93, 92], areaStyle: { opacity: .08 }, lineStyle: { color: C.ok }, itemStyle: { color: C.ok } }
      ] });
    }
  };

  /* ---------------- 饲喂管理 ---------------- */
  VIEWS['farm.feed'] = {
    t: '饲喂管理', d: '饲喂计划执行、饲料库存与投喂量统计',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '今日计划饲喂', value: '8', unit: '批次', color: 'accent', foot: '完成 2 · 进行中 2 · 待执行 4' })}
      ${U.kpi({ label: '今日计划量', value: '1,498', unit: 'kg', color: 'ok', foot: '已完成 490 kg（32.7%）' })}
      ${U.kpi({ label: '料肉比', value: '2.71', unit: ':1', color: 'ok', foot: `${U.trend('down', '-0.03')} · 育肥批次均值` })}
      ${U.kpi({ label: '饲料库存预警', value: 1, unit: '项', color: 'warn', foot: '哺乳母猪料低于安全库存' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('今日饲喂计划', U.table(
          ['时间', '栏舍', '饲料类型', '计划量', '执行方式', '状态', { t: '操作' }],
          DATA.FEED_PLAN.map(p => [
            `<span class="num">${p.t}</span>`, p.barn, p.feed, `<span class="num">${p.amt}</span>`, p.who,
            p.st === 'done' ? U.badge('已完成', 'ok') : p.st === 'doing' ? U.badge('进行中', 'warn') : U.badge('待执行', 'plain'),
            p.st === 'todo' ? U.btnXs('立即执行') : U.btnXs('记录')
          ]), { h: 300 }))}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('饲料库存', `
            <div style="display:flex;flex-direction:column;gap:12px">
              ${DATA.FEED_STOCK.map(s => {
      const pct = Math.max(6, Math.round((s.total / 10) * 100));
      const low = s.total < s.warn;
      return `<div>
                  <div style="display:flex;justify-content:space-between;font-size:12.5px;margin-bottom:5px">
                    <b>${s.name}</b>
                    <span class="num">${s.total} ${s.unit} ${low ? U.badge('低库存', 'danger') : ''}</span>
                  </div>
                  ${U.progress(pct, low ? 'danger' : 'ok')}
                  <div style="font-size:11px;color:var(--muted);margin-top:3px">供应商：${s.supplier} · 安全库存 ${s.warn} ${s.unit}</div>
                </div>`;
    }).join('')}
            </div>`)}
          ${U.card('近 7 日投喂量', '<div id="feedBar" style="height:190px"></div>', { sub: '单位：吨' })}
        </div>
      </div>

      ${U.card('饲喂参数配置', `
        <div class="form-grid" style="max-width:760px">
          <div class="form-item"><label>育肥猪日粮标准（kg/头·日）</label><input class="inp full num" value="2.45"></div>
          <div class="form-item"><label>保育猪日粮标准（kg/头·日）</label><input class="inp full num" value="0.68"></div>
          <div class="form-item"><label>哺乳母猪日粮标准（kg/头·日）</label><input class="inp full num" value="5.20"></div>
          <div class="form-item"><label>自动料线下料速度</label><select class="inp full"><option>慢速（精准）</option><option selected>中速</option><option>快速</option></select></div>
        </div>
        ${U.btn('保存配置', 'App.toast(\'饲喂参数已保存（演示）\',\'ok\')', 'primary')}
      `)}
      </div>`;

      CH.bar('feedBar', { x: DATA.FEED_WEEK.x, h: 186, legend: false, series: [
        { name: '投喂量', data: DATA.FEED_WEEK.y1, itemStyle: { color: C.accent }, label: { show: true, position: 'top', color: C.muted, fontSize: 10 } }
      ] });
    }
  };

  /* ---------------- 饮水监测 ---------------- */
  VIEWS['farm.water'] = {
    t: '饮水监测', d: '栏舍用水量监测、水表异常发现与水质状态',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '今日全场用水', value: '18.4', unit: 'm³', color: 'accent', foot: `${U.trend('up', '+1.2%')} · 正常波动` })}
      ${U.kpi({ label: '猪只均饮水量', value: '6.4', unit: 'L/头·日', color: 'ok', foot: '健康基线 5.8 ~ 7.2 L' })}
      ${U.kpi({ label: '异常水表', value: 2, unit: '个', color: 'warn', foot: 'B2 疑似堵塞 · D1 疑似跑冒' })}
      ${U.kpi({ label: '水质综合评级', value: '优', color: 'ok', foot: 'pH / 余氯 / TDS 全部达标' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('24 小时用水曲线', '<div id="waterLine" style="height:270px"></div>', { sub: '主要栏舍 · m³/h' })}
        ${U.card('水质监测', `
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:12px">
            ${[['pH 值', '7.2', '6.5~8.5', 'ok'], ['余氯', '0.35 mg/L', '≥0.3', 'ok'], ['TDS', '312 mg/L', '≤500', 'ok'], ['水温', '18.6°C', '10~25', 'ok']].map(([n, v, r, c]) =>
      `<div class="b-env-cell ${c === 'ok' ? 'g' : 'w'}" style="padding:10px 12px"><span>${n}</span><b style="font-size:15px">${v}</b><div style="font-size:10px;color:var(--muted);font-weight:400">参考 ${r}</div></div>`).join('')}
          </div>
          <div style="font-size:12px;color:var(--muted)">最近检测：12-10 14:00 · 下一检测：12-25 14:00</div>
          <div style="display:flex;gap:8px;margin-top:10px">${U.btnXs('检测报告')}${U.btnXs('水质标准')}</div>
        `)}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('水表异常提醒', `
          <div class="mini-list">
            ${DATA.WATER_BAD.map(w => `<div class="mini-item">
              <span class="mi-dot" style="background:var(--warn)"></span>
              <div style="flex:1"><b style="font-weight:600">${w.dev}（${w.barn} 舍）</b><div style="font-size:11.5px;color:var(--muted)">${w.issue}</div></div>
              <span class="mi-t">${w.t}</span>${U.btnXs('处置')}
            </div>`).join('')}
          </div>`)}
        ${U.card('各栏舍用水对比 · 今日', '<div id="waterBar" style="height:240px"></div>')}
      </div>`;

      CH.line('waterLine', { x: DATA.WATER_24.x, h: 266, series: [
        { name: 'A1 育肥', data: DATA.WATER_24.a, areaOpacity: .08 },
        { name: 'B1 保育', data: DATA.WATER_24.b, areaOpacity: .08 },
        { name: 'C1 产房', data: DATA.WATER_24.c, areaOpacity: .08 }
      ] });
      CH.bar('waterBar', { x: ['A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'D1', 'E1'], h: 236, legend: false, vertical: true, series: [
        { name: '用水量', data: DATA.ENERGY.barnW, itemStyle: { color: C.info }, label: { show: true, position: 'right', color: C.muted, fontSize: 10 } }
      ] });
    }
  };

  /* ---------------- 养殖健康分析 ---------------- */
  VIEWS['farm.health'] = {
    t: '养殖健康分析', d: '健康评分、死淘率与生长发育综合分析',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '全场健康分', value: '92.5', unit: '分', color: 'ok', foot: `${U.trend('up', '+0.8')} · 五维加权` })}
      ${U.kpi({ label: '月度死淘率', value: '1.8', unit: '%', color: 'ok', foot: `${U.trend('down', '-0.4%')} · 行业均值 3%` })}
      ${U.kpi({ label: '育肥批均重', value: '98.4', unit: 'kg', color: 'accent', foot: '达标批次 3/3 · 日增重 792g' })}
      ${U.kpi({ label: '健康预警', value: 2, unit: '项', color: 'warn', foot: 'D1 采食下降 · B2 活动量偏低' })}

      <div class="grid g2" style="grid-template-columns:3fr 2fr">
        ${U.card('各栏舍死淘率 · 本月', '<div id="deathBar" style="height:270px"></div>', { sub: '死淘率 %（红色为超基线 2.5%）' })}
        ${U.card('健康预警明细', `<div class="mini-list">
          <div class="mini-item"><span class="mi-dot" style="background:var(--warn)"></span>
            <div style="flex:1"><b style="font-weight:600">D1 隔离舍 · 采食量下降</b><div style="font-size:11.5px;color:var(--muted)">较基线 -12%，持续 2 天，建议兽医巡检</div></div>${U.btnXs('处置')}</div>
          <div class="mini-item"><span class="mi-dot" style="background:var(--warn)"></span>
            <div style="flex:1"><b style="font-weight:600">B2 保育舍 · 活动量偏低</b><div style="font-size:11.5px;color:var(--muted)">摄像头行为分析：趴卧占比 78%（基线 65%）</div></div>${U.btnXs('处置')}</div>
        </div>
        <div style="border-top:1px dashed var(--rule);margin-top:12px;padding-top:12px">
          ${U.card('健康评分构成说明', `<div style="font-size:12.3px;line-height:1.9;color:var(--muted)">
            采食 25% + 饮水 20% + 活动量 20% + 体温 20% + 呼吸 15%<br>
            数据来源：智能水表、料线计量、AI 视频行为分析、红外测温
          </div>`)}
        </div>`)}
      </div>

      <div class="grid g2" style="margin-top:14px">
        ${U.card('批次均重增长对比', '<div id="hlGrow" style="height:270px"></div>', { sub: '育肥批次 · kg' })}
        ${U.card('采食 / 饮水相关性分析', '<div id="hlScatter" style="height:270px"></div>', { sub: '日采食量 kg/头 × 日饮水量 L/头（近 30 日 · A1 批次）' })}
      </div>`;

      CH.bar('deathBar', { x: ['A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'D1', 'E1'], h: 266, legend: false, series: [
        { name: '死淘率', data: [1.2, 2.1, 1.4, 1.1, 2.4, 1.6, 3.2, 0.9], itemStyle: {
          borderRadius: [4, 4, 0, 0],
          color: p => [1.2, 2.1, 1.4, 1.1, 2.4, 1.6, 3.2, 0.9][p.dataIndex] > 2.5 ? C.danger : C.ok
        }, label: { show: true, position: 'top', color: C.muted, fontSize: 10 }, markLine: { silent: true, symbol: 'none', data: [{ yAxis: 2.5, label: { formatter: '基线 2.5%', color: C.warn, fontSize: 10 }, lineStyle: { color: C.warn, type: 'dashed' } }] } }
      ] });
      CH.line('hlGrow', { x: ['入栏', '40天', '80天', '120天', '160天', '200天'], h: 266, series: [
        { name: 'PC-2603-A1', data: [22, 47, 69, 90, 112, 118], areaOpacity: .06 },
        { name: 'PC-2604-A2', data: [21, 45, 66, 85, 98, 104], areaOpacity: .06 },
        { name: 'PC-2605-A3', data: [20, 42, 61, 78, 85, 90], areaOpacity: .06 }
      ] });
      CH.scatter('hlScatter', { h: 266, x: '采食 kg', y: '饮水 L', data: DATA.TREND30.temp.map((v, i) => [+(1.9 + (v - 26) * 0.05 + (i % 4) * 0.05).toFixed(2), +(5.4 + (i % 7) * 0.18 + (v - 26) * 0.04).toFixed(2)]) });
    }
  };

  /* ---------------- 疫病异常上报 ---------------- */
  VIEWS['farm.disease'] = {
    t: '疫病异常上报', d: '疫病异常事件上报、核实处置与闭环管理',
    render(el) {
      el.innerHTML = `
      ${U.kpi({ label: '本月上报事件', value: 4, unit: '起', color: 'warn', foot: '疑似 2 · 异常死亡 1 · 群体异常 1' })}
      ${U.kpi({ label: '待核实', value: 1, unit: '起', color: 'danger', foot: 'EP-1210-02 已采样送检' })}
      ${U.kpi({ label: '重大疫病', value: 0, unit: '起', color: 'ok', foot: '非洲猪瘟检测 全部阴性' })}
      ${U.kpi({ label: '平均处置时长', value: '26', unit: '小时', color: 'accent', foot: '上报→处置措施落地' })}

      <div class="grid g2" style="grid-template-columns:2fr 3fr">
        ${U.card('异常上报（演示表单）', `
          <div class="form-item"><label>上报类型<b class="req">*</b></label>
            <div style="display:flex;gap:8px;flex-wrap:wrap">
              ${U.chip('疑似病例', true)}${U.chip('异常死亡')}${U.chip('群体异常')}${U.chip('外部疫情预警')}
            </div>
          </div>
          <div class="form-grid">
            <div class="form-item"><label>所属栏舍<b class="req">*</b></label><select class="inp full"><option>${DATA.BARNS.map(b => b.name).join('</option><option>')}</select></div>
            <div class="form-item"><label>影响数量</label><input class="inp full num" placeholder="例：2 头"></div>
          </div>
          <div class="form-item"><label>症状描述<b class="req">*</b></label><textarea class="inp full" rows="3" placeholder="体温、采食、行为、剖检发现等"></textarea></div>
          <div class="form-item"><label>现场照片</label>
            <div style="border:1.5px dashed var(--rule2);border-radius:8px;padding:18px;text-align:center;color:var(--muted);font-size:12.5px;cursor:pointer" onclick="App.demo()">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" style="margin:0 auto 6px"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg>
              点击或拖拽上传照片（最多 9 张）
            </div>
          </div>
          ${U.btn('提交上报', 'App.toast(\'上报成功，已同步通知兽医与场长（演示）\',\'ok\')', 'primary')}
        `)}
        <div style="display:flex;flex-direction:column;gap:14px">
          ${U.card('上报处置流程', `
            <div style="display:flex;align-items:center;gap:4px;flex-wrap:wrap;font-size:12px">
              ${['上报', '兽医核实', '制定方案', '处置执行', '解除/闭环'].map((s, i) => `
                ${i > 0 ? '<span style="color:var(--rule2)">→</span>' : ''}
                <span style="padding:5px 11px;border-radius:99px;background:${i < 2 ? 'var(--accent-soft)' : 'var(--bg3)'};color:${i < 2 ? 'var(--accent)' : 'var(--muted)'}">${i + 1}. ${s}</span>`).join('')}
            </div>
            <div style="font-size:12.3px;color:var(--muted);margin-top:12px;line-height:1.8">
              重大疑似疫情（如非洲猪瘟）触发 <b style="color:var(--danger)">紧急通道</b>：同时上报场长、兽医主管，并按预案启动封闭管理
            </div>`)}
          ${U.card('上报记录', U.table(
            ['编号', '栏舍', '类型', '概要', '上报人', '状态', { t: '处置措施' }],
            DATA.DISEASES.map(d => [
              `<span class="num" style="color:var(--accent)">${d.id}</span>`, d.barn,
              d.type === '疑似病例' ? U.badge('疑似病例', 'warn') : d.type === '异常死亡' ? U.badge('异常死亡', 'danger') : U.badge('群体异常', 'info'),
              `<span style="font-size:12px">${d.desc.slice(0, 18)}…</span>`, d.by,
              d.st === '已解除' ? U.badge('已解除', 'ok') : d.st === '已核实' ? U.badge('已核实', 'warn') : U.badge('处置中', 'accent'),
              `<span style="font-size:12px">${d.act}</span>`
            ]), { h: 232 }))}
        </div>
      </div>`;
    }
  };
})();
