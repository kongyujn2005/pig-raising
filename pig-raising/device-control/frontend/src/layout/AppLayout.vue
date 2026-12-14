<template>
  <el-container class="shell">
    <el-aside class="aside" :width="collapsed ? '72px' : '228px'">
      <div class="brand" @click="$router.push('/dashboard')">
        <div class="brand-mark">智</div>
        <div v-show="!collapsed" class="brand-text">
          <b>智牧云</b>
          <span>设备监控 · 联动控制</span>
        </div>
      </div>

      <el-menu
        class="menu"
        :default-active="route.path"
        :default-openeds="['config']"
        :collapse="collapsed"
        :collapse-transition="false"
        router
      >
        <el-menu-item v-for="item in primaryMenus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>
            <span class="menu-title">{{ item.title }}</span>
            <em v-if="item.core" class="core-tag">核心</em>
          </template>
        </el-menu-item>

        <el-sub-menu index="config">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span class="menu-title">配置管理</span>
          </template>
          <el-menu-item v-for="item in configMenus" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>
              <span class="menu-title">{{ item.title }}</span>
            </template>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>

      <div v-show="!collapsed" class="aside-foot">
        <div class="foot-line"><span class="dot ok" />统一设备身份</div>
        <div class="foot-line"><span class="dot ok" />事件驱动机制</div>
        <div class="foot-line"><span class="dot ok" />分级指令仲裁</div>
        <div class="foot-note">边缘网关本地闭环 · 断网可用</div>
      </div>
    </el-aside>

    <el-container class="body">
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="collapsed = !collapsed">
            <Expand v-if="collapsed" />
            <Fold v-else />
          </el-icon>
          <div class="title-wrap">
            <h1>{{ route.meta.title || '设备监控' }}</h1>
            <p>{{ route.meta.desc || '设备监控与联动控制子系统' }}</p>
          </div>
        </div>

        <div class="header-right">
          <div class="chip" :class="store.backendOnline ? 'on' : 'off'">
            <span class="dot" :class="store.backendOnline ? 'ok' : 'bad'" />
            {{ store.backendOnline ? '边缘网关已连接' : '后端未连接' }}
          </div>
          <div class="chip">
            <span class="dot" :class="store.engine?.running ? 'ok' : 'idle'" />
            模拟引擎 {{ store.engine?.running ? '运行中' : '待机' }}
          </div>
          <router-link to="/alarms" class="chip alarm-chip" :class="{ hot: alarmCount > 0 }">
            <el-icon><Bell /></el-icon>
            活跃告警 <b>{{ alarmCount }}</b>
          </router-link>
          <div class="clock mono">{{ now }}</div>
        </div>
      </el-header>

      <el-main class="main" :class="{ fullscreen: route.meta.fullscreen }">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { store, startPolling, stopPolling, activeAlarms } from '../store'

const route = useRoute()
const collapsed = ref(false)
const now = ref('')

const primaryMenus = [
  { path: '/dashboard', title: '综合态势', icon: 'Monitor' },
  { path: '/monitor', title: '在线监测', icon: 'DataLine' },
  { path: '/auto', title: '自动调控', icon: 'Connection', core: true },
  { path: '/alarms', title: '故障告警', icon: 'WarningFilled' },
  { path: '/control', title: '远程控制', icon: 'Pointer' }
]

const configMenus = [
  { path: '/strategy', title: '联动策略', icon: 'Operation' },
  { path: '/devices', title: '设备台账', icon: 'Notebook' },
  { path: '/videos', title: '视频联动', icon: 'VideoCamera' }
]

const alarmCount = computed(() => activeAlarms().length)

let clockTimer = null
function tickClock() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  now.value = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} 周${week} ${p(d.getHours())}:${p(
    d.getMinutes()
  )}:${p(d.getSeconds())}`
}

onMounted(() => {
  tickClock()
  clockTimer = setInterval(tickClock, 1000)
  startPolling(3000)
})

onUnmounted(() => {
  if (clockTimer) clearInterval(clockTimer)
  stopPolling()
})
</script>

<style scoped>
.shell {
  height: 100vh;
  overflow: hidden;
}

.aside {
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0a1b2a 0%, #0b2233 60%, #08202b 100%);
  transition: width 0.18s ease;
  overflow: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 66px;
  padding: 0 16px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.brand-mark {
  flex: none;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #04241f;
  font-weight: 800;
  font-size: 18px;
  background: linear-gradient(135deg, #2dd4bf, #5eead4);
  box-shadow: 0 0 18px rgba(45, 212, 191, 0.35);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  white-space: nowrap;
}

.brand-text b {
  color: #e6fffb;
  font-size: 16px;
  letter-spacing: 1px;
}

.brand-text span {
  color: #6d899b;
  font-size: 10.5px;
  letter-spacing: 0.5px;
}

.menu {
  flex: 1;
  border-right: none;
  padding: 10px 8px;
  background: transparent;
  overflow-y: auto;
  overflow-x: hidden;
}

.menu :deep(.el-menu-item) {
  color: #9db4c4;
  height: 42px;
  line-height: 42px;
  margin-bottom: 4px;
  border-radius: 10px;
}

.menu :deep(.el-menu-item:hover) {
  color: #d9f5f0;
  background: rgba(45, 212, 191, 0.08);
}

.menu :deep(.el-menu-item.is-active) {
  color: #eafffb;
  background: linear-gradient(90deg, rgba(13, 148, 136, 0.55), rgba(13, 148, 136, 0.14));
  box-shadow: inset 2px 0 0 #2dd4bf;
}

.menu :deep(.el-sub-menu__title) {
  color: #9db4c4;
  height: 42px;
  line-height: 42px;
  margin-bottom: 4px;
  border-radius: 10px;
}

.menu :deep(.el-sub-menu__title:hover) {
  color: #d9f5f0;
  background: rgba(45, 212, 191, 0.08);
}

.menu :deep(.el-sub-menu .el-menu-item) {
  height: 38px;
  line-height: 38px;
  padding-left: 46px !important;
  font-size: 13px;
}

.menu-title {
  font-size: 13.5px;
}

.core-tag {
  margin-left: 6px;
  padding: 1px 6px;
  font-size: 10px;
  font-style: normal;
  color: #062e29;
  background: linear-gradient(135deg, #5eead4, #2dd4bf);
  border-radius: 999px;
  vertical-align: 1px;
}

.aside-foot {
  padding: 12px 18px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  color: #7f99aa;
  font-size: 11.5px;
}

.foot-line {
  margin-bottom: 6px;
}

.foot-note {
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px dashed rgba(255, 255, 255, 0.1);
  color: #59798c;
  font-size: 10.5px;
  line-height: 1.5;
}

.body {
  min-width: 0;
  background: var(--bg);
}

.header {
  height: 66px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 20px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.collapse-btn {
  font-size: 20px;
  color: #64748b;
  cursor: pointer;
  padding: 6px;
  border-radius: 8px;
}

.collapse-btn:hover {
  background: #f1f5f9;
  color: var(--brand);
}

.title-wrap h1 {
  margin: 0;
  font-size: 17px;
  letter-spacing: 0.4px;
}

.title-wrap p {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  background: #f6faf9;
  border: 1px solid #e4eeec;
  color: #4b5e70;
  font-size: 12px;
}

.chip.alarm-chip b {
  margin-left: 4px;
  color: var(--danger);
}

.chip.alarm-chip.hot {
  background: #fff1f4;
  border-color: #fecdd6;
  color: #9f1239;
}

.chip img {
  width: 12px;
  height: 12px;
}

.clock {
  font-size: 12px;
  color: #64748b;
  min-width: 190px;
  text-align: right;
}

.main {
  padding: 0;
  overflow-y: auto;
  background: var(--bg);
}

.main.fullscreen {
  background: #071522;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.16s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1280px) {
  .clock {
    display: none;
  }
}
</style>
