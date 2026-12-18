/**
 * 运行时地址配置：开发、PWA、Capacitor 原生壳共用同一套地址派生逻辑。
 *
 * - 开发（vite dev）：VITE_API_BASE_URL 留空 → '/api'，由 vite.config.js 代理到后端。
 * - APP / 生产：VITE_API_BASE_URL=http://192.168.1.5:8082/api（或 https://域名/api）。
 *   可以省略 http:// 前缀，代码会自动补上。
 *
 * API、WebSocket、后端返回的相对资源路径都必须从这里派生，不要再散落硬编码 '/api'。
 */

const raw = String(import.meta.env.VITE_API_BASE_URL || '').trim().replace(/\/+$/, '')
const configured = raw && !/^https?:\/\//i.test(raw) ? `http://${raw}` : raw

/** axios baseURL；未配置时为相对 '/api'（开发代理） */
export const API_BASE_URL = configured || '/api'

/** 后端 origin（不含 /api）；开发模式为空串 */
export const API_ORIGIN = configured ? new URL(configured).origin : ''

/** 是否使用绝对后端地址（PWA 线上 / 原生 APP） */
export const HAS_REMOTE_API = Boolean(configured)

/** SockJS / STOMP 端点，与后端 WebSocketConfig 的 /ws 对应（叠加 context-path=/api） */
export const WS_URL = `${API_BASE_URL}/ws`

/**
 * 把后端返回的相对资源 URL 转成当前环境能访问的地址。
 * - http(s)/data/blob/capacitor/file 外链：原样返回
 * - 绝对后端地址模式：以 '/' 开头的路径补上 API_ORIGIN
 * - 开发代理模式：原样返回（/api/** 由 Vite 代理，/images/** 是前端 public 资源）
 */
export function resolveAssetUrl(url) {
  if (url == null || typeof url !== 'string') return ''
  const value = url.trim()
  if (!value) return ''
  if (/^(https?:|data:|blob:|capacitor:|file:)/i.test(value)) return value
  if (!API_ORIGIN) return value
  return value.startsWith('/') ? `${API_ORIGIN}${value}` : value
}

/**
 * 已知失效的图片外链：V3 演示数据的封面来自小红书 CDN，URL 里带时间戳签名，
 * 过期后 http / https / 带 Referer 一律 403。这类外链统一映射到本地封面占位图。
 */
const DEAD_IMAGE_HOST = /(?:^|\/\/)(?:[\w-]+\.)*xhscdn\.com/i
export const LOCAL_COVER_COUNT = 12
export const LOCAL_FALLBACK_COVER = '/images/covers/cover-1.png'

function hashString(s) {
  let h = 0
  for (let i = 0; i < s.length; i++) h = ((h << 5) - h + s.charCodeAt(i)) | 0
  return Math.abs(h)
}

/**
 * 帖子图片（封面 / 图集）统一解析。
 * 失效外链 → /images/covers/cover-N.png（前端 public 资源，浏览器 / PWA / APK 均可用，离线可见）；
 * 其余仍走 resolveAssetUrl。seed 传帖子 id，保证同一帖子每次拿到同一张封面。
 */
export function resolvePostImageUrl(url, seed = 0) {
  if (url == null || typeof url !== 'string') return ''
  const value = url.trim()
  if (!value) return ''
  if (DEAD_IMAGE_HOST.test(value)) {
    const n = ((hashString(value) + Math.abs(Number(seed) || 0)) % LOCAL_COVER_COUNT) + 1
    return `/images/covers/cover-${n}.png`
  }
  return resolveAssetUrl(value)
}

/** img 加载失败时统一兜底，避免出现破图图标和 alt 文字 */
export function handleImageError(e) {
  const img = e?.target
  if (!img || img.dataset.fallbackApplied) return
  img.dataset.fallbackApplied = '1'
  img.src = LOCAL_FALLBACK_COVER
}
