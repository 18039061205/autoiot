import axios from 'axios'
import { ElMessage } from 'element-plus'

export interface Result<T> {
  code: number
  message: string
  data: T
}

const request = axios.create({
  baseURL: '',
  timeout: 15000
})

const sessionKeys = [
  'autoiot_token',
  'autoiot_user_id',
  'autoiot_user_name',
  'autoiot_is_admin',
  'autoiot_project_leader',
  'autoiot_project_access',
  'autoiot_project_id'
]

function clearSession() {
  sessionKeys.forEach((key) => localStorage.removeItem(key))
}

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('autoiot_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response: any): any => {
    const res = response.data as Result<unknown>
    if (res && typeof res.code === 'number' && res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        clearSession()
        window.location.href = '/login'
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  (error) => {
    if (error.response?.status === 401) {
      clearSession()
      window.location.href = '/login'
    }
    ElMessage.error(error.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default request
