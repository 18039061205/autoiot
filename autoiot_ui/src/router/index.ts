import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/Forbidden.vue'),
    meta: { public: true, title: '无权限' }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'project',
        name: 'ProjectManage',
        component: () => import('@/views/ProjectManage.vue'),
        meta: { title: '项目管理', projectAccess: true }
      },
      {
        path: 'device',
        name: 'DeviceManage',
        component: () => import('@/views/DeviceManage.vue'),
        meta: { title: '设备管理', adminOnly: true }
      },
      {
        path: 'project-device/:projectId',
        name: 'ProjectDeviceManage',
        component: () => import('@/views/DeviceManage.vue'),
        meta: { title: '项目设备', projectAccess: true }
      },
      {
        path: 'device/:id',
        name: 'DeviceDetail',
        component: () => import('@/views/DeviceDetail.vue'),
        meta: { title: '设备详情', projectAccess: true }
      },
      {
        path: 'agent-version',
        name: 'AgentVersionManage',
        component: () => import('@/views/AgentVersionManage.vue'),
        meta: { title: '设备版本', adminOnly: true }
      },
      {
        path: 'device-type',
        name: 'DeviceTypeManage',
        component: () => import('@/views/DeviceTypeManage.vue'),
        meta: { title: '设备类型', adminOnly: true }
      },
      {
        path: 'user',
        name: 'UserManage',
        component: () => import('@/views/UserManage.vue'),
        meta: { title: '用户管理', adminOnly: true }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const store = useUserStore()
  if (to.meta.public) {
    return true
  }
  if (!store.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (!store.loaded) {
    try {
      await store.fetchInfo()
    } catch {
      store.clearLocal()
      return { path: '/login' }
    }
  }
  if (to.meta.adminOnly && !store.isAdmin) {
    return { path: '/403' }
  }
  if (to.meta.projectAccess && !store.isAdmin && !store.hasProjectAccess) {
    return { path: '/403' }
  }
  // 有项目权限的普通用户直接进入项目列表，角色 2/3 仅可查看
  if (to.path === '/home' && !store.isAdmin && store.hasProjectAccess) {
    return { path: '/project' }
  }
  return true
})

export default router
