<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import AppLogo from '@/components/AppLogo.vue'

const store = useUserStore()
const route = useRoute()
const router = useRouter()

onMounted(() => {
  if (store.token) {
    void store.refreshProjectRole()
  }
})

const menus = computed(() => {
  const all = [
    { path: '/home', title: '概览', icon: 'House', adminOnly: false, projectAccess: false },
    { path: '/project', title: '项目', icon: 'FolderOpened', adminOnly: false, projectAccess: true },
    { path: '/device', title: '设备', icon: 'Monitor', adminOnly: true, projectAccess: false },
    { path: '/agent-version', title: '设备版本', icon: 'Files', adminOnly: true, projectAccess: false },
    { path: '/device-type', title: '类型', icon: 'Cpu', adminOnly: true, projectAccess: false },
    { path: '/user', title: '成员', icon: 'User', adminOnly: true, projectAccess: false }
  ]
  return all.filter((item) => {
    if (item.path === '/home') {
      return store.isAdmin || !store.hasProjectAccess
    }
    if (item.adminOnly) {
      return store.isAdmin
    }
    if (item.projectAccess) {
      return store.isAdmin || store.hasProjectAccess
    }
    return true
  })
})

const active = computed(() => {
  return route.path.startsWith('/device/') ? (store.isAdmin ? '/device' : '/project') : route.path.startsWith('/project-device') ? '/project' : route.path
})

const avatarText = computed(() => (store.displayName || 'A').trim().slice(0, 1).toUpperCase())
const brandTarget = computed(() => {
  return store.isAdmin || !store.hasProjectAccess ? '/home' : '/project'
})

function handleSelect(index: string) {
  void router.push(index)
}

async function handleCommand(command: string) {
  if (command === 'logout') {
    await store.logout()
    void router.push('/login')
  }
}
</script>

<template>
  <div class="app-shell">
    <div class="ambient ambient-one"></div>
    <div class="ambient ambient-two"></div>

    <header class="glass-nav">
      <div class="nav-inner">
        <button
          class="brand-button"
          type="button"
          aria-label="返回工作台"
          @click="handleSelect(brandTarget)"
        >
          <AppLogo />
          <span class="brand-copy">
            <strong>AutoIoT</strong>
            <small>Connected intelligence</small>
          </span>
        </button>

        <el-menu
          class="glass-menu"
          mode="horizontal"
          :ellipsis="false"
          :default-active="active"
          @select="handleSelect"
        >
          <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-menu>

        <div class="nav-account">
          <span class="system-live"><i></i>当前会话</span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="profile-trigger" type="button">
              <span class="profile-avatar">{{ avatarText }}</span>
              <span class="profile-copy">
                <strong>{{ store.displayName }}</strong>
                <small>{{ store.isAdmin ? '管理员' : store.isProjectLeader ? '项目负责人' : '协作成员' }}</small>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="content-shell">
      <router-view v-slot="{ Component, route: childRoute }">
        <transition name="route-fade" mode="out-in">
          <component :is="Component" :key="childRoute.fullPath" />
        </transition>
      </router-view>
    </main>

    <footer class="app-footer">
      <span>AutoIoT</span>
      <i></i>
      <span>让每一台设备保持在线</span>
    </footer>
  </div>
</template>
