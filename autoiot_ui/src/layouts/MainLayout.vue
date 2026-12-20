<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const store = useUserStore()
const router = useRouter()

// 进入布局时重新识别项目负责人身份，避免本地缓存的旧角色导致菜单显示错误
onMounted(() => {
  if (store.token) {
    void store.refreshProjectRole()
  }
})

const menus = computed(() => {
  const all = [
    { path: '/home', title: '首页', adminOnly: false, projectAccess: false },
    { path: '/project', title: '项目管理', adminOnly: false, projectAccess: true },
    { path: '/device', title: '设备管理', adminOnly: true, projectAccess: false },
    { path: '/device-type', title: '设备类型', adminOnly: true, projectAccess: false },
    { path: '/user', title: '用户管理', adminOnly: true, projectAccess: false }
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

const active = computed(() => router.currentRoute.value.path)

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
  <div class="layout">
    <header class="topbar">
      <div class="brand">AUTOIOT</div>
      <el-menu
        class="menu"
        mode="horizontal"
        :ellipsis="false"
        :default-active="active"
        @select="handleSelect"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-menu>
      <el-dropdown @command="handleCommand">
        <span class="user-trigger">
          <el-icon><User /></el-icon>
          {{ store.displayName }}
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>
