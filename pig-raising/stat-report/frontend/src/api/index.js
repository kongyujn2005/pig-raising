/**
 * 统一请求封装。
 *
 * 约定：前端只通过 /api 前缀访问后端（开发态由 vite.config.js 的 proxy 转发到 8105，
 * 生产态由基座或 nginx 反向代理），页面里不写后端绝对地址。
 */
const BASE = '/api'

export async function request(path, options = {}) {
  const res = await fetch(BASE + path, {
    headers: { 'Content-Type': 'application/json' },
    ...options
  })
  if (!res.ok) {
    throw new Error(`HTTP ${res.status}`)
  }
  const body = await res.json()
  // 后端统一响应结构：{ code, message, data }
  if (body.code !== 200) {
    throw new Error(body.message || '接口返回失败')
  }
  return body.data
}
