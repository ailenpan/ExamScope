<template>
  <section class="view fade-in dashboard-view">
    <div class="view-title">
      <div>
        <p>数据看板</p>
        <h2>管理端核心数据概览</h2>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="metric-grid">
      <article v-for="card in cards" :key="card.label" class="metric-card">
        <component :is="card.icon" class="metric-icon" />
        <span>{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
      </article>
    </div>

    <div class="insight-band dashboard-band">
      <div>
        <span class="pulse-dot"></span>
        <p>数据链路状态</p>
        <h3>Spring Boot 聚合业务数据，管理端实时刷新展示。</h3>
      </div>
      <el-tag effect="dark" color="#19a7a8">ONLINE</el-tag>
    </div>

    <div class="chart-section">
      <article
        v-for="panel in chartPanels"
        :key="panel.key"
        :class="['chart-card', { 'chart-card--wide': panel.wide }]"
      >
        <header class="chart-head">
          <div>
            <p>{{ panel.kicker }}</p>
            <h3>{{ panel.title }}</h3>
          </div>
          <span>{{ panel.badge }}</span>
        </header>
        <div v-if="panel.hasData" :ref="(el) => setChartRef(panel.key, el)" class="chart-box"></div>
        <div v-else class="chart-empty">暂无数据</div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import * as echarts from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { BookOpen, Megaphone, School, Users } from 'lucide-vue-next'
import { dashboard } from '../api'

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const loading = ref(false)
const stats = ref({
  schoolCount: 0,
  majorCount: 0,
  adjustmentCount: 0,
  userCount: 0,
  schoolRegionStats: [],
  majorYearStats: [],
  studyTypeStats: [],
  adjustmentPublishStats: [],
  scoreLineTrend: [],
  admissionScoreBuckets: []
})

const chartEls = new Map()
const chartInstances = new Map()

const cards = computed(() => [
  { label: '院校', value: stats.value.schoolCount || 0, icon: School },
  { label: '专业目录', value: stats.value.majorCount || 0, icon: BookOpen },
  { label: '调剂信息', value: stats.value.adjustmentCount || 0, icon: Megaphone },
  { label: '用户账号', value: stats.value.userCount || 0, icon: Users }
])

const chartPanels = computed(() => {
  return [
    chartPanel('schoolRegionStats', '院校数据', '院校地区分布', '地区', barOption(rows('schoolRegionStats'), '#19a7a8'), true),
    chartPanel('majorYearStats', '专业数据', '专业年份分布', '年份', lineOption(rows('majorYearStats'), '#f59e0b')),
    chartPanel('studyTypeStats', '培养方式', '学习方式分布', '专业', ringOption(rows('studyTypeStats'))),
    chartPanel('adjustmentPublishStats', '调剂运营', '调剂发布状态', '状态', ringOption(rows('adjustmentPublishStats'), ['#19a7a8', '#f59e0b', '#94a3b8'])),
    chartPanel('admissionScoreBuckets', '拟录取', '录取分数区间', '人数', barOption(rows('admissionScoreBuckets'), '#f97316')),
    chartPanel('scoreLineTrend', '分数线', '分数线趋势', '平均分', lineOption(rows('scoreLineTrend'), '#2563eb'), true)
  ]
})

function chartPanel(key, kicker, title, badge, option, wide = false) {
  return {
    key,
    kicker,
    title,
    badge,
    wide,
    hasData: rows(key).length > 0,
    option
  }
}

function rows(key) {
  const value = stats.value[key]
  return Array.isArray(value) ? value : []
}

function axisNames(data) {
  return data.map((item) => item.name)
}

function seriesData(data) {
  return data.map((item) => ({
    value: Number(item.value || 0),
    name: item.name,
    majors: Array.isArray(item.majors) ? item.majors : []
  }))
}

function majorLabel(item) {
  return item?.name || [item?.majorCode, item?.majorName].filter(Boolean).join(' ') || '未关联专业'
}

function formatScore(value) {
  return value == null || value === '' ? '-' : value
}

function shortText(value, max = 10) {
  const text = String(value || '')
  return text.length > max ? `${text.slice(0, max)}…` : text
}

function topMajorLabel(majors) {
  return majors?.length ? shortText(majorLabel(majors[0]), 12) : ''
}

function majorTooltip(majors) {
  if (!majors?.length) {
    return ''
  }
  const lines = majors.map((item) => {
    const metric = item.avgScoreLine != null
      ? `均线 ${formatScore(item.avgScoreLine)}`
      : `均分 ${formatScore(item.avgScore)}，${formatScore(item.minScore)}-${formatScore(item.maxScore)}`
    return `<br/>${majorLabel(item)}：${metric}，样本 ${item.sampleCount || 0}`
  })
  return `<br/><span style="color:#8a96a3">相关专业</span>${lines.join('')}`
}

function axisTooltip(params) {
  const list = Array.isArray(params) ? params : [params]
  return list.map((item) => {
    const marker = item.marker || ''
    const base = `${marker}${item.name}：${formatScore(item.value)}`
    return `${base}${majorTooltip(item.data?.majors)}`
  }).join('<br/>')
}

function baseTextStyle() {
  return {
    color: '#5f6d78',
    fontFamily: 'system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif'
  }
}

function barOption(data, color) {
  return {
    color: [color],
    tooltip: { trigger: 'axis', formatter: axisTooltip },
    grid: { left: 16, right: 16, top: 44, bottom: 12, containLabel: true },
    xAxis: {
      type: 'category',
      data: axisNames(data),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#d8e0e5' } },
      axisLabel: { color: '#66737d' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef2f4' } },
      axisLabel: { color: '#66737d' }
    },
    textStyle: baseTextStyle(),
    series: [
      {
        type: 'bar',
        data: seriesData(data),
        barMaxWidth: 34,
        label: {
          show: true,
          position: 'top',
          color: '#53616c',
          fontSize: 11,
          formatter: (params) => topMajorLabel(params.data?.majors)
        },
        itemStyle: { borderRadius: [8, 8, 0, 0] }
      }
    ]
  }
}

function lineOption(data, color) {
  return {
    color: [color],
    tooltip: { trigger: 'axis', formatter: axisTooltip },
    grid: { left: 16, right: 20, top: 44, bottom: 12, containLabel: true },
    xAxis: {
      type: 'category',
      data: axisNames(data),
      boundaryGap: false,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#d8e0e5' } },
      axisLabel: { color: '#66737d' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef2f4' } },
      axisLabel: { color: '#66737d' }
    },
    textStyle: baseTextStyle(),
    series: [
      {
        type: 'line',
        data: seriesData(data),
        smooth: true,
        symbolSize: 8,
        label: {
          show: true,
          position: 'top',
          color: '#53616c',
          fontSize: 11,
          formatter: (params) => topMajorLabel(params.data?.majors)
        },
        lineStyle: { width: 3 },
        areaStyle: { opacity: 0.12 }
      }
    ]
  }
}

function ringOption(data, colors = ['#19a7a8', '#f59e0b', '#2563eb', '#7c3aed', '#94a3b8']) {
  return {
    color: colors,
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#66737d' }
    },
    textStyle: baseTextStyle(),
    series: [
      {
        type: 'pie',
        radius: ['48%', '72%'],
        center: ['50%', '42%'],
        avoidLabelOverlap: true,
        label: { formatter: '{b}', color: '#53616c' },
        data
      }
    ]
  }
}

function setChartRef(key, el) {
  if (el) {
    chartEls.set(key, el)
  } else {
    chartEls.delete(key)
  }
}

function renderCharts() {
  chartPanels.value.forEach((panel) => {
    if (!panel.hasData) {
      const oldChart = chartInstances.get(panel.key)
      if (oldChart) {
        oldChart.dispose()
        chartInstances.delete(panel.key)
      }
      return
    }
    const el = chartEls.get(panel.key)
    if (!el) {
      return
    }
    const chart = chartInstances.get(panel.key) || echarts.init(el)
    chartInstances.set(panel.key, chart)
    chart.setOption(panel.option, true)
  })
}

function resizeCharts() {
  chartInstances.forEach((chart) => chart.resize())
}

async function load() {
  loading.value = true
  try {
    stats.value = {
      ...stats.value,
      ...(await dashboard())
    }
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  chartInstances.forEach((chart) => chart.dispose())
  chartInstances.clear()
})
</script>

<style scoped>
.dashboard-view {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.dashboard-band {
  margin-top: 0;
}

.chart-section {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.chart-card {
  min-height: 360px;
  padding: 22px;
  border: 1px solid rgba(15, 23, 42, 0.06);
  border-radius: 20px;
  background:
    linear-gradient(135deg, rgba(25, 167, 168, 0.08), rgba(255, 255, 255, 0) 40%),
    #fff;
  box-shadow: 0 18px 45px rgba(16, 24, 40, 0.08);
}

.chart-card--wide {
  grid-column: span 2;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.chart-head p,
.chart-head h3 {
  margin: 0;
}

.chart-head p {
  color: #19a7a8;
  font-size: 12px;
  font-weight: 900;
}

.chart-head h3 {
  margin-top: 4px;
  color: #101828;
  font-size: 20px;
}

.chart-head span {
  flex: 0 0 auto;
  padding: 6px 12px;
  border-radius: 999px;
  background: #eef8f8;
  color: #0f8f90;
  font-size: 12px;
  font-weight: 800;
}

.chart-box {
  height: 280px;
  margin-top: 18px;
}

.chart-empty {
  height: 280px;
  margin-top: 18px;
  display: grid;
  place-items: center;
  border: 1px dashed #d8e0e5;
  border-radius: 16px;
  color: #8a96a3;
  background: rgba(248, 250, 252, 0.72);
  font-weight: 700;
}

@media (max-width: 960px) {
  .chart-section {
    grid-template-columns: 1fr;
  }

  .chart-card--wide {
    grid-column: auto;
  }
}
</style>
