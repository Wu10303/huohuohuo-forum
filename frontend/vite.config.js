import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_')

  // 开发代理目标；后端换端口时设置 VITE_API_TARGET 即可
  const apiTarget = env.VITE_API_TARGET || 'http://localhost:8082'

  // 打包到手机（PWA 线上 / Capacitor）时必须有绝对后端地址，
  // 否则 '/api' 会指向 APP 自身的 WebView 而 404。
  if (mode === 'production' && !env.VITE_API_BASE_URL) {
    console.warn(
      '\n[火火火论坛] 未设置 VITE_API_BASE_URL：本次构建仍使用相对 /api。\n' +
        '  浏览器开发（Vite 代理）没问题，但装到手机后接口会 404。\n' +
        '  请在 frontend/.env.local 中配置后端绝对地址后重新构建，见 docs/mobile-app.md。\n',
    )
  }

  return {
    plugins: [vue()],
    server: {
      port: 5173,
      host: '0.0.0.0',
      proxy: {
        '/api': {
          target: apiTarget,
          changeOrigin: true,
          ws: true,
        },
      },
    },
  }
})
