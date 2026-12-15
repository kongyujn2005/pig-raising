import { createRouter, createWebHashHistory } from 'vue-router'
import Portal from './views/Portal.vue'

// 基座只有一层路由：当前子系统与模块均通过 query 记录（?app=&module=），
// 便于刷新、收藏与复制链接后仍然停留在同一个子系统。
// /overview 为六子系统整合总览页，只做展示与跳转，不加载任何子应用。
const routes = [
  {
    path: '/',
    name: 'portal',
    component: Portal
  },
  {
    path: '/overview',
    name: 'overview',
    component: () => import('./views/Overview.vue')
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
