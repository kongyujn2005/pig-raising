import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/users' },
  {
    path: '/users',
    name: 'users',
    component: () => import('./views/UserList.vue'),
    meta: { title: '人员权限管理' }
  },
  {
    path: '/roles',
    name: 'roles',
    component: () => import('./views/RoleList.vue'),
    meta: { title: '角色定义管理' }
  },
  {
    path: '/logs',
    name: 'logs',
    component: () => import('./views/OperationLog.vue'),
    meta: { title: '操作日志审计' }
  },
  {
    path: '/configs',
    name: 'configs',
    component: () => import('./views/SysConfig.vue'),
    meta: { title: '系统基础配置' }
  },
  {
    path: '/backups',
    name: 'backups',
    component: () => import('./views/BackupRestore.vue'),
    meta: { title: '系统备份与恢复' }
  },
  { path: '/:pathMatch(.*)*', redirect: '/users' }
]

export default createRouter({
  // Wujie 子应用使用 hash 路由，避免与基座路由互相干扰
  history: createWebHashHistory(),
  routes
})
