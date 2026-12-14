<template>
  <!-- 原型宿主容器：登录页 + 应用框架由原型模块渲染 -->
  <div ref="host" class="prototype-host"></div>
</template>

<script>
import shell from './prototype/shell.js'
import { MODULES } from './modules'
import { preloadApiData } from './api/env'

// 基座二级菜单中文模块名 → 子应用内部视图 key
const TITLE_TO_VIEW = {}
MODULES.forEach((item) => { TITLE_TO_VIEW[item.title] = item.view })

// 兼容演示版的 hash 深链：#/sensor-link 等 → 内部视图
const PATH_TO_VIEW = {}
MODULES.forEach((item) => { PATH_TO_VIEW[item.path] = item.view })

export default {
  name: 'App',
  mounted() {
    // 注入原型页面外壳并启动原型应用
    this.$refs.host.innerHTML = shell
    window.App.init()

    const wujie = window.$wujie
    const embedded = !!(wujie && wujie.props)

    // 深链兼容：地址带 #/realtime 等演示版路由时直接落到对应模块
    const hash = window.location.hash || ''
    const deepLink = PATH_TO_VIEW[hash.replace('#', '')]

    if (embedded) {
      // 基座内无需登录页，直接以演示账号进入
      window.App.quickLogin('admin', '刘杞')
      if (wujie.props.module && TITLE_TO_VIEW[wujie.props.module]) {
        setTimeout(() => window.App.go(TITLE_TO_VIEW[wujie.props.module]), 800)
      } else if (deepLink) {
        setTimeout(() => window.App.go(deepLink), 800)
      }
    } else if (deepLink) {
      // 独立运行也支持深链：登录后落到对应模块
      setTimeout(() => window.App.go(deepLink), 900)
    }

    // 预取后端数据（超时自动回退内置演示数据），到达后刷新当前视图
    preloadApiData().then((api) => {
      window.API_DATA = api
      const hasData = Object.keys(api).some((key) => api[key])
      if (hasData && window.App.current) {
        window.App.go(window.App.current())
      }
      if (embedded) {
        this.startModuleSync()
      }
    })
  },
  beforeUnmount() {
    if (this._syncTimer) clearInterval(this._syncTimer)
  },
  methods: {
    // 基座点击二级菜单时通过 props.module 下发中文模块名。
    // Wujie 保活模式下 props 更新不会触发组件重建，用轻量轮询感知；
    // 只在基座下发的模块名发生变化时导航，避免覆盖用户在子应用内的手动切换。
    startModuleSync() {
      let lastModule = window.$wujie && window.$wujie.props ? window.$wujie.props.module : null
      this._syncTimer = setInterval(() => {
        const props = window.$wujie && window.$wujie.props
        if (!props || !props.module) return
        if (props.module === lastModule) return
        lastModule = props.module
        const view = TITLE_TO_VIEW[props.module]
        if (view && window.App.current && window.App.current() !== view) {
          window.App.go(view)
        }
      }, 400)
    }
  }
}
</script>

<style scoped>
.prototype-host {
  width: 100%;
  height: 100vh;
}
</style>
