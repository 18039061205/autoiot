<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchProjectStats, fetchUserCount, type ProjectStats } from '@/api/stats'
import { fetchUsers, type UserVO } from '@/api/user'

const userCount = ref(0)
const projectStats = ref<ProjectStats>({ projectCount: 0, deviceCount: 0, onlineCount: 0 })
const recentUsers = ref<UserVO[]>([])

onMounted(async () => {
  try {
    const [users, stats, list] = await Promise.all([
      fetchUserCount(),
      fetchProjectStats(),
      fetchUsers({ pageNum: 1, pageSize: 5 })
    ])
    userCount.value = users.data
    projectStats.value = stats.data
    recentUsers.value = list.data.records
  } catch {
    // 指标获取失败时保持默认值
  }
})
</script>

<template>
  <div>
    <h2 class="page-title">首页</h2>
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
  </div>
</template>
