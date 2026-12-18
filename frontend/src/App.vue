<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useAuth } from './composables/auth'
import { useToast } from './composables/toast'
import { http } from './api/http'
import { navTotalUnread, refreshNavUnread } from './composables/navUnread'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from './utils/avatar'
import { getLevelProgress, getUserLevelInfo } from './utils/level'
import ToastContainer from './components/ToastContainer.vue'

const router = useRouter()
const route = useRoute()
const { user, isLoggedIn, logout } = useAuth()
const { info, error: toastError } = useToast()

const cursorX = ref(-100)
const cursorY = ref(-100)
const isHovering = ref(false)

const displayName = computed(() => user.value?.nickname || user.value?.username || '')
const headerAvatarSrc = computed(() => resolveAvatarSrc(user.value?.avatar))
const avatarLetter = computed(() =>
  avatarFallbackLetter(user.value?.nickname, user.value?.username).toUpperCase(),
)

const searchQuery = ref('')
const searchFocused = ref(false)
const userSuggest = ref([])
const suggestLoading = ref(false)
let suggestTimer = null
let blurTimer = null

const showUserSuggestPanel = computed(
  () => searchFocused.value && searchQuery.value.trim().length >= 1,
)

watch(searchQuery, (raw) => {
  clearTimeout(suggestTimer)
  const q = raw.trim()
  if (q.length < 1) {
    userSuggest.value = []
    suggestLoading.value = false
    return
  }
  suggestTimer = setTimeout(async () => {
    suggestLoading.value = true
    try {
      const { data } = await http.get('/search', { params: { keyword: q, type: 'user', page: 1, size: 8 } })
      if (data.code === 200) {
        userSuggest.value = data.data?.users ?? []
      } else {
        userSuggest.value = []
      }
    } catch {
      userSuggest.value = []
    } finally {
      suggestLoading.value = false
    }
  }, 260)
})

function onSearchFocus() {
  clearTimeout(blurTimer)
  searchFocused.value = true
}

function onSearchBlur() {
  blurTimer = setTimeout(() => {
    searchFocused.value = false
  }, 160)
}

function closeSuggest() {
  userSuggest.value = []
  searchFocused.value = false
}

function handleSearch() {
  const q = searchQuery.value.trim()
  if (q) {
    router.push({ path: '/explore', query: { q } })
    searchQuery.value = ''
    closeSuggest()
  }
}

const detailsRef = ref(null)

function closeUserMenu() {
  if (detailsRef.value) {
    detailsRef.value.removeAttribute('open')
  }
}

function onDocumentClick(event) {
  if (detailsRef.value && !detailsRef.value.contains(event.target)) {
    closeUserMenu()
  }
}

function onLogout() {
  logout()
  closeUserMenu()
  info('已退出登录')
  router.push('/')
}

async function onGoMessages() {
  if (route.path === '/messages') {
    info('已在消息页面')
    return
  }
  try {
    await router.push('/messages')
    if (router.currentRoute.value.path !== '/messages') {
      if (!isLoggedIn.value) {
        info('请先登录后查看消息')
        await router.push({ path: '/login', query: { redirect: '/messages' } })
      } else {
        window.location.assign('/messages')
      }
    }
  } catch (e) {
    toastError(e?.message || '跳转失败，正在重试')
    window.location.assign('/messages')
  }
}

const updateCursor = (e) => {
  cursorX.value = e.clientX
  cursorY.value = e.clientY
}

let unreadTimer = null

async function pollNavUnread() {
  if (!isLoggedIn.value) return
  await refreshNavUnread()
}

const handleMouseOver = (e) => {
  if (
    e.target.closest(
      'a, button, .clickable, .card, .node-row, .thread-row, .member-item, summary, .header-user, .search-suggest-link, .search-suggest-all',
    )
  ) {
    isHovering.value = true
  } else {
    isHovering.value = false
  }
}

onMounted(() => {
  window.addEventListener('mousemove', updateCursor)
  window.addEventListener('mouseover', handleMouseOver)
  document.addEventListener('click', onDocumentClick)
  if (isLoggedIn.value) {
    pollNavUnread()
    unreadTimer = setInterval(pollNavUnread, 30000) // 30 秒轮询 summary，与消息中心一致
  }
})

watch(isLoggedIn, (newVal) => {
  if (newVal) {
    pollNavUnread()
    if (!unreadTimer) unreadTimer = setInterval(pollNavUnread, 30000)
  } else {
    navTotalUnread.value = 0
    clearInterval(unreadTimer)
    unreadTimer = null
  }
})

watch(
  () => route.path,
  (p) => {
    if (p === '/messages' && isLoggedIn.value) pollNavUnread()
  },
)

onUnmounted(() => {
  window.removeEventListener('mousemove', updateCursor)
  window.removeEventListener('mouseover', handleMouseOver)
  document.removeEventListener('click', onDocumentClick)
  clearTimeout(suggestTimer)
  clearTimeout(blurTimer)
  clearInterval(unreadTimer)
})
</script>

<template>
  <div class="layout">
    <div 
      class="custom-cursor" 
      :class="{ 'cursor-hover': isHovering }"
      :style="{ transform: `translate3d(${cursorX}px, ${cursorY}px, 0)` }"
    ></div>
    
    <header class="header">
      <div class="header-inner">
        <RouterLink to="/" class="brand">
          <img src="/images/logo.png" alt="火火火论坛" class="logo-img" width="180" height="48" />
        </RouterLink>
        <nav class="nav">
          <RouterLink to="/" class="nav-link nav-link--inline"><IconHouse :size="15" /> 首页</RouterLink>
          <RouterLink to="/explore" class="nav-link nav-link--inline"><IconCompass :size="15" /> 探索</RouterLink>
          <button type="button" class="nav-link nav-link--inline nav-link-btn" @click="onGoMessages">
            <div style="position: relative; display: flex; align-items: center; gap: 0.35rem;">
              <IconMessageCircle :size="15" /> 
              <span>消息</span>
              <span v-if="navTotalUnread > 0" class="nav-badge">{{ navTotalUnread > 99 ? '99+' : navTotalUnread }}</span>
            </div>
          </button>
          <RouterLink to="/about" class="nav-link nav-link--inline"><IconInfo :size="15" /> 关于</RouterLink>
        </nav>
        <div class="header-actions">
          <div class="search-box-outer">
            <div class="search-box">
              <IconSearch :size="16" />
              <input
                type="search"
                autocomplete="off"
                placeholder="搜索帖子、用户…"
                v-model="searchQuery"
                @focus="onSearchFocus"
                @blur="onSearchBlur"
                @keyup.enter="handleSearch"
              />
            </div>
            <div v-show="showUserSuggestPanel" class="search-suggest" role="listbox" aria-label="用户搜索">
              <p v-if="suggestLoading" class="search-suggest-hint">正在查找用户…</p>
              <ul v-else-if="userSuggest.length" class="search-suggest-list">
                <li v-for="u in userSuggest" :key="u.id" class="search-suggest-item">
                  <RouterLink
                    :to="`/u/${u.id}`"
                    class="search-suggest-link"
                    role="option"
                    @mousedown.prevent
                    @click="searchQuery = ''; closeSuggest()"
                  >
                    <span class="search-suggest-av" aria-hidden="true">
                      <img v-if="isAvatarImageUrl(u.avatar)" :src="resolveAvatarSrc(u.avatar)" alt="" referrerpolicy="no-referrer" />
                      <template v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</template>
                    </span>
                    <span class="search-suggest-text">
                      <span class="search-suggest-name">{{ u.nickname || u.username }}</span>
                      <span class="search-suggest-sub">@{{ u.username }}</span>
                    </span>
                  </RouterLink>
                </li>
              </ul>
              <p v-else class="search-suggest-hint">未匹配到用户，按回车查看帖子与用户</p>
              <RouterLink
                v-if="searchQuery.trim()"
                class="search-suggest-all"
                :to="{ path: '/explore', query: { q: searchQuery.trim() } }"
                @mousedown.prevent
                @click="searchQuery = ''; closeSuggest()"
              >
                查看全部搜索结果 →
              </RouterLink>
            </div>
          </div>
          <RouterLink to="/post/create" class="btn-create">
            <IconPenLine :size="16" />
            <span>发帖</span>
          </RouterLink>
          <template v-if="isLoggedIn">
            <details class="header-user" ref="detailsRef">
              <summary class="header-user-trigger">
                <span class="header-avatar">
                  <img
                    v-if="headerAvatarSrc"
                    :src="headerAvatarSrc"
                    alt=""
                    class="header-avatar-img"
                  />
                  <template v-else>{{ avatarLetter }}</template>
                </span>
                <span class="header-user-name">{{ displayName }}</span>
              </summary>
              <div class="header-user-menu">
                <div class="header-user-profile-info">
                  <span class="header-user-meta">@{{ user?.username }}</span>
                  <div class="header-user-level" :title="`当前积分: ${user?.points || 0}`">
                    <span class="lv-badge" :class="`lv-${getUserLevelInfo(user?.points).level}`">Lv.{{ getUserLevelInfo(user?.points).level }}</span>
                    <span class="lv-title">{{ getUserLevelInfo(user?.points).title }}</span>
                  </div>
                  <div class="level-progress-container">
                    <div class="level-progress-bar">
                      <div class="level-progress-fill" :style="{ width: `${getLevelProgress(user?.points).percent}%` }"></div>
                    </div>
                    <div class="level-progress-text">
                      <span v-if="getLevelProgress(user?.points).isMax">已满级</span>
                      <span v-else>{{ user?.points || 0 }} / {{ getLevelProgress(user?.points).nextPoints }} 升级</span>
                    </div>
                  </div>
                </div>
                <div class="menu-divider"></div>
                <div class="points-rules">
                  <div class="rules-title"><IconInfo :size="12" style="vertical-align: -2px; margin-right: 2px" />如何获取积分？</div>
                  <ul class="rules-list">
                    <li>发帖 +10 (上限5次/天)</li>
                    <li>评论 +2 (上限10次/天)</li>
                    <li>被赞/被收藏 +1 (无上限)</li>
                  </ul>
                </div>
                <div class="menu-divider"></div>
                <RouterLink class="header-menu-link" to="/me/posts" @click="closeUserMenu">我的帖子</RouterLink>
                <RouterLink class="header-menu-link" to="/me/favorites" @click="closeUserMenu">我的收藏</RouterLink>
                <RouterLink class="header-menu-link" to="/me/follows" @click="closeUserMenu">关注与粉丝</RouterLink>
                <RouterLink class="header-menu-link" to="/messages" @click="closeUserMenu">消息中心</RouterLink>
                <RouterLink class="header-menu-link" to="/settings" @click="closeUserMenu">个人设置</RouterLink>
                <RouterLink v-if="user?.role === 1" class="header-menu-link" to="/admin" @click="closeUserMenu">
                  <IconShieldCheck :size="14" style="vertical-align: -2px; margin-right: 2px" />
                  后台管理
                </RouterLink>
                <button type="button" class="header-menu-btn" @click="onLogout">退出登录</button>
              </div>
            </details>
          </template>
          <template v-else>
            <RouterLink to="/login" class="btn-login btn-login--ghost">登录</RouterLink>
            <RouterLink to="/register" class="btn-login">注册</RouterLink>
          </template>
        </div>
      </div>
    </header>

    <main class="main">
      <RouterView />
    </main>
    <ToastContainer />

    <!-- 移动端底部导航：仅小屏显示，桌面端隐藏 -->
    <nav class="mobile-tabbar" aria-label="移动端导航">
      <RouterLink to="/" class="tab-item" :class="{ active: route.path === '/' }">
        <IconHouse :size="20" /><span>首页</span>
      </RouterLink>
      <RouterLink to="/explore" class="tab-item" :class="{ active: route.path.startsWith('/explore') }">
        <IconCompass :size="20" /><span>探索</span>
      </RouterLink>
      <RouterLink to="/post/create" class="tab-item tab-item--primary" :class="{ active: route.path === '/post/create' }">
        <IconPlus :size="22" /><span>发帖</span>
      </RouterLink>
      <button type="button" class="tab-item tab-item--btn" :class="{ active: route.path.startsWith('/messages') }" @click="onGoMessages">
        <span class="tab-icon-wrap">
          <IconMessageCircle :size="20" />
          <i v-if="navTotalUnread > 0" class="tab-dot" aria-label="有未读消息"></i>
        </span>
        <span>消息</span>
      </button>
      <RouterLink to="/me/posts" class="tab-item" :class="{ active: route.path.startsWith('/me') || route.path.startsWith('/settings') }">
        <IconUser :size="20" /><span>我的</span>
      </RouterLink>
    </nav>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <img src="/images/logo.png" alt="火火火论坛" class="logo-img logo-img--footer" width="160" height="42" />
          <p>每一次交流都有温度，每一个声音都被看见。</p>
        </div>
        <div class="footer-links">
          <a href="#">隐私</a>
          <a href="#">条款</a>
          <a href="#">联系我们</a>
        </div>
      </div>
    </footer>
  </div>
</template>

<style>
@import url('https://fonts.googleapis.com/css2?family=DM+Sans:ital,opsz,wght@0,9..40,100..1000;1,9..40,100..1000&display=swap');

@font-face {
  font-family: 'DM Serif Display';
  src: url('/font/DMSerifDisplay-Regular.ttf') format('truetype');
  font-weight: normal;
  font-style: normal;
}

@font-face {
  font-family: 'DM Serif Display';
  src: url('/font/DMSerifDisplay-Italic.ttf') format('truetype');
  font-weight: normal;
  font-style: italic;
}

:root {
  /* 火火火论坛品牌色 - 经典红/白/深灰 */
  --bg: #F5F5F5; /* 极浅灰 */
  --surface: #FFFFFF; /* 纯白面板 */
  --surface-hover: #FAFAFA;
  --text: #333333; /* 深灰文字，替代纯黑 */
  --muted: #888888; /* 辅助文字 */
  
  --accent: #C20806; /* 品牌经典红 */
  --accent-glow: rgba(194, 8, 6, 0.25);
  --border: rgba(0, 0, 0, 0.08);
  
  --success: #4CAF50; /* 翠绿，用于状态/点睛 */
  --success-glow: rgba(76, 175, 80, 0.2);
  
  --glass-blur: blur(24px);
}

* {
  box-sizing: border-box;
}

/* 自定义光标只在有精确指针（鼠标）的设备启用；触屏保留系统默认行为 */
@media (pointer: fine) {
  * { cursor: none !important; }
}

body {
  margin: 0;
  font-family: 'DM Sans', sans-serif;
  background: var(--bg);
  color: var(--text);
  min-height: 100vh;
  overflow-x: hidden;
}

body::after {
  content: "";
  position: fixed;
  top: 0; left: 0; width: 100vw; height: 100vh;
  pointer-events: none;
  z-index: 9999;
  opacity: 0.02;
  mix-blend-mode: multiply;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.8' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
}

h1, h2, h3, h4, h5, h6 {
  font-family: 'DM Serif Display', serif;
  font-weight: normal;
  margin: 0;
}

a {
  color: inherit;
  text-decoration: none;
}

/* Custom Cursor */
.custom-cursor {
  position: fixed;
  top: 0; left: 0;
  width: 16px; height: 16px;
  background: var(--accent);
  border-radius: 50%;
  pointer-events: none;
  z-index: 10000;
  transform: translate3d(-100px, -100px, 0);
  margin: -8px 0 0 -8px;
  mix-blend-mode: normal;
  opacity: 0.8;
  transition: width 0.3s cubic-bezier(0.25, 1, 0.5, 1), 
              height 0.3s cubic-bezier(0.25, 1, 0.5, 1),
              background 0.3s ease,
              margin 0.3s cubic-bezier(0.25, 1, 0.5, 1);
  box-shadow: 0 0 16px var(--accent-glow);
}

.custom-cursor.cursor-hover {
  width: 50px;
  height: 50px;
  margin: -25px 0 0 -25px;
  background: rgba(194, 8, 6, 0.05);
  border: 1.5px solid var(--accent);
  box-shadow: 0 0 30px var(--accent-glow);
  opacity: 1;
}

/* 触屏 / 无 hover 能力设备不渲染自定义红点光标 */
@media (pointer: coarse), (hover: none) {
  .custom-cursor { display: none !important; }
}
</style>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  position: fixed;
  top: 0; left: 0; right: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  box-shadow: 0 4px 20px rgba(0,0,0,0.02);
}

.header-inner {
  max-width: 1440px;
  margin: 0 auto;
  padding: 1rem 2rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.brand {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.logo-img {
  display: block;
  height: 48px;
  width: auto;
  max-width: min(200px, 42vw);
  object-fit: contain;
  object-position: left center;
  transition: opacity 0.25s ease;
}

.brand:hover .logo-img {
  opacity: 0.88;
}

.logo-img--footer {
  height: 42px;
  max-width: 180px;
}

.nav {
  display: flex;
  gap: 2.5rem;
}

.nav-link {
  font-size: 0.95rem;
  font-weight: 500;
  color: var(--muted);
  position: relative;
  transition: color 0.3s ease;
}

.nav-link--inline {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
}

.nav-badge {
  position: absolute;
  top: -8px;
  right: -18px;
  background: var(--accent);
  color: white;
  font-size: 0.7rem;
  font-weight: 700;
  padding: 0 5px;
  min-width: 18px;
  height: 18px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 5px rgba(194, 8, 6, 0.3);
  transform: scale(0.9);
  border: 1.5px solid var(--surface);
}

.nav-link-btn {
  border: none;
  background: transparent;
  padding: 0;
  font: inherit;
}

.nav-link:hover {
  color: var(--text);
}

.nav-link::after {
  content: '';
  position: absolute;
  bottom: -4px; left: 0;
  width: 0; height: 2px;
  background: var(--accent);
  transition: width 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}

.nav-link:hover::after {
  width: 100%;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 1.25rem;
}

.btn-create {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0.5rem 1rem;
  background: var(--accent);
  color: white;
  border-radius: 20px;
  font-weight: 600;
  font-size: 0.9rem;
  text-decoration: none;
  transition: all 0.2s ease;
  box-shadow: 0 4px 12px rgba(194, 8, 6, 0.2);
}

.btn-create:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(194, 8, 6, 0.3);
  color: white;
}

.search-box-outer {
  position: relative;
  z-index: 50;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  background: #ffffff;
  padding: 0.5rem 1rem;
  border-radius: 20px;
  border: 1px solid var(--border);
  box-shadow: 0 2px 8px rgba(0,0,0,0.02);
  transition: border-color 0.3s ease, box-shadow 0.3s ease;
}

.search-box:hover, .search-box:focus-within {
  border-color: var(--accent);
  box-shadow: 0 4px 12px var(--accent-glow);
}

.search-box input {
  background: none;
  border: none;
  color: var(--text);
  font-family: inherit;
  font-size: 0.9rem;
  outline: none;
  width: 128px;
  transition: width 0.3s ease;
}

.search-box input:focus {
  width: 200px;
}

.search-suggest {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  right: 0;
  min-width: 280px;
  max-height: min(70vh, 320px);
  overflow: auto;
  background: var(--surface);
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 14px;
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.12);
  padding: 0.35rem 0;
}

.search-suggest-hint {
  margin: 0;
  padding: 0.65rem 1rem;
  font-size: 0.82rem;
  color: var(--muted);
  line-height: 1.45;
}

.search-suggest-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.search-suggest-item {
  margin: 0;
}

.search-suggest-link {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  padding: 0.5rem 0.85rem;
  text-decoration: none;
  color: inherit;
  transition: background 0.15s ease;
}

.search-suggest-link:hover {
  background: rgba(194, 8, 6, 0.06);
}

.search-suggest-av {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  background: rgba(194, 8, 6, 0.12);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.75rem;
  font-weight: 700;
}

.search-suggest-av img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.search-suggest-text {
  display: flex;
  flex-direction: column;
  gap: 0.1rem;
  min-width: 0;
}

.search-suggest-name {
  font-weight: 600;
  font-size: 0.88rem;
  color: var(--text);
}

.search-suggest-sub {
  font-size: 0.72rem;
  color: var(--muted);
}

.search-suggest-all {
  display: block;
  margin: 0.25rem 0.65rem 0.35rem;
  padding: 0.45rem 0.5rem;
  font-size: 0.82rem;
  font-weight: 600;
  color: var(--accent);
  text-align: center;
  text-decoration: none;
  border-radius: 10px;
}

.search-suggest-all:hover {
  background: rgba(194, 8, 6, 0.08);
}

.search-box input::placeholder {
  color: var(--muted);
}

.search-box svg {
  color: var(--muted);
}

.btn-login {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--accent);
  color: #fff;
  border: none;
  padding: 0.6rem 1.25rem;
  border-radius: 20px;
  font-family: inherit;
  font-weight: 600;
  font-size: 0.9rem;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  text-decoration: none;
}

.btn-login:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px var(--accent-glow);
}

.btn-login--ghost {
  background: transparent;
  color: var(--accent);
  border: 1.5px solid rgba(194, 8, 6, 0.35);
  box-shadow: none;
}

.btn-login--ghost:hover {
  background: rgba(194, 8, 6, 0.06);
  box-shadow: none;
}

.header-user {
  position: relative;
}

.header-user-trigger {
  list-style: none;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  padding: 0.35rem 0.5rem 0.35rem 0.35rem;
  border-radius: 999px;
  border: 1px solid var(--border);
  background: #fff;
  transition: border-color 0.2s, box-shadow 0.2s;
  font-family: inherit;
  font-size: 0.9rem;
  color: var(--text);
}

.header-user-trigger::-webkit-details-marker {
  display: none;
}

.header-user:hover .header-user-trigger,
.header-user[open] .header-user-trigger {
  border-color: rgba(194, 8, 6, 0.35);
  box-shadow: 0 4px 14px rgba(194, 8, 6, 0.1);
}

.header-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(194, 8, 6, 0.12);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.85rem;
  font-weight: 700;
  overflow: hidden;
  flex-shrink: 0;
}

.header-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.header-user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding-right: 0.25rem;
}

.header-user-menu {
  position: absolute;
  right: 0;
  top: calc(100% + 8px);
  min-width: 200px;
  padding: 0.75rem;
  background: #fff;
  border-radius: 14px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.1);
  z-index: 200;
}

.header-user-profile-info {
  padding: 0.5rem 0.75rem;
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
}
.header-user-level {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  margin-top: 0.2rem;
}
.level-progress-container {
  margin-top: 0.4rem;
}
.level-progress-bar {
  height: 6px;
  background: var(--surface-hover);
  border-radius: 3px;
  overflow: hidden;
  border: 1px solid rgba(0,0,0,0.05);
}
.level-progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #FF9800 0%, #FF5722 100%);
  border-radius: 3px;
  transition: width 0.3s ease;
}
.level-progress-text {
  font-size: 0.7rem;
  color: var(--muted);
  text-align: right;
  margin-top: 0.25rem;
  font-family: monospace;
}
.points-rules {
  padding: 0.4rem 0.75rem;
  background: rgba(194, 8, 6, 0.03);
  border-radius: 8px;
  margin: 0.3rem 0;
}
.rules-title {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--text);
  margin-bottom: 0.25rem;
}
.rules-list {
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 0.7rem;
  color: var(--muted);
}
.rules-list li {
  margin-bottom: 0.15rem;
}
.rules-list li::before {
  content: "• ";
  color: var(--accent);
}
.lv-badge {
  color: white;
  font-size: 0.7rem;
  font-weight: 800;
  padding: 0.1rem 0.35rem;
  border-radius: 4px;
  line-height: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.lv-badge-sm {
  font-size: 0.65rem;
  padding: 0.1rem 0.35rem;
}
.lv-1 { background: linear-gradient(135deg, #9E9E9E 0%, #757575 100%); }
.lv-2 { background: linear-gradient(135deg, #8BC34A 0%, #4CAF50 100%); }
.lv-3 { background: linear-gradient(135deg, #03A9F4 0%, #0288D1 100%); }
.lv-4 { background: linear-gradient(135deg, #9C27B0 0%, #673AB7 100%); }
.lv-5 { background: linear-gradient(135deg, #FF9800 0%, #FF5722 100%); }
.lv-6 { background: linear-gradient(135deg, #F44336 0%, #D32F2F 100%); box-shadow: 0 0 8px rgba(244, 67, 54, 0.4); }

.lv-title {
  font-size: 0.75rem;
  color: var(--accent);
  font-weight: 600;
}
.menu-divider {
  height: 1px;
  background: var(--border);
  margin: 0.25rem 0;
}

.header-user-meta {
  display: block;
  font-size: 0.8rem;
  color: var(--muted);
  font-family: monospace;
}

.header-menu-link {
  display: block;
  padding: 0.5rem 0.75rem;
  border-radius: 10px;
  color: var(--text);
  font-size: 0.88rem;
  margin-bottom: 0.3rem;
}

.header-menu-link:hover {
  background: rgba(194, 8, 6, 0.06);
  color: var(--accent);
}

.header-menu-btn {
  width: 100%;
  text-align: left;
  padding: 0.55rem 0.75rem;
  border: none;
  border-radius: 10px;
  background: rgba(194, 8, 6, 0.06);
  color: var(--accent);
  font-family: inherit;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.header-menu-btn:hover {
  background: rgba(194, 8, 6, 0.12);
}

.main {
  flex: 1;
  padding-top: 80px;
  width: 100%;
}

.footer {
  border-top: 1px solid rgba(0,0,0,0.05);
  padding: 4rem 2rem;
  margin-top: 4rem;
  background: rgba(255,255,255,0.4);
}

.footer-inner {
  max-width: 1440px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.footer-brand {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.5rem;
}

.footer-brand p {
  color: var(--muted);
  font-size: 0.9rem;
  margin: 0;
}

.footer-links {
  display: flex;
  gap: 1.5rem;
}

.footer-links a {
  color: var(--muted);
  font-size: 0.9rem;
  transition: color 0.3s ease;
}

.footer-links a:hover {
  color: var(--accent);
}

/* ===== 移动端 / PWA / 原生壳适配 ===== */
.mobile-tabbar { display: none; }

/* 断点同时覆盖窄视口与触屏设备（部分 WebView 上报的 CSS 宽度偏大，只看宽度会漏掉手机） */
@media (max-width: 900px), (pointer: coarse) {
  .layout { overflow-x: hidden; }
  .header-inner {
    padding: calc(0.55rem + env(safe-area-inset-top, 0px)) 0.85rem 0.55rem;
    gap: 0.5rem;
    flex-wrap: nowrap;
    min-width: 0;
  }
  .brand { min-width: 0; flex-shrink: 1; }
  .logo-img { height: 32px; max-width: 128px; }
  .nav { display: none; }
  .search-box-outer { display: none; } /* 搜索入口集中在探索页 */
  /* 顶部只保留「用户/登录」一个入口；发帖交给底部 Tab，避免右侧按钮被屏幕边缘裁掉 */
  .header-actions { gap: 0.4rem; flex-shrink: 0; min-width: 0; }
  .btn-create { display: none; }
  .btn-login { padding: 0.4rem 0.75rem; font-size: 0.8rem; }
  .header-user-name, .btn-login--ghost { display: none; }
  .header-user-trigger { gap: 0.3rem; }
  /* tabbar 是 fixed，页脚必须完整排在它上方；统一在 layout 留白，避免最后一截被盖住 */
  .layout { padding-bottom: calc(76px + env(safe-area-inset-bottom, 0px)); }
  .main { padding-bottom: 0; }
  .footer { padding: 2rem 1rem 1.5rem; margin-top: 2rem; }
  .footer-inner { flex-direction: column; gap: 0.75rem; align-items: flex-start; }
  .footer-brand p { font-size: 0.82rem; }
  .footer-links { gap: 1rem; }

  .mobile-tabbar {
    display: flex;
    position: fixed;
    left: 0; right: 0; bottom: 0;
    width: 100%;
    box-sizing: border-box;
    z-index: 200;
    justify-content: space-around;
    align-items: center;
    background: rgba(255, 255, 255, 0.94);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    border-top: 1px solid var(--border);
    box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.04);
    padding: 0.4rem 0.25rem calc(0.4rem + env(safe-area-inset-bottom, 0px));
  }
  .tab-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    flex: 1;
    min-width: 0;
    padding: 0.2rem 0;
    font-size: 0.7rem;
    color: var(--muted);
    border: none;
    background: transparent;
    font-family: inherit;
  }
  .tab-item.active { color: var(--accent); font-weight: 600; }
  .tab-item--primary { color: var(--accent); }
  .tab-icon-wrap { position: relative; display: inline-flex; }
  .tab-dot {
    position: absolute;
    top: -2px; right: -4px;
    width: 8px; height: 8px;
    border-radius: 50%;
    background: var(--accent);
    border: 1.5px solid #fff;
  }
}
</style>