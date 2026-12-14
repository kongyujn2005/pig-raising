/** ECharts 统一主题片段，保证各页面图表风格一致 */

export const PALETTE = ['#14a06b', '#2f7fe0', '#f5a524', '#f25c54', '#8b5cf6', '#00b8d9', '#0ea5a4', '#d97706']

export const TEXT_COLOR = '#5c7484'
export const LABEL_COLOR = '#8aa0ae'

export const axisLine = { lineStyle: { color: '#e6ecf2' } }
export const splitLine = { lineStyle: { color: '#eef2f6', type: 'dashed' } }

export function baseTooltip(extra = {}) {
  return {
    trigger: 'axis',
    backgroundColor: 'rgba(255,255,255,0.98)',
    borderColor: '#e3e9ef',
    borderWidth: 1,
    padding: [10, 14],
    textStyle: { color: '#25414f', fontSize: 12 },
    extraCssText: 'box-shadow:0 10px 28px rgba(13,43,38,.14);border-radius:10px;',
    axisPointer: { type: 'line', lineStyle: { color: '#c8d6e0', type: 'dashed' } },
    ...extra
  }
}

export function itemTooltip(extra = {}) {
  return baseTooltip({ trigger: 'item', axisPointer: null, ...extra })
}

export const grid = { left: 10, right: 20, top: 46, bottom: 6, containLabel: true }

export const legendStyle = {
  top: 6,
  right: 8,
  icon: 'roundRect',
  itemWidth: 10,
  itemHeight: 10,
  itemGap: 16,
  textStyle: { color: TEXT_COLOR, fontSize: 12 }
}

export const catAxis = (data, extra = {}) => ({
  type: 'category',
  data,
  axisLine,
  axisTick: { show: false },
  axisLabel: { color: LABEL_COLOR, fontSize: 11 },
  ...extra
})

export const valAxis = (extra = {}) => ({
  type: 'value',
  axisLine: { show: false },
  axisTick: { show: false },
  splitLine,
  axisLabel: { color: LABEL_COLOR, fontSize: 11 },
  ...extra
})

/** 面积渐变，用于趋势类折线 */
export function areaGradient(color, from = 0.28) {
  return {
    type: 'linear',
    x: 0,
    y: 0,
    x2: 0,
    y2: 1,
    colorStops: [
      { offset: 0, color: hex2rgba(color, from) },
      { offset: 1, color: hex2rgba(color, 0.02) }
    ]
  }
}

export function hex2rgba(hex, alpha = 1) {
  const h = hex.replace('#', '')
  const n = parseInt(h.length === 3 ? h.split('').map((c) => c + c).join('') : h, 16)
  return `rgba(${(n >> 16) & 255}, ${(n >> 8) & 255}, ${n & 255}, ${alpha})`
}

/** 常用的平滑折线系列 */
export function smoothLine(name, data, color, opt = {}) {
  return {
    name,
    type: 'line',
    data,
    smooth: true,
    symbol: 'none',
    lineStyle: { width: 2, color },
    itemStyle: { color },
    emphasis: { focus: 'series' },
    ...opt
  }
}
