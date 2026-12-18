/**
 * 富文本安全工具：所有 v-html 渲染前必须经过 sanitizeHtml()。
 *
 * 做法是用浏览器 DOMParser 把字符串解析成真实 DOM，再按白名单保留标签与属性，
 * 而不是用正则替换（正则容易被 <scr<script>ipt> 之类绕过）。
 * 前端渲染净化是主防线，后端 HtmlSanitizer 再对直接调 API 的请求做纵深拦截。
 */

// 允许保留的标签：覆盖富文本编辑器工具栏产出的格式与常见排版
const ALLOWED_TAGS = new Set([
  'P', 'BR', 'DIV', 'SPAN', 'B', 'STRONG', 'I', 'EM', 'U', 'S', 'STRIKE',
  'BLOCKQUOTE', 'UL', 'OL', 'LI', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6',
  'CODE', 'PRE', 'HR', 'A', 'IMG', 'TABLE', 'THEAD', 'TBODY', 'TR', 'TH', 'TD',
  'FONT', 'SUB', 'SUP', 'SMALL', 'CENTER',
])

// 这些标签连同内部文本一起丢弃，不做 unwrap（避免 script 文本被当成正文显示）
const DROP_TAGS = new Set([
  'SCRIPT', 'STYLE', 'IFRAME', 'OBJECT', 'EMBED', 'SVG', 'MATH', 'LINK', 'META',
  'BASE', 'FORM', 'INPUT', 'BUTTON', 'TEXTAREA', 'SELECT', 'OPTION', 'TEMPLATE',
  'NOSCRIPT', 'AUDIO', 'VIDEO', 'SOURCE', 'TRACK', 'MARQUEE', 'FRAMESET', 'FRAME',
  'APPLET', 'PORTAL',
])

const COMMON_ATTRS = new Set(['class', 'title'])
const TAG_ATTRS = {
  A: new Set(['href', 'target', 'rel']),
  IMG: new Set(['src', 'alt', 'width', 'height']),
  FONT: new Set(['color']),
}

/** 纯文本转义，用于把用户输入拼进 HTML 字符串之前 */
export function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/** 只允许 http(s)、mailto、站内绝对路径、锚点；拒绝 javascript:/data:/协议相对 URL */
function isSafeUrl(raw) {
  const value = String(raw || '').trim().replace(/[\u0000-\u0020\u007f]/g, '')
  if (!value) return false
  if (/^(?:javascript|vbscript|data|file)\s*:/i.test(value)) return false
  if (value.startsWith('//')) return false
  return /^(?:https?:\/\/|mailto:|\/(?!\/)|#)/i.test(value)
}

function cleanAttributes(el, tag) {
  const allowed = TAG_ATTRS[tag] || new Set()
  for (const attr of Array.from(el.attributes || [])) {
    const name = attr.name.toLowerCase()
    let keep = COMMON_ATTRS.has(name) || allowed.has(name)
    if (/^on/i.test(name)) keep = false
    if (keep && (name === 'href' || name === 'src')) keep = isSafeUrl(attr.value)
    if (keep && name === 'class') keep = /^[\w\s-]*$/.test(attr.value)
    if (keep && name === 'target') keep = attr.value === '_blank'
    if (!keep) el.removeAttribute(attr.name)
  }
  if (tag === 'A') el.setAttribute('rel', 'noopener noreferrer nofollow')
}

function walk(parent) {
  for (const node of Array.from(parent.childNodes)) {
    if (node.nodeType === 8) { // 注释节点
      node.remove()
      continue
    }
    if (node.nodeType !== 1) continue // 文本节点保留

    const tag = node.tagName ? node.tagName.toUpperCase() : ''
    if (DROP_TAGS.has(tag)) {
      node.remove()
      continue
    }
    cleanAttributes(node, tag)
    walk(node)
    if (!ALLOWED_TAGS.has(tag)) {
      // 不在白名单的标签只保留其子内容，标签本身去掉
      while (node.firstChild) parent.insertBefore(node.firstChild, node)
      node.remove()
    }
  }
}

/** 返回可安全用于 v-html 的字符串（幂等，重复调用结果一致） */
export function sanitizeHtml(html) {
  const raw = String(html ?? '')
  if (!raw) return ''
  if (typeof DOMParser === 'undefined') return escapeHtml(raw) // 非浏览器环境降级为纯文本
  const doc = new DOMParser().parseFromString(raw, 'text/html')
  if (!doc.body) return ''
  walk(doc.body)
  return doc.body.innerHTML
}
