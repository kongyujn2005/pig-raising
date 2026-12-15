<template>
  <div class="overview">
    <el-header class="ov-header" height="64px">
      <div class="brand">
        <div class="brand__mark">猪</div>
        <div class="brand__text">
          <h1 class="brand__title">智慧养殖环境监控与预警系统 · 系统总览</h1>
          <p class="brand__subtitle">六个子系统统一入口 · 基座端口 3000</p>
        </div>
      </div>
      <div class="ov-header__actions">
        <el-button size="small" plain @click="refresh">重新检测</el-button>
        <el-button size="small" type="success" @click="backToPortal">返回工作台</el-button>
      </div>
    </el-header>

    <el-main class="ov-main">
      <section class="ov-stats">
        <div class="stat-card">
          <div class="stat-card__value">{{ apps.length }}</div>
          <div class="stat-card__label">业务子系统</div>
        </div>
        <div class="stat-card">
          <div class="stat-card__value">{{ moduleCount }}</div>
          <div class="stat-card__label">功能模块</div>
        </div>
        <div class="stat-card">
          <div class="stat-card__value">{{ onlineCount }} / {{ apps.length }}</div>
          <div class="stat-card__label">前端在线</div>
        </div>
        <div class="stat-card">
          <div class="stat-card__value">{{ roles.length }}</div>
          <div class="stat-card__label">系统角色（{{ enabledRoleCount }} 个启用）</div>
        </div>
      </section>

      <section class="ov-section">
        <div class="ov-section__head">
          <h2>子系统集成视图</h2>
          <span class="ov-section__desc">点击卡片直接进入对应子系统；在线状态为基座对各子系统前端端口的实时探测结果</span>
        </div>
        <div class="app-grid">
          <div v-for="app in apps" :key="app.name" class="app-card" @click="openApp(app)">
            <div class="app-card__top">
              <div class="app-card__title">{{ app.title }}</div>
              <span class="status" :class="`status--${status[app.name] || 'checking'}`">
                {{ statusText[status[app.name] || 'checking'] }}
              </span>
            </div>
            <div class="app-card__owner">{{ meta[app.name].owner }}<span class="app-card__github">{{ meta[app.name].github }}</span></div>
            <div class="app-card__ports">
              <span>前端 {{ app.port }}</span>
              <span>后端 {{ app.backendPort }}</span>
              <span>库 {{ app.db }}</span>
            </div>
            <div class="app-card__modules">
              <span v-for="module in app.modules" :key="module" class="module-chip">{{ module }}</span>
            </div>
            <div class="app-card__foot">共 {{ app.modules.length }} 个模块 · 点击进入</div>
          </div>
        </div>
      </section>

      <section class="ov-section">
        <div class="ov-section__head">
          <h2>业务闭环链路</h2>
          <span class="ov-section__desc">从环境采集到报表归档的主流程，每一步均落到具体子系统</span>
        </div>
        <div class="flow">
          <div v-for="(step, index) in flow" :key="step.title" class="flow__item">
            <div class="flow__index">{{ String(index + 1).padStart(2, '0') }}</div>
            <div class="flow__title">{{ step.title }}</div>
            <div class="flow__owner">{{ step.owner }}</div>
            <div class="flow__desc">{{ step.desc }}</div>
            <div v-if="index < flow.length - 1" class="flow__arrow">→</div>
          </div>
        </div>
      </section>

      <section class="ov-section">
        <div class="ov-section__head">
          <h2>角色与权限矩阵</h2>
          <span class="ov-section__desc">与 system-base 的 sys_role 表一致：5 个角色，其中只读访客当前为停用状态</span>
        </div>
        <div class="table-wrap">
          <table class="matrix">
            <thead>
              <tr>
                <th class="matrix__role">角色</th>
                <th v-for="cap in capabilities" :key="cap">{{ cap }}</th>
                <th class="matrix__state">状态</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="role in roles" :key="role.code">
                <td class="matrix__role">
                  <div class="matrix__role-name">{{ role.name }}</div>
                  <div class="matrix__role-code">{{ role.code }}</div>
                  <div class="matrix__role-desc">{{ role.desc }}</div>
                </td>
                <td v-for="(level, index) in role.levels" :key="index">
                  <span class="level" :class="`level--${level}`">{{ levelText[level] }}</span>
                </td>
                <td class="matrix__state">
                  <span class="status" :class="role.enabled ? 'status--online' : 'status--offline'">
                    {{ role.enabled ? '启用' : '停用' }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="ov-section">
        <div class="ov-section__head">
          <h2>数据与部署约定</h2>
          <span class="ov-section__desc">全组统一的端口、库与隔离规则，详见 docs/端口分配表.md</span>
        </div>
        <div class="rules">
          <div class="rule">
            <div class="rule__title">前端入口</div>
            <div class="rule__body">基座固定 3000，子系统前端 3101–3106，基座以 Wujie 微应用方式加载，子应用不重复实现导航。</div>
          </div>
          <div class="rule">
            <div class="rule__title">后端接口</div>
            <div class="rule__body">Spring Boot 8101–8106，统一 context-path 为 /api，控制器不重复添加 /api 前缀。</div>
          </div>
          <div class="rule">
            <div class="rule__title">MySQL</div>
            <div class="rule__body">共用同一实例，每个子系统独立建库（env_monitor / alert_workorder / device_control / farm_business / stat_report / system_base）。</div>
          </div>
          <div class="rule">
            <div class="rule__title">Redis</div>
            <div class="rule__body">共用实例并按 db 号隔离，db0 保留给基座与公共缓存，db1–db6 与六个子系统一一对应。</div>
          </div>
        </div>
      </section>
    </el-main>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { apps } from '../apps'

const router = useRouter()

// 子系统负责人与仓库账号（仅用于总览展示，不改动 apps.js 注册表）
const meta = {
  'env-monitor': { owner: '刘杞', github: '@yuan123-12' },
  'alert-workorder': { owner: '尹俊皓', github: '@kama-beep' },
  'device-control': { owner: '刘志怡', github: '@Liu-zhiyi-sys' },
  'farm-business': { owner: '李程辉', github: '@lichenghui2005' },
  'stat-report': { owner: '陶玮', github: '@cantebiopsicosocial-pixel' },
  'system-base': { owner: '孔昱瑾', github: '@kongyujn2005' }
}

const moduleCount = computed(() => apps.reduce((total, app) => total + app.modules.length, 0))

const status = reactive({})
const statusText = { checking: '检测中', online: '在线', offline: '未启动' }
const onlineCount = ref(0)

async function probe(url) {
  if (!url) return false
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), 3000)
  try {
    await fetch(url, { mode: 'no-cors', cache: 'no-store', signal: controller.signal })
    return true
  } catch (error) {
    return false
  } finally {
    clearTimeout(timer)
  }
}

async function refresh() {
  apps.forEach((app) => {
    status[app.name] = 'checking'
  })
  onlineCount.value = 0
  const results = await Promise.all(
    apps.map(async (app) => ({ name: app.name, ok: await probe(app.url) }))
  )
  results.forEach((item) => {
    status[item.name] = item.ok ? 'online' : 'offline'
  })
  onlineCount.value = results.filter((item) => item.ok).length
}

function openApp(app) {
  router.push({ path: '/', query: { app: app.name } })
}

function backToPortal() {
  router.push('/')
}

// 业务闭环：采集 → 判定 → 预警 → 推送 → 工单 → 联动 → 归档报表
const flow = [
  { title: '环境采集', owner: '环境感知与数据采集', desc: '传感器通信对接、数据清洗与历史存储' },
  { title: '阈值判定', owner: '环境感知与数据采集', desc: '阈值参数与模板管理，输出越界判定' },
  { title: '异常预警', owner: '预警告警与工单处置', desc: '异常预警判定与告警等级划分' },
  { title: '告警推送', owner: '预警告警与工单处置', desc: '多渠道推送与告警日志留痕' },
  { title: '工单处置', owner: '预警告警与工单处置', desc: '工单创建、分派流转与闭环验收' },
  { title: '设备联动', owner: '设备监控与联动控制', desc: '自动调控与远程控制，执行结果回传' },
  { title: '归档报表', owner: '养殖业务管理 / 数据统计与报表分析', desc: '栏舍档案归档、环境趋势与告警统计' }
]

// 角色定义与权限取自 system-base/sql/init.sql 的 sys_role 表
const capabilities = ['人员权限管理', '角色定义管理', '操作日志审计', '系统基础配置', '系统备份与恢复']
const levelText = { full: '全部', write: '读写', read: '只读', export: '查看+导出', backup: '备份恢复', none: '无' }

const roles = [
  {
    code: 'ADMIN',
    name: '超级管理员',
    desc: '拥有全部菜单与数据权限，仅限场长与信息化负责人使用',
    enabled: true,
    levels: ['full', 'full', 'export', 'write', 'full']
  },
  {
    code: 'FARM_MGR',
    name: '养殖场长',
    desc: '管理本场人员、角色与系统配置，可执行备份与恢复',
    enabled: true,
    levels: ['full', 'read', 'export', 'write', 'full']
  },
  {
    code: 'OPERATOR',
    name: '值班操作员',
    desc: '仅可查看人员与日志，允许查看配置并执行日常手动备份',
    enabled: true,
    levels: ['read', 'read', 'export', 'read', 'backup']
  },
  {
    code: 'AUDITOR',
    name: '审计专员',
    desc: '只读查看人员、角色与操作日志，支持日志导出留档',
    enabled: true,
    levels: ['read', 'read', 'export', 'read', 'none']
  },
  {
    code: 'VIEWER',
    name: '只读访客',
    desc: '演示账号专用，仅浏览列表，不可做任何写操作',
    enabled: false,
    levels: ['read', 'read', 'read', 'read', 'none']
  }
]

const enabledRoleCount = computed(() => roles.filter((role) => role.enabled).length)

onMounted(refresh)
</script>

<style scoped>
.overview {
  min-height: 100vh;
  background: #f2f4f7;
}

.ov-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #12263f;
  color: #ffffff;
  padding: 0 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand__mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: #2f9e6d;
  color: #ffffff;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand__title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}

.brand__subtitle {
  margin: 2px 0 0;
  font-size: 12px;
  color: #9fb3c8;
}

.ov-header__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.ov-main {
  padding: 20px 24px 32px;
  max-width: 1360px;
  margin: 0 auto;
}

.ov-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.stat-card {
  background: #ffffff;
  border: 1px solid #e8ebf0;
  border-radius: 8px;
  padding: 18px 20px;
}

.stat-card__value {
  font-size: 26px;
  font-weight: 600;
  color: #12263f;
  line-height: 1.2;
}

.stat-card__label {
  margin-top: 6px;
  font-size: 12px;
  color: #7c8798;
}

.ov-section {
  background: #ffffff;
  border: 1px solid #e8ebf0;
  border-radius: 8px;
  padding: 20px 22px 22px;
  margin-bottom: 20px;
}

.ov-section__head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.ov-section__head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}

.ov-section__desc {
  font-size: 12px;
  color: #94a3b8;
}

.app-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.app-card {
  border: 1px solid #e8ebf0;
  border-radius: 8px;
  padding: 16px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, transform 0.2s;
  background: #ffffff;
}

.app-card:hover {
  border-color: #2f9e6d;
  box-shadow: 0 8px 20px rgba(18, 38, 63, 0.08);
  transform: translateY(-2px);
}

.app-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.app-card__title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.app-card__owner {
  margin-top: 8px;
  font-size: 12px;
  color: #5d6b7c;
  display: flex;
  align-items: center;
  gap: 6px;
}

.app-card__github {
  color: #a3aebb;
  font-size: 11px;
}

.app-card__ports {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 10px;
  font-size: 12px;
  color: #64748b;
}

.app-card__modules {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}

.module-chip {
  font-size: 11px;
  color: #2f6b52;
  background: #eef7f2;
  border: 1px solid #d6ecdf;
  border-radius: 10px;
  padding: 2px 8px;
}

.app-card__foot {
  margin-top: 12px;
  font-size: 11px;
  color: #94a3b8;
}

.status {
  flex: none;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  border: 1px solid transparent;
}

.status--checking {
  color: #64748b;
  background: #f1f5f9;
  border-color: #e2e8f0;
}

.status--online {
  color: #1f7a52;
  background: #eaf7f1;
  border-color: #cbe9db;
}

.status--offline {
  color: #a3402f;
  background: #fdf0ee;
  border-color: #f4d6d1;
}

.flow {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 10px;
}

.flow__item {
  position: relative;
  border: 1px solid #e8ebf0;
  border-radius: 8px;
  padding: 14px 12px;
  background: #fbfcfe;
}

.flow__index {
  font-size: 11px;
  color: #b0bccd;
}

.flow__title {
  margin-top: 4px;
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
}

.flow__owner {
  margin-top: 4px;
  font-size: 11px;
  color: #2f9e6d;
}

.flow__desc {
  margin-top: 6px;
  font-size: 11px;
  color: #8a97a3;
  line-height: 1.6;
}

.flow__arrow {
  position: absolute;
  right: -9px;
  top: 50%;
  transform: translateY(-50%);
  color: #b7c3d0;
  font-size: 14px;
  background: #ffffff;
  z-index: 1;
}

.table-wrap {
  overflow-x: auto;
}

.matrix {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.matrix th,
.matrix td {
  border-bottom: 1px solid #eef1f5;
  padding: 12px 10px;
  text-align: center;
  vertical-align: middle;
}

.matrix thead th {
  color: #64748b;
  font-weight: 500;
  background: #f8fafc;
}

.matrix__role {
  text-align: left !important;
  min-width: 220px;
}

.matrix__role-name {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}

.matrix__role-code {
  margin-top: 2px;
  font-size: 11px;
  color: #a3aebb;
}

.matrix__role-desc {
  margin-top: 4px;
  font-size: 11px;
  color: #8a97a3;
  line-height: 1.5;
}

.level {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  border: 1px solid transparent;
}

.level--full {
  color: #1f7a52;
  background: #eaf7f1;
  border-color: #cbe9db;
}

.level--write,
.level--backup {
  color: #1d5f8f;
  background: #eaf3fb;
  border-color: #cfe3f5;
}

.level--export {
  color: #8a6d1f;
  background: #fdf7e8;
  border-color: #f2e4bf;
}

.level--read {
  color: #64748b;
  background: #f1f5f9;
  border-color: #e2e8f0;
}

.level--none {
  color: #a3aebb;
  background: #fafbfc;
  border-color: #eef1f5;
}

.rules {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.rule {
  border: 1px solid #eef1f5;
  border-radius: 8px;
  padding: 14px 16px;
  background: #fbfcfe;
}

.rule__title {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}

.rule__body {
  margin-top: 6px;
  font-size: 12px;
  color: #64748b;
  line-height: 1.7;
}

@media (max-width: 1200px) {
  .app-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .flow {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .ov-stats,
  .rules {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .app-grid,
  .flow {
    grid-template-columns: repeat(1, minmax(0, 1fr));
  }

  .flow__arrow {
    display: none;
  }
}
</style>
