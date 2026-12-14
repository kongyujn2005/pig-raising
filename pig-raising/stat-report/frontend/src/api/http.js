import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('mes_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function toLogin () {
  localStorage.removeItem('mes_token')
  localStorage.removeItem('mes_user')
  if (!location.hash.startsWith('#/login')) {
    location.hash = '#/login'
  }
}

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 200) {
      return body
    }
    if (body && body.code === 401) {
      ElMessage.error(body.msg || '登录已过期，请重新登录')
      toLogin()
      return Promise.reject(new Error(body.msg || 'unauthorized'))
    }
    ElMessage.error((body && body.msg) || '请求失败')
    return Promise.reject(new Error((body && body.msg) || 'request failed'))
  },
  (error) => {
    if (error.response && error.response.status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      toLogin()
      return Promise.reject(error)
    }
    const msg = (error.response && error.response.data && error.response.data.msg) || error.message || '网络异常'
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default http
