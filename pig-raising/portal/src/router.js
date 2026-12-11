import { createRouter, createWebHashHistory } from 'vue-router'
import Portal from './views/Portal.vue'

// 基座只有一层路由：当前子系统与模块均通过 query 记录（?app=&module=），
// 便于刷新、收藏与复制链接后仍然停留在同一个子系统。
const routes = [
  {
    path: '/',
    name: 'portal',
    component: Portal
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
