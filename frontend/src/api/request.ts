import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

/** 后端统一响应体 */
export interface Result<T = any> {
  code: number
  message: string
  data: T
}

const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

// 请求拦截：注入 token
request.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }
  return config
})

// 响应拦截：统一错误提示 + 401 跳登录（拦截器实际返回 Result，故用 any 规避 axios 响应类型）
request.interceptors.response.use(
  (response): any => {
    const res = response.data as Result
    if (res.code !== 0) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  (error) => {
    // 主动取消的请求（如上传/轮询中断）：静默丢弃，不弹任何错误提示
    if (axios.isCancel(error) || error.code === 'ERR_CANCELED') {
      return Promise.reject(error)
    }
    if (error.response?.status === 401) {
      const authStore = useAuthStore()
      authStore.clear()
      if (router.currentRoute.value.path !== '/login') {
        ElMessage.error('登录已失效，请重新登录')
        router.push('/login')
      }
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后再试')
    }
    return Promise.reject(error)
  }
)

export function get<T>(url: string, params?: object): Promise<Result<T>> {
  return request.get(url, { params })
}

export function post<T>(url: string, data?: object, config?: AxiosRequestConfig): Promise<Result<T>> {
  return request.post(url, data, config)
}

export function put<T>(url: string, data?: object): Promise<Result<T>> {
  return request.put(url, data)
}

export function del<T>(url: string): Promise<Result<T>> {
  return request.delete(url)
}

export default request
