<template>
  <div class="app-layout">
    <aside class="sidebar">
      <div class="logo">
        <div class="logo-badge">畜</div>
        <div class="logo-text">
          <h1>智慧养殖</h1>
          <span>业务管理平台</span>
        </div>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#14352a"
        text-color="#a9c2b3"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
      <div class="sidebar-footer">养殖业务管理子系统 v1.0.0</div>
    </aside>

    <div class="main-wrap">
      <header class="topbar">
        <div class="crumb">
          <span class="crumb-home">养殖业务管理</span>
          <span class="crumb-sep">/</span>
          <span class="crumb-current">{{ route.meta.title }}</span>
        </div>
        <div class="topbar-right">
          <span class="today">{{ today }}</span>
          <el-avatar :size="30" class="avatar">管</el-avatar>
          <span class="user">管理员</span>
        </div>
      </header>
      <main class="main">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const menus = [
  { path: '/', title: '首页看板', icon: 'HomeFilled' },
  { path: '/barn', title: '养殖栏舍管理', icon: 'OfficeBuilding' },
  { path: '/zone', title: '栏舍分区管理', icon: 'Grid' },
  { path: '/livestock', title: '畜禽档案管理', icon: 'Tickets' },
  { path: '/feeding', title: '饲喂管理', icon: 'Dish' },
  { path: '/iot', title: '环境监测', icon: 'Monitor' },
  { path: '/water', title: '饮水监测', icon: 'Odometer' },
  { path: '/health', title: '养殖健康分析', icon: 'TrendCharts' },
  { path: '/disease', title: '疫病异常上报', icon: 'FirstAidKit' }
]

const today = computed(() => {
  const now = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六']
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} 周${week[now.getDay()]}`
})
</script>

<style scoped>
.app-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #14352a;
  display: flex;
  flex-direction: column;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 18px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-badge {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3fb271, #2f9e5f);
  color: #fff;
  font-weight: 700;
  font-size: 19px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-text h1 {
  margin: 0;
  font-size: 16px;
  color: #ffffff;
  font-weight: 600;
  letter-spacing: 1px;
}

.logo-text span {
  font-size: 11px;
  color: #8fae9d;
  letter-spacing: 1px;
}

.menu {
  border-right: none;
  flex: 1;
  padding-top: 8px;
}

.menu :deep(.el-menu-item) {
  height: 46px;
  line-height: 46px;
  margin: 2px 10px;
  border-radius: 8px;
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2f9e5f, #37a86a);
  color: #fff;
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(47, 158, 95, 0.25);
}

.sidebar-footer {
  padding: 14px 18px;
  font-size: 11px;
  color: #6f8d7d;
}

.main-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 58px;
  flex-shrink: 0;
  background: #fff;
  border-bottom: 1px solid var(--app-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
}

.crumb {
  font-size: 13px;
  color: #98a69d;
}

.crumb-sep {
  margin: 0 8px;
  color: #c8d2cb;
}

.crumb-current {
  color: #2c3d33;
  font-weight: 500;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #7d8b82;
}

.avatar {
  background: #2f9e5f;
  font-size: 13px;
}

.user {
  color: #3a4a40;
}

.main {
  flex: 1;
  overflow-y: auto;
}
</style>
