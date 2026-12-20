<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { fetchProjectStats, fetchUserCount, type ProjectStats } from '@/api/stats'
import { fetchProjectOptions, type ProjectOptionVO } from '@/api/project'
import { fetchUsers, type UserVO } from '@/api/user'

const router = useRouter()
const store = useUserStore()
const userCount = ref(0)
const projectStats = ref<ProjectStats>({ projectCount: 0, deviceCount: 0, onlineCount: 0 })
const recentUsers = ref<UserVO[]>([])
const projects = ref<ProjectOptionVO[]>([])
const selectedProjectId = ref(localStorage.getItem('autoiot_project_id') || '')

function saveCurrentProject(projectId: string) {
  if (projectId) {
    localStorage.setItem('autoiot_project_id', projectId)
  } else {
    localStorage.removeItem('autoiot_project_id')
  }
}

onMounted(async () => {
  // 有项目权限的用户直接进入项目列表
  if (store.hasProjectAccess && !store.isAdmin) {
    void router.replace('/project')
    return
  }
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
    }
  } catch {
    // 指标获取失败时保持默认值
  }
})
</script>

<template>
  <div>
    <h2 class="page-title">首页</h2>

    <template v-if="store.isAdmin">
      <el-row :gutter="16">
        <el-col :span="6">
          <div class="card stat-card">
            <div class="stat-label">用户总数</div>
            <div class="stat-value">{{ userCount }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="card stat-card">
            <div class="stat-label">项目总数</div>
            <div class="stat-value">{{ projectStats.projectCount }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="card stat-card">
            <div class="stat-label">设备总数</div>
            <div class="stat-value">{{ projectStats.deviceCount }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="card stat-card">
            <div class="stat-label">在线设备</div>
            <div class="stat-value">{{ projectStats.onlineCount }}</div>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="16" style="margin-top: 16px">
        <el-col :span="16">
          <div class="card" style="padding: 20px">
            <div style="font-weight: 500; margin-bottom: 12px">最近用户</div>
            <el-table :data="recentUsers" size="small" style="width: 100%">
              <el-table-column prop="userName" label="登录名" min-width="110" />
              <el-table-column prop="nickName" label="昵称" min-width="110" />
              <el-table-column prop="phone" label="电话" min-width="120" />
              <el-table-column label="类型" width="90">
                <template #default="{ row }">
                  <el-tag :type="row.isAdmin === 1 ? 'warning' : 'info'" size="small">
                    {{ row.isAdmin === 1 ? '管理员' : '普通用户' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createdTime" label="创建时间" min-width="170" />
            </el-table>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="card" style="padding: 20px">
            <div style="font-weight: 500; margin-bottom: 12px">待办与告警</div>
            <el-empty description="暂无待处理事项" :image-size="70" />
          </div>
        </el-col>
      </el-row>
    </template>

    <template v-else-if="projects.length > 0">
      <div class="card" style="padding: 24px; max-width: 520px">
        <div style="font-weight: 500; margin-bottom: 16px">请选择项目</div>
        <el-select
          v-model="selectedProjectId"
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
    </template>
  </div>
</template>
