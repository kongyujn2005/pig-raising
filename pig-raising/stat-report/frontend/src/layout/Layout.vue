<template>
  <el-container class="layout">
    <el-aside width="216px" class="aside">
      <div class="logo">
        <el-icon :size="22"><Cpu /></el-icon>
        <div>
          <div class="logo-title">{{ APP.shortName }}</div>
          <div class="logo-sub">{{ APP.subTitle }}</div>
        </div>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#1d2733"
        text-color="#c0c8d2"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>生产看板</span>
        </el-menu-item>

        <el-sub-menu index="base">
          <template #title><el-icon><OfficeBuilding /></el-icon><span>基础数据</span></template>
          <el-menu-item index="/base/workshop">车间管理</el-menu-item>
          <el-menu-item index="/base/line">产线管理</el-menu-item>
          <el-menu-item index="/base/device">设备台账</el-menu-item>
          <el-menu-item index="/base/process">工序管理</el-menu-item>
          <el-menu-item index="/base/material">物料管理</el-menu-item>
          <el-menu-item index="/base/warehouse">仓库管理</el-menu-item>
          <el-menu-item index="/base/route">工艺路线</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="order">
          <template #title><el-icon><Document /></el-icon><span>订单管理</span></template>
          <el-menu-item index="/order/customer">客户管理</el-menu-item>
          <el-menu-item index="/order/sales">销售订单</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="work">
          <template #title><el-icon><SetUp /></el-icon><span>生产执行</span></template>
          <el-menu-item index="/work/order">生产工单</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="device">
          <template #title><el-icon><Monitor /></el-icon><span>设备与采集</span></template>
          <el-menu-item index="/device/monitor">设备监控</el-menu-item>
          <el-menu-item index="/device/alarm">异常报警</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="quality">
          <template #title><el-icon><CircleCheck /></el-icon><span>质量管理</span></template>
          <el-menu-item index="/quality/inspection">质量检验</el-menu-item>
          <el-menu-item index="/quality/trace">质量溯源</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="stock">
          <template #title><el-icon><Box /></el-icon><span>库存管理</span></template>
          <el-menu-item index="/stock/inventory">库存查询</el-menu-item>
          <el-menu-item index="/stock/batch">物料批次</el-menu-item>
          <el-menu-item index="/stock/txn">出入库流水</el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/report/index">
          <el-icon><TrendCharts /></el-icon><span>统计报表</span>
        </el-menu-item>

        <el-menu-item v-if="userStore.isAdmin" index="/system/user">
          <el-icon><User /></el-icon><span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ pageTitle }}</div>
        <div class="header-right">
          <el-tooltip content="未处理的设备报警" placement="bottom">
            <el-badge :value="alarmCount" :hidden="alarmCount === 0" class="alarm-badge">
              <el-button :icon="Bell" circle @click="goAlarm" />
            </el-badge>
          </el-tooltip>
          <el-tag size="small" type="info" style="margin: 0 12px">{{ userStore.roleName }}</el-tag>
          <el-dropdown @command="onCommand">
            <span class="user-name">
              <el-icon><Avatar /></el-icon>
              {{ (userStore.user && userStore.user.realName) || '未登录' }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="refresh">刷新基础数据</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import { useDictStore } from '../store/dict'
import { deviceApi } from '../api'
import { APP } from '../config'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const dictStore = useDictStore()
const alarmCount = ref(0)
let timer = null

const pageTitle = computed(() => route.meta.title || '生产看板')
const activeMenu = computed(() => route.path)

async function loadAlarmCount () {
  try {
    const res = await deviceApi.unhandledCount()
    alarmCount.value = res.data || 0
  } catch (e) {
    alarmCount.value = 0
  }
}

function goAlarm () {
  router.push('/device/alarm')
}

function onCommand (command) {
  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  } else if (command === 'refresh') {
    dictStore.loadAll(true).then(() => ElMessage.success('基础数据已刷新'))
  }
}

onMounted(async () => {
  if (!userStore.user) {
    try {
      await userStore.loadMe()
    } catch (e) {
      // 登录态失效由 axios 拦截器统一跳转
    }
  }
  await dictStore.loadAll(true)
  await loadAlarmCount()
  timer = setInterval(loadAlarmCount, 15000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: #1d2733;
  overflow-y: auto;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 16px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-title {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.logo-sub {
  font-size: 11px;
  color: #7f8b99;
  letter-spacing: 0.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 150px;
}

.menu {
  border-right: none;
}

.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  height: 56px;
  padding: 0 20px;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-name {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  font-size: 14px;
  color: #303133;
}

.main {
  padding: 16px;
  background: #f0f2f5;
  overflow-y: auto;
}

.alarm-badge {
  margin-right: 4px;
}
</style>
