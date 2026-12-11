import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 基座固定 3000 端口，strictPort 保证端口被占用时直接报错，避免全组入口漂移
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 3000,
    strictPort: true

    // ── 代理示例（当前未启用，按需放开）────────────────────────────────
    // 子系统前端由 WujieVue 直接以各自地址加载，基座本身不转发其接口请求。
    // 若某个子系统希望走基座同源转发（例如统一 /api 前缀、规避跨域），
    // 可按“子系统路径前缀 → 该子系统后端端口”配置 proxy：
    //
    // proxy: {
    //   // 环境感知与数据采集 → 后端 8101
    //   '/api/env-monitor': {
    //     target: 'http://localhost:8101',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/env-monitor/, '')
    //   },
    //   // 预警告警与工单处置 → 后端 8102
    //   '/api/alert-workorder': {
    //     target: 'http://localhost:8102',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/alert-workorder/, '')
    //   },
    //   // 设备监控与联动控制 → 后端 8103
    //   '/api/device-control': {
    //     target: 'http://localhost:8103',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/device-control/, '')
    //   },
    //   // 养殖业务管理 → 后端 8104
    //   '/api/farm-business': {
    //     target: 'http://localhost:8104',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/farm-business/, '')
    //   },
    //   // 数据统计与报表分析 → 后端 8105
    //   '/api/stat-report': {
    //     target: 'http://localhost:8105',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/stat-report/, '')
    //   },
    //   // 系统基础支撑 → 后端 8106
    //   '/api/system-base': {
    //     target: 'http://localhost:8106',
    //     changeOrigin: true,
    //     rewrite: (path) => path.replace(/^\/api\/system-base/, '')
    //   }
    // }
  }
})
