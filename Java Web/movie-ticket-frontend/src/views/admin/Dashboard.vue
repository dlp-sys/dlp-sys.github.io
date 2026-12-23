<template>
  <div>
    <div class="card-panel">
      <h3>销售概览</h3>
      <el-alert type="warning" :closable="false" show-icon class="demo-alert"
        title="当前展示示例数据；销售统计接口将在核心业务阶段接入，替换 loadStats() 即可" />
      <el-row :gutter="16">
        <el-col v-for="item in statCards" :key="item.label" :xs="24" :sm="12" :md="6">
          <div class="stat-card">
            <div class="stat-label">{{ item.label }}</div>
            <div class="stat-value" :style="{ color: item.color }">{{ item.value }}</div>
          </div>
        </el-col>
      </el-row>
    </div>

    <div class="card-panel chart-panel">
      <h3>近 7 日销售趋势（示例）</h3>
      <div ref="chartRef" class="chart"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const chartRef = ref()
let chart = null

const statCards = [
  { label: '今日订单', value: '128', color: '#e50914' },
  { label: '今日支付金额', value: '¥ 6,420.00', color: '#2563eb' },
  { label: '今日退票金额', value: '¥ 350.00', color: '#059669' },
  { label: '新增用户', value: '24', color: '#d97706' }
]

function renderChart() {
  if (!chartRef.value) return
  chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['支付金额', '订单数'] },
    grid: { left: 50, right: 50, top: 50, bottom: 30 },
    xAxis: {
      type: 'category',
      data: ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
    },
    yAxis: [
      { type: 'value', name: '金额(元)' },
      { type: 'value', name: '订单数' }
    ],
    series: [
      {
        name: '支付金额',
        type: 'line',
        smooth: true,
        data: [4200, 5100, 4800, 6200, 7800, 11200, 9600]
      },
      {
        name: '订单数',
        type: 'bar',
        yAxisIndex: 1,
        data: [82, 96, 91, 118, 145, 210, 182]
      }
    ]
  })
}

function handleResize() {
  chart?.resize()
}

onMounted(() => {
  renderChart()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
h3 { margin: 0 0 16px; font-size: 17px; }
.demo-alert { margin-bottom: 16px; }
.stat-card { padding: 18px; border: 1px solid #eceff3; border-radius: 8px; background: #fafbfc; }
.stat-label { font-size: 13px; color: var(--text-muted); }
.stat-value { margin-top: 8px; font-size: 24px; font-weight: 800; }
.chart-panel { margin-top: 20px; }
.chart { width: 100%; height: 340px; }
</style>
