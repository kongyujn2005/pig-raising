// 统一数据访问层：前端页面不直接写死后端地址，统一走 /api 前缀
// · 独立运行（3101）：由 vite proxy 把 /api 转发到 8101
// · 嵌入基座（3000）：由基座代理转发
// · 后端未启动时接口请求超时，页面自动回退到内置演示数据（window.DATA）
const TIMEOUT = 2500

function timeout(ms) {
  return new Promise((resolve, reject) => {
    setTimeout(() => reject(new Error('timeout')), ms)
  })
}

async function get(url) {
  const response = await Promise.race([
    fetch(url, { headers: { Accept: 'application/json' } }),
    timeout(TIMEOUT)
  ])
  if (!response.ok) {
    throw new Error('HTTP ' + response.status)
  }
  const body = await response.json()
  if (body.code !== 0) {
    throw new Error(body.message || '业务失败')
  }
  return body.data
}

async function safeGet(url) {
  try {
    return await get(url)
  } catch (error) {
    console.warn('[env-monitor] 接口暂不可用，回退演示数据:', url, error.message)
    return null
  }
}

/**
 * 预取七模块数据并挂到 window.API_DATA（键与视图层约定一致）：
 * gateways / sensors / tasks / cleanRules / realtime / thresholds / templates / history
 * 全部失败时 API_DATA 中对应键为 null，视图层回退 window.DATA 静态演示数据。
 */
export async function preloadApiData() {
  const [gateways, sensors, tasks, cleanRules, realtime, thresholds, templates, history] =
    await Promise.all([
      safeGet('/api/gateway/list'),
      safeGet('/api/sensor/list'),
      safeGet('/api/collect/tasks'),
      safeGet('/api/clean/rules'),
      safeGet('/api/env/realtime'),
      safeGet('/api/threshold/list'),
      safeGet('/api/threshold/templates'),
      safeGet('/api/env/history?barn=A1&hours=24')
    ])
  return { gateways, sensors, tasks, cleanRules, realtime, thresholds, templates, history }
}

export default { preloadApiData }
