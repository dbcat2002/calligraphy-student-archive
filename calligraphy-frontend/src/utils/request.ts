import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

// Convert large Long IDs (> Number.MAX_SAFE_INTEGER) to strings to prevent precision loss
// Matches any JSON key with a 16+ digit number value — all snowflake IDs are 18-19 digits,
// and no non-ID field in this system produces numbers that large.
const BIGINT_REGEX = /"(\w+)"\s*:\s*(\d{16,})/g

function fixLongIds(data: string): string {
  return data.replace(BIGINT_REGEX, '"$1":"$2"')
}

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
  transformResponse: [(data: string) => {
    if (typeof data !== 'string') return data
    try {
      return JSON.parse(fixLongIds(data))
    } catch {
      return data
    }
  }]
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('satoken')
  if (token) {
    config.headers['satoken'] = token
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      const blob = response.data
      if (blob.type && blob.type.includes('application/json')) {
        return blob.text().then((text: string) => {
          const json = JSON.parse(text)
          ElMessage.error(json.msg || '请求失败')
          return Promise.reject(new Error(json.msg))
        })
      }
      return blob
    }
    const { code, msg, data } = response.data
    if (code === 0) {
      return data
    }
    if (code === 4031) {
      localStorage.removeItem('satoken')
      router.push('/login')
    }
    ElMessage.error(msg || '请求失败')
    return Promise.reject(new Error(msg))
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('satoken')
      router.push('/login')
    }
    const msg = error.response?.data?.msg || error.message || '网络错误'
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default request
