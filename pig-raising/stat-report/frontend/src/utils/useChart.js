import * as echarts from 'echarts'

/** 轻量 ECharts 封装：setOption / resize / dispose */
export function useChart (elRef) {
  let chart = null

  function render (option) {
    if (!elRef.value) return
    if (!chart) {
      chart = echarts.init(elRef.value)
    }
    chart.setOption(option, true)
  }

  function resize () {
    if (chart) chart.resize()
  }

  function dispose () {
    if (chart) {
      chart.dispose()
      chart = null
    }
  }

  return { render, resize, dispose }
}

export const PALETTE = ['#1f6feb', '#00b96b', '#faad14', '#f5222d', '#722ed1', '#13c2c2', '#eb2f96']
