<template>
  <router-view />
</template>

<script setup>
import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'

// 基座二级菜单下发的中文模块名 → 本子系统路由
const MODULE_ROUTE = {
  养殖栏舍管理: '/barn',
  栏舍分区管理: '/zone',
  畜禽档案管理: '/livestock',
  饲喂管理: '/feeding',
  饮水监测: '/water',
  养殖健康分析: '/health',
  疫病异常上报: '/disease'
}

const router = useRouter()
let timer = null

function syncModule(moduleName) {
  const path = MODULE_ROUTE[moduleName]
  if (!path) return
  if (router.currentRoute.value.path === path) return
  router.replace(path).catch(() => {})
}

// 基座以 Wujie 保活方式加载，复用实例时 props 更新不会重建组件，因此轮询感知变化；
// 仅在基座下发的模块名发生变化时导航，不干扰用户在子系统内的手动切换。
onMounted(() => {
  const wujie = window.$wujie
  if (!wujie || !wujie.props) return
  let lastModule = wujie.props.module
  syncModule(lastModule)
  timer = setInterval(() => {
    const props = window.$wujie && window.$wujie.props
    if (!props || props.module === lastModule) return
    lastModule = props.module
    syncModule(lastModule)
  }, 400)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>
