<template>
  <router-view />
</template>

<script setup>
import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'

// 基座二级菜单下发的中文模块名 → 本子系统路由（多个模块可指向同一页面）
const MODULE_ROUTE = {
  异常预警判定: '/rules',
  告警等级划分: '/rules',
  多渠道告警推送: '/settings',
  告警日志记录: '/alarms',
  预警工单创建: '/orders',
  工单分派流转: '/orders',
  工单闭环处置: '/orders'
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
