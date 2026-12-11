import { createApp, h } from 'vue'
import { RouterView } from 'vue-router'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import WujieVue from 'wujie-vue3'
import router from './router'

// 基座无额外布局层，根组件直接渲染路由出口（Portal.vue）
const app = createApp({ render: () => h(RouterView) })

app.use(ElementPlus, { locale: zhCn })
app.use(WujieVue)
app.use(router)
app.mount('#app')
