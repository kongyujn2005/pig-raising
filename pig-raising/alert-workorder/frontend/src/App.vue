<template>
  <el-container class="shell">
    <el-header class="shell__header" height="52px">
      <div class="shell__brand">
        <span class="shell__dot"></span>
        <span>预警告警与工单处置</span>
        <el-tag size="small" type="success" effect="plain">alert-workorder</el-tag>
      </div>
      <div class="shell__meta">
        <span>前端 3102</span>
        <el-divider direction="vertical" />
        <span>后端 8102</span>
        <el-divider direction="vertical" />
        <span>库 alert_workorder</span>
      </div>
    </el-header>
    <el-container class="shell__body">
      <el-aside width="188px" class="shell__aside">
        <el-menu :default-active="activePath" router class="shell__menu">
          <el-menu-item v-for="item in MODULES" :key="item.key" :index="item.path">
            {{ item.title }}
          </el-menu-item>
        </el-menu>
      </el-aside>
      <el-main class="shell__main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MODULES } from './modules'

const route = useRoute()
const router = useRouter()

const activePath = computed(() => route.path)

// 基座点击二级菜单时通过 props 下发模块名，这里把中文模块名映射到本子应用路由
function syncFromBase() {
  const props = window.$wujie && window.$wujie.props
  const moduleName = props && props.module
  if (!moduleName) return
  const target = MODULES.find((item) => item.title === moduleName)
  if (target && route.path !== target.path) {
    router.replace(target.path)
  }
}

// Wujie 保活模式下 props 更新不会触发组件重建，用轻量轮询感知基座下发的模块名
let timer = null
onMounted(() => {
  syncFromBase()
  timer = window.setInterval(syncFromBase, 400)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.shell {
  height: 100%;
}

.shell__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-bottom: 1px solid #e5e7eb;
  padding: 0 20px;
}

.shell__brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
}

.shell__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #2f9e6d;
}

.shell__meta {
  font-size: 12px;
  color: #6b7280;
  display: flex;
  align-items: center;
}

.shell__body {
  height: calc(100% - 52px);
}

.shell__aside {
  background: #ffffff;
  border-right: 1px solid #e5e7eb;
}

.shell__menu {
  border-right: none;
}

.shell__main {
  padding: 0;
  background: #f5f7fa;
  overflow: auto;
}
</style>
