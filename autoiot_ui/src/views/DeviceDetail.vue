<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchDevice, fetchDeviceBandwidth, type DeviceVO, type DeviceBandwidthVO } from '@/api/device'

const route = useRoute()
const router = useRouter()
const device = ref<DeviceVO>()
const records = ref<DeviceBandwidthVO[]>([])
const loading = ref(false)
const failed = ref(false)
const today = () => new Intl.DateTimeFormat('en-CA', {
  timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit'
}).format(new Date())
const date = ref(today())
const days = computed(() => {
  const start = new Date(today() + 'T00:00:00+08:00').getTime()
  return Array.from({ length: 7 }, (_, i) => new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit'
  }).format(new Date(start - i * 86400000)))
})
let requestId = 0
async function load() {
  const current = ++requestId
  loading.value = true
  failed.value = false
  records.value = []
  try {
    const id = String(route.params.id)
    const [info, data] = await Promise.all([fetchDevice(id), fetchDeviceBandwidth(id, date.value)])
    if (current !== requestId) return
    device.value = info.data
    records.value = data.data
  } catch {
    if (current === requestId) {
      device.value = undefined
      failed.value = true
    }
  } finally {
    if (current === requestId) loading.value = false
  }
}
const max = computed(() => Math.max(1, ...records.value.map(p => Number(p.uploadSpeed))))
const points = computed(() => records.value.map(p => {
  const value = Number(p.uploadSpeed)
  const time = new Date(p.collectTime.replace(' ', 'T') + '+08:00').getTime()
  const start = new Date(date.value + 'T00:00:00+08:00').getTime()
  return { ...p, time, x: 64 + (time - start) / 86400000 * 896, y: 270 - value / max.value * 230 }
}))
const segments = computed(() => {
  const groups: string[][] = []
  points.value.forEach((p, i) => {
    if (!i || p.time - points.value[i - 1]!.time > 300000) groups.push([])
    groups[groups.length - 1]!.push(p.x + ',' + p.y)
  })
  return groups.map(g => g.join(' '))
})
onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-button @click="device?.deviceProjectId ? router.push('/project-device/' + device.deviceProjectId) : router.push('/device')">返回设备列表</el-button>
      <h2 class="page-title">设备详情</h2>
    </div>
    <div v-if="device" class="card">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="设备 SN">{{ device.deviceSn }}</el-descriptions-item>
        <el-descriptions-item label="MAC">{{ device.deviceMac || '—' }}</el-descriptions-item>
        <el-descriptions-item label="Agent版本">{{ device.agentVersion || '未知' }}</el-descriptions-item>
        <el-descriptions-item label="设备类型">{{ device.deviceTypeName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="所属项目">{{ device.deviceProjectName || '未绑定' }}</el-descriptions-item>
        <el-descriptions-item label="在线状态">{{ device.onlineStatus === 1 ? '在线' : device.onlineStatus === 0 ? '离线' : '未知' }}</el-descriptions-item>
        <el-descriptions-item label="最后在线时间">{{ device.lastOnlineTime || '—' }}</el-descriptions-item>
      </el-descriptions>
    </div>
    <div v-loading="loading" class="card bandwidth-card">
      <div class="toolbar">
        <h3>上传带宽</h3>
        <el-select v-model="date" aria-label="查询日期" style="width: 170px" @change="load">
          <el-option v-for="day in days" :key="day" :label="day" :value="day" />
        </el-select>
        <el-button :disabled="loading" @click="load">刷新</el-button>
      </div>
      <p class="form-tip">北京时间 · 单日记录 · 单位 Mbps · 缺失采样显示为断点</p>
      <el-result v-if="failed" icon="error" title="设备详情加载失败" sub-title="请检查权限或稍后重试">
        <template #extra><el-button @click="load">重试</el-button></template>
      </el-result>
      <el-empty v-else-if="!loading && !records.length" description="该日期暂无带宽记录" />
      <svg v-else-if="records.length" viewBox="0 0 1000 320" role="img" aria-label="设备单日上传带宽折线图" class="bandwidth-chart">
        <g v-for="i in 5" :key="i">
          <line x1="64" x2="960" :y1="270 - (i - 1) * 57.5" :y2="270 - (i - 1) * 57.5" stroke="#e5e7eb" />
          <text x="56" :y="274 - (i - 1) * 57.5" text-anchor="end">{{ (max * (i - 1) / 4).toFixed(1) }}</text>
        </g>
        <polyline v-for="(segment, i) in segments" :key="i" :points="segment" fill="none" stroke="#409eff" stroke-width="2" />
        <circle v-for="(p, i) in points" :key="i" :cx="p.x" :cy="p.y" r="3" fill="#409eff">
          <title>{{ p.collectTime }} · {{ p.uploadSpeed }} Mbps</title>
        </circle>
        <text v-for="(label, i) in ['00:00', '06:00', '12:00', '18:00', '24:00']" :key="label" :x="64 + i * 224" y="300" text-anchor="middle">{{ label }}</text>
      </svg>
    </div>
  </div>
</template>

<style scoped>
.bandwidth-card { margin-top: 20px; }
.bandwidth-chart { width: 100%; min-height: 240px; }
.bandwidth-chart text { font-size: 13px; fill: #606266; }
</style>
