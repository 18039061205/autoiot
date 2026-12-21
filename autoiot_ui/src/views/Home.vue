<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { fetchProjectStats, fetchUserCount, type ProjectStats } from '@/api/stats'
import { fetchProjectOptions, type ProjectOptionVO } from '@/api/project'
import { fetchUsers, type UserVO } from '@/api/user'
import PageHeader from '@/components/PageHeader.vue'

const router = useRouter()
const store = useUserStore()
const userCount = ref(0)
const projectStats = ref<ProjectStats>({ projectCount: 0, deviceCount: 0, onlineCount: 0 })
const recentUsers = ref<UserVO[]>([])
const projects = ref<ProjectOptionVO[]>([])
const selectedProjectId = ref(localStorage.getItem('autoiot_project_id') || '')
const refreshing = ref(false)
const dashboardSynced = ref(false)

const onlineRate = computed(() => {
  if (!projectStats.value.deviceCount) {
    return 0
  }
  return Math.round((projectStats.value.onlineCount / projectStats.value.deviceCount) * 100)
})

const onlineRingStyle = computed(() => {
  const angle = Math.max(0, Math.min(onlineRate.value, 100)) * 3.6
  return {
    background: `conic-gradient(from -90deg, #61c8ff 0deg, #8e7dff ${angle}deg, rgba(255,255,255,.13) ${angle}deg 360deg)`
  }
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayLabel = new Intl.DateTimeFormat('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'long'
}).format(new Date())

function saveCurrentProject(projectId: string) {
  if (projectId) {
    localStorage.setItem('autoiot_project_id', projectId)
  } else {
    localStorage.removeItem('autoiot_project_id')
  }
}

async function loadDashboard() {
  if (!store.isAdmin && store.hasProjectAccess) {
    void router.replace('/project')
    return
  }
  refreshing.value = true
  dashboardSynced.value = false
  try {
    const options = await fetchProjectOptions()
    projects.value = options.data
    if (!store.isAdmin && projects.value.length === 1) {
      selectedProjectId.value = projects.value[0].id
      saveCurrentProject(selectedProjectId.value)
    }
    if (selectedProjectId.value && !projects.value.some((item) => item.id === selectedProjectId.value)) {
      selectedProjectId.value = ''
      saveCurrentProject('')
    }
    if (store.isAdmin) {
      const [users, stats, list] = await Promise.all([
        fetchUserCount(),
        fetchProjectStats(),
        fetchUsers({ pageNum: 1, pageSize: 5 })
      ])
      userCount.value = users.data
      projectStats.value = stats.data
      recentUsers.value = list.data.records
      dashboardSynced.value = true
    }
  } catch {
    // 指标获取失败时保持上一次数据
  } finally {
    refreshing.value = false
  }
}

onMounted(loadDashboard)
</script>

<template>
  <div class="dashboard-page">
    <template v-if="store.isAdmin">
      <PageHeader
        eyebrow="CONTROL CENTER"
        title="工作台"
        description="从一个安静的视角，掌握项目中的人、设备与每一次连接。"
      >
        <el-button class="soft-button" :loading="refreshing" @click="loadDashboard">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </PageHeader>

      <section class="overview-hero">
        <div class="hero-aurora hero-aurora-one"></div>
        <div class="hero-aurora hero-aurora-two"></div>
        <div class="hero-copy">
          <span class="hero-date">{{ todayLabel }}</span>
          <h2>{{ greeting }}，{{ store.displayName }}</h2>
          <p>当前共有 {{ projectStats.projectCount }} 个项目，{{ projectStats.onlineCount }} 台设备处于正常状态。</p>
          <div class="hero-actions">
            <el-button class="hero-primary" @click="router.push('/project')">
              浏览项目
              <el-icon><Right /></el-icon>
            </el-button>
            <el-button class="hero-ghost" @click="router.push('/device')">
              查看设备
            </el-button>
          </div>
        </div>

        <div class="hero-signal">
          <div class="signal-ring" :style="onlineRingStyle">
            <div class="signal-ring-core">
              <strong>{{ onlineRate }}<small>%</small></strong>
              <span>设备正常率</span>
            </div>
          </div>
          <div class="signal-caption">
            <span><i class="live-dot"></i> 设备状态概览</span>
            <strong>Overview</strong>
          </div>
        </div>
      </section>

      <section class="metric-grid">
        <article class="metric-card metric-blue">
          <div class="metric-icon"><el-icon><User /></el-icon></div>
          <div class="metric-copy">
            <span>团队成员</span>
            <strong>{{ userCount }}</strong>
            <small>已纳入统一身份管理</small>
          </div>
          <div class="metric-arrow"><el-icon><TopRight /></el-icon></div>
        </article>

        <article class="metric-card metric-violet">
          <div class="metric-icon"><el-icon><FolderOpened /></el-icon></div>
          <div class="metric-copy">
            <span>项目总数</span>
            <strong>{{ projectStats.projectCount }}</strong>
            <small>分布于不同业务场景</small>
          </div>
          <div class="metric-arrow"><el-icon><TopRight /></el-icon></div>
        </article>

        <article class="metric-card metric-cyan">
          <div class="metric-icon"><el-icon><Monitor /></el-icon></div>
          <div class="metric-copy">
            <span>接入设备</span>
            <strong>{{ projectStats.deviceCount }}</strong>
            <small>设备资产持续沉淀</small>
          </div>
          <div class="metric-arrow"><el-icon><TopRight /></el-icon></div>
        </article>

        <article class="metric-card metric-green">
          <div class="metric-icon"><el-icon><Connection /></el-icon></div>
          <div class="metric-copy">
            <span>正常设备</span>
            <strong>{{ projectStats.onlineCount }}</strong>
            <small>{{ onlineRate }}% 设备处于正常状态</small>
          </div>
          <div class="metric-arrow"><el-icon><TopRight /></el-icon></div>
        </article>
      </section>

      <section class="dashboard-grid">
        <article class="surface-panel recent-panel">
          <div class="panel-heading">
            <div>
              <span class="panel-kicker">RECENT MEMBERS</span>
              <h3>最近加入的成员</h3>
            </div>
            <el-button link class="text-action" @click="router.push('/user')">
              全部成员 <el-icon><Right /></el-icon>
            </el-button>
          </div>

          <el-table :data="recentUsers" class="data-table" size="large">
            <el-table-column label="成员" min-width="190">
              <template #default="{ row }">
                <div class="member-cell">
                  <span class="member-avatar">{{ (row.nickName || row.userName || 'U').slice(0, 1).toUpperCase() }}</span>
                  <span>
                    <strong>{{ row.nickName || '未设置昵称' }}</strong>
                    <small>@{{ row.userName }}</small>
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="phone" label="电话" min-width="130">
              <template #default="{ row }">{{ row.phone || '—' }}</template>
            </el-table-column>
            <el-table-column label="身份" width="108">
              <template #default="{ row }">
                <span class="role-badge" :class="{ admin: row.isAdmin === 1 }">
                  {{ row.isAdmin === 1 ? '管理员' : '成员' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="createdTime" label="加入时间" min-width="170" />
          </el-table>
        </article>

        <aside class="dashboard-side">
          <article class="surface-panel quick-panel">
            <div class="panel-heading compact">
              <div>
                <span class="panel-kicker">QUICK ACCESS</span>
                <h3>快捷入口</h3>
              </div>
            </div>
            <button class="quick-link" type="button" @click="router.push('/project')">
              <span class="quick-icon blue"><el-icon><FolderOpened /></el-icon></span>
              <span><strong>项目空间</strong><small>查看与维护项目</small></span>
              <el-icon><Right /></el-icon>
            </button>
            <button class="quick-link" type="button" @click="router.push('/device')">
              <span class="quick-icon violet"><el-icon><Monitor /></el-icon></span>
              <span><strong>设备中心</strong><small>管理在线设备资产</small></span>
              <el-icon><Right /></el-icon>
            </button>
            <button class="quick-link" type="button" @click="router.push('/device-type')">
              <span class="quick-icon green"><el-icon><Cpu /></el-icon></span>
              <span><strong>设备类型</strong><small>维护接入分类</small></span>
              <el-icon><Right /></el-icon>
            </button>
          </article>

          <article class="system-card">
            <div class="system-card-top">
              <span>DATA STATUS</span>
              <i :class="{ ok: dashboardSynced }"></i>
            </div>
            <h3 v-if="dashboardSynced">工作台数据<br />已完成同步。</h3>
            <h3 v-else>部分数据<br />暂未同步。</h3>
            <div class="system-rows">
              <span>成员概览 <i :class="{ ok: dashboardSynced }"></i></span>
              <span>项目概览 <i :class="{ ok: dashboardSynced }"></i></span>
              <span>设备概览 <i :class="{ ok: dashboardSynced }"></i></span>
            </div>
          </article>
        </aside>
      </section>
    </template>

    <template v-else>
      <PageHeader
        eyebrow="PROJECT ACCESS"
        title="选择项目"
        description="选择一个已授权项目，开始查看项目与设备。"
      />
      <div v-if="projects.length > 0" class="surface-panel project-picker">
        <span class="picker-icon"><el-icon><FolderOpened /></el-icon></span>
        <div>
          <h3>进入项目空间</h3>
          <p>当前账号已获得 {{ projects.length }} 个项目的访问权限。</p>
          <el-select
            v-model="selectedProjectId"
            size="large"
            placeholder="请选择项目"
            style="width: 100%"
            @change="saveCurrentProject"
          >
            <el-option
              v-for="item in projects"
              :key="item.id"
              :label="item.projectName"
              :value="item.id"
            />
          </el-select>
        </div>
      </div>
      <div v-else class="surface-panel empty-access">
        <el-empty description="暂无可访问项目" />
      </div>
    </template>
  </div>
</template>
