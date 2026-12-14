import { createRouter, createWebHashHistory } from 'vue-router'
import Layout from '../layout/index.vue'

const routes = [
  {
    path: '/',
    component: Layout,
    children: [
      { path: '', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '首页看板' } },
      { path: 'barn', name: 'Barn', component: () => import('../views/barn/index.vue'), meta: { title: '养殖栏舍管理' } },
      { path: 'zone', name: 'Zone', component: () => import('../views/zone/index.vue'), meta: { title: '栏舍分区管理' } },
      { path: 'livestock', name: 'Livestock', component: () => import('../views/livestock/index.vue'), meta: { title: '畜禽档案管理' } },
      { path: 'feeding', name: 'Feeding', component: () => import('../views/feeding/index.vue'), meta: { title: '饲喂管理' } },
      { path: 'iot', name: 'Iot', component: () => import('../views/iot/index.vue'), meta: { title: '环境监测' } },
      { path: 'water', name: 'Water', component: () => import('../views/water/index.vue'), meta: { title: '饮水监测' } },
      { path: 'health', name: 'Health', component: () => import('../views/health/index.vue'), meta: { title: '养殖健康分析' } },
      { path: 'disease', name: 'Disease', component: () => import('../views/disease/index.vue'), meta: { title: '疫病异常上报' } }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
