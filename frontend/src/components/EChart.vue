<template>
  <div ref="el" class="chart" :class="{ sm: small }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

/**
 * ECharts 轻量封装：统一配色与自适应，避免每个页面重复初始化
 */
const props = defineProps({
  option: { type: Object, required: true },
  small: { type: Boolean, default: false }
})

const el = ref(null)
let chart = null

// 与 design/design-system.md §9 一致：主蓝 → 工装橙 → 墨绿 → 赭黄 → 灰蓝 → 砖红
const PALETTE = ['#27507C', '#E07B39', '#2E7D5B', '#C08A2E', '#4A6B8A', '#B8433A']

/** 柱状图若在柱顶标数值，顶部必须留出空间，否则最高柱的数字会被裁掉 */
function padGrid(option) {
  const series = Array.isArray(option.series) ? option.series : option.series ? [option.series] : []
  const needTop = series.some(
    (s) => s && s.type === 'bar' && s.label && s.label.show && s.label.position === 'top'
  )
  if (!needTop) return option
  const grid = Array.isArray(option.grid) ? option.grid[0] : option.grid || {}
  if ((grid.top || 0) >= 24) return option
  const next = { ...grid, top: 24 }
  return { ...option, grid: Array.isArray(option.grid) ? [next] : next }
}

function render() {
  if (!chart) return
  chart.setOption(
    {
      color: PALETTE,
      textStyle: { fontFamily: 'PingFang SC, Microsoft YaHei, sans-serif', fontSize: 12 },
      ...padGrid(props.option)
    },
    true
  )
}

function resize() {
  chart && chart.resize()
}

onMounted(() => {
  chart = echarts.init(el.value)
  render()
  window.addEventListener('resize', resize)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart && chart.dispose()
  chart = null
})
</script>
