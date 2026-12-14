<template>
  <el-container class="layout">
    <el-aside width="226px" class="sidebar">
      <div class="logo">
        <div class="logo-icon">
          <el-icon :size="22"><Cpu /></el-icon>
        </div>
        <div class="logo-text">
          <div class="name">智慧养殖预警中心</div>
          <div class="desc">环境监控 · 工单处置</div>
        </div>
      </div>

      <div class="menu-hint">子系统功能</div>
      <el-menu :default-active="activeMenu" router class="menu" background-color="transparent" text-color="#b9c8c1" active-text-color="#ffffff">
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <div class="farm-badge">
          <el-icon><Place /></el-icon>
          <span>智慧养殖系统</span>
        </div>
        <div class="version">预警与工单处置子系统 v1.0</div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <div class="page-title">{{ route.meta.title }}</div>
          <div class="page-sub">{{ route.meta.subtitle }}</div>
        </div>
        <div class="header-right">
          <div class="live">
            <span class="pulse"></span>
            系统运行中
          </div>
          <div class="date">{{ today }}</div>
          <div class="user">
            <div class="avatar">尹</div>
            <div class="user-info">
              <div class="user-name">尹俊皓</div>
              <div class="user-role">系统管理员</div>
            </div>
          </div>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const activeMenu = computed(() => route.path)

const menus = [
  { path: '/dashboard', title: '运行总览', icon: 'DataBoard' },
  { path: '/monitor', title: '实时监测', icon: 'Odometer' },
  { path: '/rules', title: '预警规则', icon: 'SetUp' },
  { path: '/alarms', title: '告警中心', icon: 'Bell' },
  { path: '/orders', title: '工单处置', icon: 'Tickets' },
  { path: '/settings', title: '推送与配置', icon: 'Promotion' }
]

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  weekday: 'long'
})
</script>

<style scoped>
.layout {
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  position: relative;
  display: flex;
  flex-direction: column;
  background: linear-gradient(170deg, #142722 0%, #17392f 55%, #12312a 100%);
  overflow: hidden;
}

.sidebar::after {
  content: '';
  position: absolute;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(47, 158, 110, 0.28), transparent 70%);
  bottom: -60px;
  right: -70px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 22px 18px 18px;
}

.logo-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #38b57f, #1f8b60);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 14px rgba(34, 150, 104, 0.35);
}

.logo-text .name {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.logo-text .desc {
  color: #7fa393;
  font-size: 11px;
  margin-top: 3px;
  letter-spacing: 1px;
}

.menu-hint {
  padding: 6px 22px 8px;
  font-size: 11px;
  letter-spacing: 1.5px;
  color: #5e7f70;
}

.menu {
  border-right: none;
  flex: 1;
  padding: 0 10px;
}

.menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  border-radius: 10px;
  margin-bottom: 4px;
  font-size: 13.5px;
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.06);
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(47, 158, 110, 0.9), rgba(47, 158, 110, 0.55));
  box-shadow: 0 6px 14px rgba(20, 100, 70, 0.35);
}

.sidebar-footer {
  padding: 16px 20px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  position: relative;
  z-index: 1;
}

.farm-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #9fbcae;
}

.version {
  margin-top: 6px;
  font-size: 11px;
  color: #57796a;
}

.header {
  height: 72px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 26px;
  box-shadow: 0 1px 0 #e8eef0;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f382f;
}

.page-sub {
  font-size: 12px;
  color: #8a97a3;
  margin-top: 4px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.live {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: #2f9e6e;
  background: #eaf7f1;
  padding: 5px 12px;
  border-radius: 20px;
}

.pulse {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #2f9e6e;
  box-shadow: 0 0 0 0 rgba(47, 158, 110, 0.6);
  animation: pulse 1.8s infinite;
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(47, 158, 110, 0.5);
  }
  70% {
    box-shadow: 0 0 0 8px rgba(47, 158, 110, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(47, 158, 110, 0);
  }
}

.date {
  font-size: 12px;
  color: #6d7c88;
}

.user {
  display: flex;
  align-items: center;
  gap: 9px;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2f9e6e, #5fc394);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #29323c;
}

.user-role {
  font-size: 11px;
  color: #93a0ab;
}

.main {
  padding: 18px 22px 26px;
  overflow-y: auto;
  background: #f2f5f7;
}
</style>
