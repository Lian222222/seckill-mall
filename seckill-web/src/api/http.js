import axios from 'axios'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('seckill.auth.token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const payload = error.response?.data
    const code = payload?.code ?? error.response?.status ?? 'NETWORK_ERROR'
    const message =
      payload?.message ||
      (error.code === 'ECONNABORTED'
        ? '请求超时，请稍后重试'
        : '服务暂时不可用，请稍后重试')
    const normalized = new Error(message)
    normalized.code = code
    normalized.status = error.response?.status
    if (normalized.status === 401) {
      localStorage.removeItem('seckill.auth.token')
      localStorage.removeItem('seckill.auth.user')
      window.dispatchEvent(new CustomEvent('seckill:auth-expired'))
    }
    return Promise.reject(normalized)
  },
)

export default http

