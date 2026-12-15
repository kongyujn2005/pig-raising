<template>
  <el-container class="layout">
    <el-header class="layout__header" height="64px">
      <div class="brand">
        <div class="brand__mark">猪</div>
        <div class="brand__text">
          <h1 class="brand__title">智慧养殖环境监控与预警系统</h1>
          <p class="brand__subtitle">统一前端入口 · 基座端口 3000</p>
        </div>
      </div>
      <div class="header-extra">
        <el-tag v-if="currentModule" size="small" type="primary" effect="plain">{{ currentModule }}</el-tag>
        <el-button class="header-extra__btn" size="small" plain @click="router.push('/overview')">系统总览</el-button>
        <span class="header-extra__hint">全组唯一对外前端入口</span>
      </div>
    </el-header>

    <el-container class="layout__body">
      <el-aside width="256px" class="sidebar">
        <div class="sidebar__caption">子系统导航</div>
        <el-menu class="sidebar__menu" :default-active="activeKey" :default-openeds="openeds" unique-opened>
          <el-sub-menu v-for="item in apps" :key="item.name" :index="item.name">
            <template #title>
              <span class="submenu" @click="pickApp(item)">
                <span class="submenu__text">{{ item.title }}</span>
                <el-tag v-if="!item.enabled" size="small" type="info" effect="plain" class="submenu__tag">待接入</el-tag>
              </span>
            </template>
            <el-menu-item
              v-for="(module, index) in item.modules"
              :key="module"
              :index="moduleKey(item, module)"
              @click="pickModule(item, module)"
            >
              <span class="module__index">{{ padIndex(index + 1) }}</span>
              <span class="module__name">{{ module }}</span>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-aside>

      <el-main class="layout__main">
        <div class="stage" :class="{ 'stage--micro': showWujie }">
          <el-result
            v-if="!currentApp"
            icon="info"
            title="请选择左侧子系统"
            sub-title="基座已就绪，六个子系统均已接入，请从左侧选择"
          >
            <template #extra>
              <span class="stage__tip">接入流程见 docs/接入基座指南.md</span>
            </template>
          </el-result>

          <el-result
            v-else-if="!currentApp.enabled"
            icon="info"
            title="该子系统尚未接入"
            sub-title="该子系统尚未接入，接入后在 apps.js 中将 enabled 置为 true"
          >
            <template #extra>
              <span class="stage__tip">目录：{{ currentApp.name }} · 前端 {{ currentApp.port }} · 后端 {{ currentApp.backendPort }} · 库 {{ currentApp.db }}</span>
            </template>
          </el-result>

          <div v-else-if="loadState === 'checking'" class="checking">
            <span class="checking__spinner"></span>
            <p class="checking__text">正在连接子系统 {{ currentApp.title }}…</p>
          </div>

          <el-result v-else-if="loadState === 'offline'" icon="warning" title="子系统未启动，请检查地址" :sub-title="offlineHint">
            <template #extra>
              <el-button type="primary" @click="retry">重试</el-button>
            </template>
          </el-result>

          <WujieVue
            v-else-if="showWujie"
            :key="currentApp.name"
            class="micro"
            :name="currentApp.name"
            :url="currentApp.url"
            :sync="true"
            :alive="true"
            :props="subProps"
            width="100%"
            height="100%"
          />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { apps, findApp } from '../apps'

const route = useRoute()
const router = useRouter()

const currentApp = ref(null)
const currentModule = ref('')
// idle：未选择 / checking：探测地址中 / ready：可加载 / offline：地址不可达
const loadState = ref('idle')
// 防止快速切换子系统时旧探测结果覆盖新状态
let probeToken = 0

const openeds = ref([])

const activeKey = computed(() => {
  if (!currentApp.value) return ''
  if (!currentModule.value) return currentApp.value.name
  return moduleKey(currentApp.value, currentModule.value)
})

const showWujie = computed(() => !!currentApp.value && currentApp.value.enabled && loadState.value === 'ready')

const subProps = computed(() => ({ module: currentModule.value }))

const offlineHint = computed(() => {
  if (!currentApp.value) return ''
  if (!currentApp.value.url) {
    return '该子系统已标记为启用但未填写 url，请组长在 apps.js 中补充前端地址'
  }
  return `请确认子系统前端已启动并可访问：${currentApp.value.url}`
})

function padIndex(index) {
  return String(index).padStart(2, '0')
}

function moduleKey(app, module) {
  return `${app.name}::${module}`
}

/** 探测子系统前端是否可达：服务未启动时 fetch 会抛网络错误，据此判定 */
async function probe(url) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), 4000)
  try {
    await fetch(url, { mode: 'no-cors', cache: 'no-store', signal: controller.signal })
    return true
  } catch (error) {
    return false
  } finally {
    clearTimeout(timer)
  }
}

async function openApp(app, module) {
  currentApp.value = app
  currentModule.value = module || ''
  loadState.value = 'idle'
  if (!app || !app.enabled) return

  const token = ++probeToken
  if (!app.url) {
    loadState.value = 'offline'
    return
  }
  loadState.value = 'checking'
  const reachable = await probe(app.url)
  if (token !== probeToken) return
  loadState.value = reachable ? 'ready' : 'offline'
}

function pickApp(app) {
  router.replace({ query: { app: app.name } })
}

function pickModule(app, module) {
  router.replace({ query: { app: app.name, module } })
}

function retry() {
  openApp(currentApp.value, currentModule.value)
}

function syncFromRoute() {
  const appName = typeof route.query.app === 'string' ? route.query.app : ''
  const app = findApp(appName)
  if (!app) {
    openApp(null, '')
    openeds.value = []
    return
  }
  if (!openeds.value.includes(app.name)) {
    openeds.value = [app.name]
  }
  const rawModule = typeof route.query.module === 'string' ? route.query.module : ''
  openApp(app, app.modules.includes(rawModule) ? rawModule : '')
}

watch(() => route.query, syncFromRoute, { immediate: true })
</script>

<style scoped>
.layout {
  height: 100%;
}

.layout__header {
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

.header-extra {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-extra__hint {
  font-size: 12px;
  color: #9fb3c8;
}

.layout__body {
  height: calc(100% - 64px);
}

.sidebar {
  background: #ffffff;
  border-right: 1px solid #e5e7eb;
  overflow-y: auto;
}

.sidebar__caption {
  padding: 16px 20px 8px;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 1px;
}

.sidebar__menu {
  border-right: none;
}

.sidebar__menu:not(.el-menu--collapse) {
  width: 256px;
}

.submenu {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
}

.submenu__text {
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.submenu__tag {
  flex: none;
}

.module__index {
  margin-right: 8px;
  font-size: 12px;
  color: #b0bccd;
}

.module__name {
  font-size: 13px;
}

.layout__main {
  padding: 16px;
  overflow: hidden;
  background: #f2f4f7;
}

.stage {
  height: 100%;
  background: #ffffff;
  border-radius: 8px;
  border: 1px solid #e8ebf0;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: auto;
}

.stage--micro {
  display: block;
  align-items: stretch;
  overflow: hidden;
}

.stage__tip {
  font-size: 12px;
  color: #94a3b8;
}

.checking {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.checking__spinner {
  width: 28px;
  height: 28px;
  border: 3px solid #dbe4ee;
  border-top-color: #2f9e6d;
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}

.checking__text {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}

.micro {
  width: 100%;
  height: 100%;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
