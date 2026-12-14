<template>
  <div ref="el" class="base-chart" :style="{ height }" />
</template>

<script setup>
/**
 * ECharts 容器组件：负责实例创建、配置更新与容器尺寸自适应，
 * 页面中只需传入 option 即可（图表配置由各页面自己组织）。
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { PALETTE } from '../utils/theme'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '320px' }
})

const el = ref(null)
let chart = null
let ro = null

onMounted(() => {
  chart = echarts.init(el.value, null, { renderer: 'canvas' })
  chart.setOption({ color: PALETTE, ...props.option }, true)
  ro = new ResizeObserver(() => chart && chart.resize())
  ro.observe(el.value)
})

watch(
  () => props.option,
  (v) => {
    if (chart && v) chart.setOption({ color: PALETTE, ...v }, true)
  },
  { deep: true }
)

onBeforeUnmount(() => {
  ro && ro.disconnect()
  chart && chart.dispose()
  chart = null
})
</script>

<style scoped>
.base-chart {
  width: 100%;
}
</style>
