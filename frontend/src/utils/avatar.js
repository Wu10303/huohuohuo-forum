import { resolveAssetUrl } from '../config/runtime'

/** @param {unknown} avatar */
export function isAvatarImageUrl(avatar) {
  if (avatar == null || typeof avatar !== 'string') return false
  const t = avatar.trim()
  return (
    t.startsWith('/') ||
    t.startsWith('http://') ||
    t.startsWith('https://')
  )
}

/**
 * 统一解析头像地址，兼容三种来源：
 * 1) 内置演示头像：后端返回 '/api/images/avatar/xxx'，但前端 public/images/avatar 里也有同一份，
 *    统一改成本地 '/images/avatar/xxx'，这样 PWA / Capacitor 离线也不依赖后端。
 * 2) 用户上传头像：'/api/uploads/avatars/xxx'，在 APP 模式下补上后端 origin。
 * 3) 外链头像：原样返回。
 * 库里仍为 '/images/avatar/' 的旧数据一并兼容。
 * @param {unknown} avatar
 */
export function resolveAvatarSrc(avatar) {
  if (avatar == null || typeof avatar !== 'string') return ''
  const t = avatar.trim()
  if (!isAvatarImageUrl(t)) return ''

  if (t.startsWith('/api/images/avatar/')) return t.replace(/^\/api/, '')
  if (t.startsWith('/images/avatar/')) return t

  return resolveAssetUrl(t)
}

/** @param {string} [nickname]
 *  @param {string} [username] */
export function avatarFallbackLetter(nickname, username) {
  const s = (nickname || username || '?').trim()
  return s ? s.slice(0, 1) : '?'
}
