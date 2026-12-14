// 统一请求实例：基座与子应用同源部署时走 vite 代理 /api，独立运行时也可直连后端
import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const message = (error.response && error.response.data && error.response.data.message) || error.message
    return Promise.reject(new Error(message))
  }
)

export default request
