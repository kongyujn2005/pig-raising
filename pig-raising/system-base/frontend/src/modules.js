// 本子系统模块清单：顺序与 portal/src/apps.js 中 system-base.modules 一致
export const MODULES = [
  { key: 'users', title: '人员权限管理', path: '/users' },
  { key: 'roles', title: '角色定义管理', path: '/roles' },
  { key: 'logs', title: '操作日志审计', path: '/logs' },
  { key: 'configs', title: '系统基础配置', path: '/configs' },
  { key: 'backups', title: '系统备份与恢复', path: '/backups' }
]
