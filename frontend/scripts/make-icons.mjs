/**
 * 用论坛官方 logo（public/images/logo.png）生成全套 APP 图标与本地帖子封面占位图。
 * 纯 Node，无第三方依赖：自解码 PNG(8bit / RGB|RGBA|灰度|调色板 / 非隔行)
 * → 双线性缩放 → PNG 编码。
 *
 * 输出：
 *   public/icons/icon-{180,192,512}.png + icon-maskable-512.png    (PWA / 浏览器)
 *   public/images/covers/cover-1~12.png                            (失效外链的本地替代封面)
 *   android/app/src/main/res/mipmap-<density>/ic_launcher*.png     (Android 桌面图标)
 *   android/app/src/main/res/drawable<qualifier>/splash.png         (Android 启动屏)
 *   ios/App/App/Assets.xcassets/AppIcon.appiconset/AppIcon-512@2x.png
 *
 * 用法：npm run icons
 */
import { deflateSync, inflateSync } from 'node:zlib'
import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const LOGO_FILE = join(ROOT, 'public/images/logo.png')
/** logo 四角采样得到的米白背景色 */
const BG = [249, 246, 236, 255]

// ---------------- PNG 编解码 ----------------
const CRC_TABLE = new Int32Array(256)
for (let n = 0; n < 256; n++) {
  let c = n
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  CRC_TABLE[n] = c
}
function crc32(buf) {
  let c = -1
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8)
  return (c ^ -1) >>> 0
}
function chunk(type, data) {
  const len = Buffer.alloc(4)
  len.writeUInt32BE(data.length, 0)
  const name = Buffer.from(type, 'ascii')
  const crc = Buffer.alloc(4)
  crc.writeUInt32BE(crc32(Buffer.concat([name, data])), 0)
  return Buffer.concat([len, name, data, crc])
}
function encodePNG(w, h, rgba) {
  const stride = w * 4
  const raw = Buffer.alloc((stride + 1) * h)
  for (let y = 0; y < h; y++) {
    raw[y * (stride + 1)] = 0
    rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride)
  }
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(w, 0)
  ihdr.writeUInt32BE(h, 4)
  ihdr[8] = 8
  ihdr[9] = 6 // RGBA
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ])
}
function readPngSize(file) {
  const b = readFileSync(file)
  return { w: b.readUInt32BE(16), h: b.readUInt32BE(20) }
}
function decodePNG(file) {
  const buf = readFileSync(file)
  let p = 8, w = 0, h = 0, bitDepth = 0, colorType = 0, interlace = 0
  const idat = []
  let palette = null, trns = null
  while (p + 8 <= buf.length) {
    const len = buf.readUInt32BE(p)
    const type = buf.toString('ascii', p + 4, p + 8)
    const data = buf.subarray(p + 8, p + 8 + len)
    if (type === 'IHDR') {
      w = data.readUInt32BE(0); h = data.readUInt32BE(4)
      bitDepth = data[8]; colorType = data[9]; interlace = data[12]
    } else if (type === 'IDAT') idat.push(data)
    else if (type === 'PLTE') palette = data
    else if (type === 'tRNS') trns = data
    else if (type === 'IEND') break
    p += 12 + len
  }
  if (bitDepth !== 8 || interlace !== 0 || ![0, 2, 3, 6].includes(colorType)) {
    throw new Error(`不支持的 PNG 格式: bitDepth=${bitDepth} colorType=${colorType} interlace=${interlace}`)
  }
  const channels = colorType === 6 ? 4 : colorType === 2 ? 3 : 1
  const raw = inflateSync(Buffer.concat(idat))
  const stride = w * channels
  const out = Buffer.alloc(w * h * 4)
  const prev = Buffer.alloc(stride)
  const cur = Buffer.alloc(stride)
  let off = 0
  for (let y = 0; y < h; y++) {
    const filter = raw[off++]
    const line = raw.subarray(off, off + stride)
    off += stride
    for (let i = 0; i < stride; i++) {
      const a = i >= channels ? cur[i - channels] : 0
      const b = prev[i]
      const c = i >= channels ? prev[i - channels] : 0
      let v = line[i]
      if (filter === 1) v = (v + a) & 255
      else if (filter === 2) v = (v + b) & 255
      else if (filter === 3) v = (v + ((a + b) >> 1)) & 255
      else if (filter === 4) {
        const pa = Math.abs(b - c), pb = Math.abs(a - c), pc = Math.abs(a + b - 2 * c)
        v = (v + (pa <= pb && pa <= pc ? a : pb <= pc ? b : c)) & 255
      } else if (filter !== 0) throw new Error(`未知 PNG filter: ${filter}`)
      cur[i] = v
    }
    for (let x = 0; x < w; x++) {
      const si = x * channels, di = (y * w + x) * 4
      if (colorType === 2 || colorType === 6) {
        out[di] = cur[si]; out[di + 1] = cur[si + 1]; out[di + 2] = cur[si + 2]
        out[di + 3] = colorType === 6 ? cur[si + 3] : 255
      } else if (colorType === 0) {
        const g = cur[si]
        out[di] = g; out[di + 1] = g; out[di + 2] = g; out[di + 3] = 255
      } else {
        const idx = cur[si]
        out[di] = palette[idx * 3]; out[di + 1] = palette[idx * 3 + 1]; out[di + 2] = palette[idx * 3 + 2]
        out[di + 3] = trns && idx < trns.length ? trns[idx] : 255
      }
    }
    cur.copy(prev)
  }
  return { w, h, rgba: out }
}

// ---------------- 缩放与合成 ----------------
function resize(img, tw, th) {
  const out = Buffer.alloc(tw * th * 4)
  const sx = img.w / tw, sy = img.h / th
  for (let y = 0; y < th; y++) {
    const fy = Math.min(img.h - 1, Math.max(0, (y + 0.5) * sy - 0.5))
    const y0 = Math.floor(fy), y1 = Math.min(img.h - 1, y0 + 1), dy = fy - y0
    for (let x = 0; x < tw; x++) {
      const fx = Math.min(img.w - 1, Math.max(0, (x + 0.5) * sx - 0.5))
      const x0 = Math.floor(fx), x1 = Math.min(img.w - 1, x0 + 1), dx = fx - x0
      const di = (y * tw + x) * 4
      const p00 = (y0 * img.w + x0) * 4, p10 = (y0 * img.w + x1) * 4
      const p01 = (y1 * img.w + x0) * 4, p11 = (y1 * img.w + x1) * 4
      for (let c = 0; c < 4; c++) {
        out[di + c] = Math.round(
          img.rgba[p00 + c] * (1 - dx) * (1 - dy) + img.rgba[p10 + c] * dx * (1 - dy) +
          img.rgba[p01 + c] * (1 - dx) * dy + img.rgba[p11 + c] * dx * dy,
        )
      }
    }
  }
  return { w: tw, h: th, rgba: out }
}

/**
 * 合成一张图标。
 * shape: square(满幅米白) | round(圆形米白，外部透明)
 * clear: 透明底（Android adaptive foreground，图案居中留在安全区）
 * scale: logo 相对短边的占比
 */
function compose(w, h, { shape = 'square', scale = 0.88, clear = false, bg = BG } = {}) {
  const canvas = Buffer.alloc(w * h * 4)
  const min = Math.min(w, h)
  const cx = w / 2, cy = h / 2, radius = min / 2
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const i = (y * w + x) * 4
      let a = clear ? 0 : 255
      if (!clear && shape === 'round') {
        const d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy)
        a = Math.round(255 * Math.min(1, Math.max(0, radius - d + 0.5)))
      }
      canvas[i] = bg[0]; canvas[i + 1] = bg[1]; canvas[i + 2] = bg[2]; canvas[i + 3] = a
    }
  }
  const box = min * scale
  const ratio = Math.min(box / logo.w, box / logo.h)
  const sw = Math.max(1, Math.round(logo.w * ratio))
  const sh = Math.max(1, Math.round(logo.h * ratio))
  const small = resize(logo, sw, sh)
  const ox = Math.round((w - sw) / 2), oy = Math.round((h - sh) / 2)
  for (let y = 0; y < sh; y++) {
    for (let x = 0; x < sw; x++) {
      const dx = ox + x, dy = oy + y
      if (dx < 0 || dy < 0 || dx >= w || dy >= h) continue
      const si = (y * sw + x) * 4, di = (dy * w + dx) * 4
      const sa = small.rgba[si + 3] / 255
      const da = canvas[di + 3] / 255
      const oa = sa + da * (1 - sa)
      if (oa <= 0) continue
      for (let c = 0; c < 3; c++) {
        canvas[di + c] = Math.round((small.rgba[si + c] * sa + canvas[di + c] * da * (1 - sa)) / oa)
      }
      canvas[di + 3] = Math.round(oa * 255)
    }
  }
  return { w, h, rgba: canvas }
}
function save(file, img) {
  mkdirSync(dirname(file), { recursive: true })
  const png = encodePNG(img.w, img.h, img.rgba)
  writeFileSync(file, png)
  console.log(`  ${file.replace(ROOT + '\\', '').replace(ROOT + '/', '')}  ${img.w}x${img.h}  ${png.length}B`)
}

// ---------------- 生成 ----------------
const logo = decodePNG(LOGO_FILE)
console.log(`logo: ${logo.w}x${logo.h}  背景色 #${BG.slice(0, 3).map(v => v.toString(16).padStart(2, '0')).join('').toUpperCase()}`)

console.log('PWA / 浏览器图标:')
for (const s of [180, 192, 512]) {
  save(join(ROOT, 'public/icons', `icon-${s}.png`), compose(s, s, { scale: 0.9 }))
}
// maskable：图案缩小到安全区，避免被系统裁成圆形时切掉文字
save(join(ROOT, 'public/icons/icon-maskable-512.png'), compose(512, 512, { scale: 0.6 }))

console.log('Android 桌面图标:')
const densities = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 }
for (const [density, factor] of Object.entries(densities)) {
  const dir = join(ROOT, 'android/app/src/main/res', `mipmap-${density}`)
  const launcher = Math.round(48 * factor)
  const foreground = Math.round(108 * factor)
  save(join(dir, 'ic_launcher.png'), compose(launcher, launcher, { scale: 0.9 }))
  save(join(dir, 'ic_launcher_round.png'), compose(launcher, launcher, { shape: 'round', scale: 0.7 }))
  save(join(dir, 'ic_launcher_foreground.png'), compose(foreground, foreground, { clear: true, scale: 0.6 }))
}

console.log('Android 启动屏:')
const resDir = join(ROOT, 'android/app/src/main/res')
for (const dir of readdirSync(resDir)) {
  const file = join(resDir, dir, 'splash.png')
  if (!dir.startsWith('drawable') || !existsSync(file)) continue
  const { w, h } = readPngSize(file)
  save(file, compose(w, h, { scale: 0.34 }))
}

console.log('iOS 图标:')
save(
  join(ROOT, 'ios/App/App/Assets.xcassets/AppIcon.appiconset/AppIcon-512@2x.png'),
  compose(1024, 1024, { scale: 0.82 }),
)

// ---------------- 帖子封面占位图 ----------------
/**
 * V3 演示数据的封面是小红书 CDN 带签名外链，链接过期后整批返回 403。
 * 生成一组纯本地的暖色渐变封面，前端把失效外链映射到 /images/covers/cover-N.png。
 * 这些图属于前端 public 资源：Vite dev / PWA / Capacitor APK 都能直接读取，离线也可见。
 */
const COVER_PALETTES = [
  [[194, 8, 6], [110, 4, 4]],
  [[230, 87, 46], [160, 30, 20]],
  [[242, 166, 90], [194, 8, 6]],
  [[249, 246, 236], [225, 198, 150]],
  [[176, 42, 38], [92, 12, 12]],
  [[214, 122, 58], [150, 50, 20]],
  [[235, 196, 120], [190, 110, 40]],
  [[200, 60, 50], [120, 20, 30]],
  [[249, 232, 205], [230, 170, 110]],
  [[168, 30, 26], [90, 10, 40]],
  [[242, 140, 70], [194, 60, 20]],
  [[250, 246, 236], [210, 160, 120]],
]
function makeCover(w, h, c1, c2, idx) {
  const rgba = Buffer.alloc(w * h * 4)
  const spotX = w * (0.26 + (idx % 4) * 0.15)
  const spotY = h * (0.28 + ((idx * 3) % 5) * 0.08)
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const i = (y * w + x) * 4
      const t = Math.min(1, Math.max(0, (x / w) * 0.35 + (y / h) * 0.65))
      let r = c1[0] + (c2[0] - c1[0]) * t
      let g = c1[1] + (c2[1] - c1[1]) * t
      let b = c1[2] + (c2[2] - c1[2]) * t
      const blendWhite = (a) => { r += (255 - r) * a; g += (255 - g) * a; b += (255 - b) * a }
      // 斜向亮带，制造纸感层次
      if (((x + y * 0.55) / 92 + idx) % 3 < 0.55) blendWhite(0.05)
      // 柔光圆斑
      const d2 = Math.hypot((x - spotX) / w, (y - spotY) / h)
      if (d2 < 0.17) blendWhite(0.10 * (1 - d2 / 0.17))
      // 底部压暗，让卡片下缘有收束感
      if (y > h * 0.8) {
        const a = 0.18 * ((y - h * 0.8) / (h * 0.2))
        r *= 1 - a; g *= 1 - a; b *= 1 - a
      }
      rgba[i] = Math.round(r); rgba[i + 1] = Math.round(g); rgba[i + 2] = Math.round(b); rgba[i + 3] = 255
    }
  }
  // 居中品牌卡片：米白圆角底 + 论坛官方 logo（横版按高度定尺寸，避免溢出）
  const logoH = Math.round(h * 0.66)
  const logoW = Math.round(logoH * (logo.w / logo.h))
  const pad = Math.round(h * 0.07)
  const cardW = logoW + 2 * pad
  const cardH = logoH + 2 * pad
  const midY = Math.round(h * 0.5)
  const cx0 = Math.round((w - cardW) / 2)
  const cy0 = Math.round(midY - cardH / 2)
  const radius = Math.round(h * 0.09)
  const small = resize(logo, logoW, logoH)
  const lx0 = Math.round((w - logoW) / 2)
  const ly0 = Math.round(midY - logoH / 2)
  for (let y = cy0; y < cy0 + cardH; y++) {
    for (let x = cx0; x < cx0 + cardW; x++) {
      if (x < 0 || y < 0 || x >= w || y >= h) continue
      const dx = Math.max(0, Math.abs(x - (cx0 + cardW / 2)) - (cardW / 2 - radius))
      const dy = Math.max(0, Math.abs(y - (cy0 + cardH / 2)) - (cardH / 2 - radius))
      if (dx * dx + dy * dy > radius * radius) continue
      const i = (y * w + x) * 4
      rgba[i] = 249; rgba[i + 1] = 246; rgba[i + 2] = 236; rgba[i + 3] = 255
    }
  }
  for (let y = 0; y < logoH; y++) {
    for (let x = 0; x < logoW; x++) {
      const dx = lx0 + x, dy = ly0 + y
      if (dx < 0 || dy < 0 || dx >= w || dy >= h) continue
      const si = (y * logoW + x) * 4, di = (dy * w + dx) * 4
      const a = small.rgba[si + 3] / 255
      for (let c = 0; c < 3; c++) {
        rgba[di + c] = Math.round(small.rgba[si + c] * a + rgba[di + c] * (1 - a))
      }
      rgba[di + 3] = 255
    }
  }
  return { w, h, rgba }
}
console.log('本地封面占位图:')
for (let n = 1; n <= COVER_PALETTES.length; n++) {
  const [c1, c2] = COVER_PALETTES[n - 1]
  save(join(ROOT, 'public/images/covers', `cover-${n}.png`), makeCover(640, 260, c1, c2, n))
}
console.log('完成。')
