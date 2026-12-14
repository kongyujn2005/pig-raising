import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// Wujie 的沙箱 iframe 不执行 type="module" 脚本（document.write 注入的模块脚本会被浏览器忽略），
// 因此构建产物需要输出为经典脚本标签；配合 build 里的 iife 格式即可稳定运行
function classicScriptTag(isBuild) {
  return {
    name: 'farm-business:classic-script-tag',
    enforce: 'post',
    transformIndexHtml(html) {
      if (!isBuild) return html
      const classic = html.replace(/<script type="module" crossorigin/g, '<script')
      // 经典脚本不再具有 module 的延迟执行特性，若留在 head 会在 #app 解析前执行导致 mount 失败，
      // 因此把入口脚本移到 body 末尾
      const entry = classic.match(/<script src="[^"]+"><\/script>/)
      if (!entry) return classic
      return classic.replace(entry[0], '').replace('</body>', `  ${entry[0]}\n</body>`)
    }
  }
}

// 养殖业务管理子系统前端，端口固定 3104（被基座 3000 通过 Wujie 加载）
export default defineConfig(({ command }) => {
  const isBuild = command === 'build'
  return {
    plugins: [vue(), classicScriptTag(isBuild)],
    // 开发态必须用绝对地址：Wujie 把子应用 HTML 注入到基座页面，
    // 相对路径会去基座（3000）下找 /src/main.js 而导致加载失败
    base: 'http://localhost:3104/',
    server: {
      port: 3104,
      strictPort: true,
      // 基座（3000）跨域加载本子系统，必须开启 CORS，否则 Wujie 取不到页面
      cors: true,
      // 后端接口代理：前端统一用 /api 前缀，避免浏览器跨域
      proxy: {
        '/api': {
          target: 'http://localhost:8104',
          changeOrigin: true
        }
      }
    },
    preview: {
      port: 3104,
      strictPort: true,
      cors: true
    },
    build: {
      // 打成单文件经典脚本（IIFE）
      target: 'es2015',
      cssCodeSplit: false,
      chunkSizeWarningLimit: 1500,
      rollupOptions: {
        output: {
          format: 'iife',
          inlineDynamicImports: true
        }
      }
    }
  }
})
