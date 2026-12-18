import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import ui from './plugins/ui'

createApp(App).use(router).use(ui).mount('#app')

// PWA：仅生产构建、非 Capacitor 原生壳时注册 Service Worker。
// 原生壳资源本来就在本地；局域网 HTTP（非安全上下文）下注册会失败，静默忽略即可。
const isNativeShell =
  typeof window !== 'undefined' &&
  (Boolean(window.Capacitor?.isNativePlatform?.()) || /^(capacitor|file):/.test(window.location.protocol))

if (import.meta.env.PROD && !isNativeShell && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {
      // 非 HTTPS 环境下 SW 不可用，不影响页面功能
    })
  })
}
