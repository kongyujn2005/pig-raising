// 数据访问层：页面只依赖这里的方法名，内部统一请求后端 /api 真实接口
// 请求实例的响应拦截器已返回 response.data，即后端统一返回体 { code, message, data }
import request from './index'
// 菜单权限树后端暂无接口（无 /roles/menus），暂时继续使用本地静态定义
import * as mock from '../mock/system'

// 页面一次拿全量列表，后端单页上限 200
const PAGE_SIZE = 200

// 后端 code !== 200 时抛出 message，页面已有 try/catch 直接复用
async function unwrap(promise) {
  const res = await promise
  if (!res || res.code !== 200) {
    throw new Error((res && res.message) || '接口请求失败')
  }
  return res.data
}

// 列表接口返回纯数组，分页接口返回 { total, rows }，这里统一取数组
function toRows(data) {
  if (Array.isArray(data)) return data
  return data && Array.isArray(data.rows) ? data.rows : []
}

// 去掉空字符串 / null / undefined，避免后端把空串当筛选条件
function clean(params) {
  const result = {}
  Object.keys(params).forEach((key) => {
    const value = params[key]
    if (value !== '' && value !== null && value !== undefined) result[key] = value
  })
  return result
}

function now() {
  const date = new Date()
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(
    date.getMinutes()
  )}:${pad(date.getSeconds())}`
}

// 页面用 — 占位未登录时间，后端新增用户时该字段为 null
function withUserDefaults(row) {
  if (!row) return row
  return { ...row, roleName: row.roleName || '未分配', lastLoginTime: row.lastLoginTime || '—' }
}

// ------------------------------ 人员权限管理 ------------------------------

// GET /users 返回 { total, rows }，页面按数组使用，这里只取 rows
export async function fetchUsers(query = {}) {
  const data = await unwrap(
    request.get('/users', {
      params: clean({
        keyword: (query.keyword || '').trim(),
        roleId: query.roleId,
        status: query.status,
        pageNum: 1,
        pageSize: PAGE_SIZE
      })
    })
  )
  return toRows(data).map(withUserDefaults)
}

export async function createUser(payload) {
  return withUserDefaults(await unwrap(request.post('/users', payload)))
}

export async function updateUser(id, payload) {
  return withUserDefaults(await unwrap(request.put(`/users/${id}`, payload)))
}

export async function updateUserStatus(id, status) {
  return withUserDefaults(await unwrap(request.put(`/users/${id}/status`, { status })))
}

// PUT /users/{id}/password 的 data 直接是新密码字符串，页面取 data.password
export async function resetUserPassword(id) {
  const password = await unwrap(request.put(`/users/${id}/password`))
  return { password }
}

// ------------------------------ 角色定义管理 ------------------------------

// GET /roles 返回纯数组，且已带 menuCount（按 menuKeys 统计）
export async function fetchRoles() {
  return toRows(await unwrap(request.get('/roles')))
}

// 后端暂无菜单树接口，继续用本地 menuTree；后端补充 /roles/menus 后改为 request.get('/roles/menus')
export async function fetchMenuTree() {
  return mock.menuTree
}

export async function createRole(payload) {
  return unwrap(request.post('/roles', payload))
}

export async function updateRole(id, payload) {
  return unwrap(request.put(`/roles/${id}`, payload))
}

export async function updateRoleStatus(id, status) {
  return unwrap(request.put(`/roles/${id}/status`, { status }))
}

// ------------------------------ 操作日志审计 ------------------------------

// GET /logs 返回 { total, rows }，页面直接用 total + rows 做前端分页
export async function fetchLogs(query = {}) {
  const [beginTime, endTime] = query.range || []
  const data = await unwrap(
    request.get('/logs', {
      params: clean({
        operator: (query.operator || '').trim(),
        actionType: query.actionType,
        beginTime,
        endTime,
        pageNum: 1,
        pageSize: PAGE_SIZE
      })
    })
  )
  return { total: (data && data.total) || 0, rows: toRows(data) }
}

// ------------------------------ 系统基础配置 ------------------------------

// GET /configs 返回纯数组
export async function fetchConfigs() {
  return toRows(await unwrap(request.get('/configs')))
}

// PUT /configs 批量保存，后端只返回 { updated }，补上页面提示用的 savedAt
export async function saveConfigs(items) {
  const data = await unwrap(
    request.put(
      '/configs',
      items.map((item) => ({ id: item.id, configValue: item.configValue }))
    )
  )
  return { updated: (data && data.updated) || 0, savedAt: now() }
}

// ------------------------------ 系统备份与恢复 ------------------------------

// GET /backups 返回纯数组，字段 fileName / fileSize / backupType / status / restoredAt 与页面一致
export async function fetchBackups() {
  return toRows(await unwrap(request.get('/backups')))
}

export async function createBackup() {
  return unwrap(request.post('/backups', { backupType: '手动' }))
}

export async function restoreBackup(id) {
  return unwrap(request.put(`/backups/${id}/restore`))
}

export async function deleteBackup(id) {
  await unwrap(request.delete(`/backups/${id}`))
  return { id }
}
