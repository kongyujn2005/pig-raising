// 数据访问层：页面只依赖这里的方法名，后端就绪后只需把实现换成 request.get/post
// 当前返回演示数据，保证前端可独立运行、可被基座直接加载
import * as mock from '../mock/system'

const delay = (data) => new Promise((resolve) => setTimeout(() => resolve(data), 160))

function now() {
  return new Date().toLocaleString('zh-CN', { hour12: false })
}

// 内存演示数据：后端未就绪时在内存中模拟增删改，刷新页面即还原为 mock 初始值
const userStore = JSON.parse(JSON.stringify(mock.users))
const roleStore = JSON.parse(JSON.stringify(mock.roles))
const logStore = JSON.parse(JSON.stringify(mock.logs))
const configStore = JSON.parse(JSON.stringify(mock.configs))
const backupStore = JSON.parse(JSON.stringify(mock.backups))

function roleNameOf(roleId) {
  const role = roleStore.find((item) => item.id === roleId)
  return role ? role.roleName : '未分配'
}

function menuCountOf(menuKeys) {
  return menuKeys ? menuKeys.split(',').filter((key) => key).length : 0
}

// ------------------------------ 人员权限管理 ------------------------------

export function fetchUsers(query = {}) {
  // TODO 接入后端：return request.get('/users', { params: { keyword, roleId, status, pageNum, pageSize } })
  const keyword = (query.keyword || '').trim()
  const rows = userStore.filter((row) => {
    if (keyword && !row.username.includes(keyword) && !row.realName.includes(keyword) && !row.phone.includes(keyword)) {
      return false
    }
    if (query.roleId && row.roleId !== query.roleId) return false
    if (query.status !== '' && query.status !== null && query.status !== undefined && row.status !== query.status) return false
    return true
  })
  return delay(rows.map((row) => ({ ...row, roleName: roleNameOf(row.roleId) })))
}

export function createUser(payload) {
  // TODO 接入后端：return request.post('/users', payload)
  const row = {
    id: Date.now(),
    status: 1,
    lastLoginTime: '—',
    createdAt: now(),
    ...payload
  }
  userStore.unshift(row)
  return delay({ ...row, roleName: roleNameOf(row.roleId) })
}

export function updateUser(id, payload) {
  // TODO 接入后端：return request.put(`/users/${id}`, payload)
  const row = userStore.find((item) => item.id === id)
  if (row) Object.assign(row, payload)
  return delay(row ? { ...row, roleName: roleNameOf(row.roleId) } : null)
}

export function updateUserStatus(id, status) {
  // TODO 接入后端：return request.put(`/users/${id}/status`, { status })
  const row = userStore.find((item) => item.id === id)
  if (row) row.status = status
  return delay(row ? { ...row, roleName: roleNameOf(row.roleId) } : null)
}

export function resetUserPassword(id) {
  // TODO 接入后端：return request.put(`/users/${id}/password`)
  const row = userStore.find((item) => item.id === id)
  return delay({ username: row ? row.username : '', password: 'Pig@2026', resetAt: now() })
}

// ------------------------------ 角色定义管理 ------------------------------

export function fetchRoles() {
  // TODO 接入后端：return request.get('/roles')
  return delay(roleStore.map((row) => ({ ...row, menuCount: menuCountOf(row.menuKeys) })))
}

export function fetchMenuTree() {
  // TODO 接入后端：菜单树当前由前端维护（mock/system.js 的 menuTree），后端补充 /roles/menus 后改为 request.get('/roles/menus')
  return delay(mock.menuTree)
}

export function createRole(payload) {
  // TODO 接入后端：return request.post('/roles', payload)
  const row = { id: Date.now(), status: 1, createdAt: now(), ...payload }
  roleStore.unshift(row)
  return delay({ ...row, menuCount: menuCountOf(row.menuKeys) })
}

export function updateRole(id, payload) {
  // TODO 接入后端：return request.put(`/roles/${id}`, payload)
  const row = roleStore.find((item) => item.id === id)
  if (row) Object.assign(row, payload)
  return delay(row ? { ...row, menuCount: menuCountOf(row.menuKeys) } : null)
}

export function updateRoleStatus(id, status) {
  // TODO 接入后端：return request.put(`/roles/${id}/status`, { status })
  const row = roleStore.find((item) => item.id === id)
  if (row) row.status = status
  return delay(row ? { ...row, menuCount: menuCountOf(row.menuKeys) } : null)
}

// ------------------------------ 操作日志审计 ------------------------------

export function fetchLogs(query = {}) {
  // TODO 接入后端：return request.get('/logs', { params: { operator, actionType, beginTime, endTime, pageNum, pageSize } })
  const [start, end] = query.range || []
  const operator = (query.operator || '').trim()
  const rows = logStore.filter((row) => {
    if (operator && !row.operator.includes(operator)) return false
    if (query.actionType && row.actionType !== query.actionType) return false
    if (start && row.createdAt < start) return false
    if (end && row.createdAt > end) return false
    return true
  })
  return delay({ total: rows.length, rows })
}

// ------------------------------ 系统基础配置 ------------------------------

export function fetchConfigs() {
  // TODO 接入后端：return request.get('/configs')
  return delay(configStore.map((row) => ({ ...row })))
}

export function saveConfigs(items) {
  // TODO 接入后端：return request.put('/configs', items.map((item) => ({ id: item.id, configValue: item.configValue })))
  items.forEach((item) => {
    const row = configStore.find((config) => config.id === item.id)
    if (row) {
      row.configValue = item.configValue
      row.updatedBy = '王建军'
      row.updatedAt = now()
    }
  })
  return delay({ updated: items.length, savedAt: now() })
}

// ------------------------------ 系统备份与恢复 ------------------------------

export function fetchBackups() {
  // TODO 接入后端：return request.get('/backups')
  return delay(backupStore.map((row) => ({ ...row })))
}

export function createBackup() {
  // TODO 接入后端：return request.post('/backups', { backupType: '手动' })
  const stamp = new Date()
    .toLocaleString('zh-CN', { hour12: false })
    .replace(/[^\d]/g, '')
    .slice(0, 14)
  const row = {
    id: Date.now(),
    fileName: `system_base_${stamp}.sql`,
    fileSize: 134742016 + (Date.now() % 1000000),
    backupType: '手动',
    status: '成功',
    operator: '王建军',
    remark: '控制台手动触发的全量备份',
    createdAt: now(),
    restoredAt: null
  }
  backupStore.unshift(row)
  return delay({ ...row })
}

export function restoreBackup(id) {
  // TODO 接入后端：return request.put(`/backups/${id}/restore`)
  const row = backupStore.find((item) => item.id === id)
  if (row) {
    row.restoredAt = now()
    row.status = '成功'
  }
  return delay(row ? { ...row } : null)
}

export function deleteBackup(id) {
  // TODO 接入后端：return request.delete(`/backups/${id}`)
  const index = backupStore.findIndex((item) => item.id === id)
  if (index >= 0) backupStore.splice(index, 1)
  return delay({ id })
}
