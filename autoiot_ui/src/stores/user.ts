import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  getInfo,
  login as loginApi,
  logout as logoutApi,
  type LoginPayload,
  type UserInfo
} from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('autoiot_token') ?? '')
  const userId = ref(localStorage.getItem('autoiot_user_id') ?? '')
  const userName = ref(localStorage.getItem('autoiot_user_name') ?? '')
  const isAdmin = ref(localStorage.getItem('autoiot_is_admin') === 'true')
  const loaded = ref(false)

  const displayName = computed(() => userName.value || '用户')

  function persist(data: UserInfo) {
    if (data.token) {
      token.value = data.token
      localStorage.setItem('autoiot_token', data.token)
    }
    userId.value = data.userId ?? ''
    userName.value = data.userName ?? ''
    isAdmin.value = Boolean(data.isAdmin)
    localStorage.setItem('autoiot_user_id', userId.value)
    localStorage.setItem('autoiot_user_name', userName.value)
    localStorage.setItem('autoiot_is_admin', String(isAdmin.value))
    loaded.value = true
  }

  async function login(payload: LoginPayload) {
    const res = await loginApi(payload)
    persist(res.data)
  }

  async function fetchInfo() {
    const res = await getInfo()
    persist(res.data)
  }

  async function logout() {
    try {
      await logoutApi()
    } catch {
      // 网络异常时仍需本地退出
    } finally {
      clearLocal()
    }
  }

  function clearLocal() {
    token.value = ''
    userId.value = ''
    userName.value = ''
    isAdmin.value = false
    loaded.value = false
    localStorage.removeItem('autoiot_token')
    localStorage.removeItem('autoiot_user_id')
    localStorage.removeItem('autoiot_user_name')
    localStorage.removeItem('autoiot_is_admin')
  }

  return {
    token,
    userId,
    userName,
    isAdmin,
    loaded,
    displayName,
    login,
    fetchInfo,
    logout,
    clearLocal
  }
})
