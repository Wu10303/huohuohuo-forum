<script setup>
import { onMounted, ref, watch, onUnmounted, nextTick } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { resolvePostImageUrl, handleImageError } from '../config/runtime'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from '../utils/avatar'
import { getUserLevelInfo } from '../utils/level'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const posts = ref([])
const users = ref([])

const sort = ref('recommend')
const keyword = ref(route.query.q || '')

const trendingTopics = ref([])

async function loadTrendingTopics() {
  try {
    const { data } = await http.get('/forum/topics/trending', { params: { limit: 10 } })
    if (data.code === 200) {
      trendingTopics.value = data.data ?? []
    }
  } catch (e) {
    console.error('加载热门话题失败', e)
  }
}

function handleTopicClick(topic) {
  if (keyword.value === `#${topic}#`) {
    // 再次点击取消筛选
    keyword.value = ''
  } else {
    keyword.value = `#${topic}#`
  }
  
  // 更新 URL query 使得刷新不丢失状态
  router.replace({ query: { ...route.query, q: keyword.value || undefined } })
  onSearch()
}

function handleTopicsWheel(e) {
  if (e.deltaY !== 0) {
    const slider = e.currentTarget
    const maxScrollLeft = slider.scrollWidth - slider.clientWidth
    
    // 如果向下滚（向右滑），且已经到底部了，则放行默认滚动行为（滚动页面）
    if (e.deltaY > 0 && slider.scrollLeft >= maxScrollLeft - 1) {
      return
    }
    // 如果向上滚（向左滑），且已经到最左边了，则放行默认滚动行为（滚动页面）
    if (e.deltaY < 0 && slider.scrollLeft <= 0) {
      return
    }
    
    e.preventDefault()
    // 减缓滚动速度，并将行为设为 smooth 平滑滚动
    slider.scrollBy({
      left: e.deltaY * 0.6,
      behavior: 'smooth'
    })
  }
}

// 瀑布流列数据
const columns = ref([[], [], []])
let resizeObserver = null

function formatTime(t) {
  if (!t) return ''
  return dayjs(t).fromNow()
}

// 提取封面图：失效的小红书外链映射到本地品牌封面，APP 模式下其余相对路径补全为绝对地址
function getCoverImage(post) {
  return resolvePostImageUrl(findCoverImage(post), post?.id ?? 0)
}

function findCoverImage(post) {
  if (post.videoCoverUrl) return post.videoCoverUrl
  if (post.imageUrls) {
    let urlsStr = post.imageUrls
    if (urlsStr.startsWith('[') && urlsStr.endsWith(']')) {
      try {
        const arr = JSON.parse(urlsStr.replace(/'/g, '"'))
        if (Array.isArray(arr) && arr.length > 0) return arr[0]
      } catch {
        urlsStr = urlsStr.slice(1, -1)
      }
    }
    const urls = urlsStr.split(',')
    if (urls.length > 0) {
      const first = urls[0].trim().replace(/^['"]|['"]$/g, '')
      if (first) return first
    }
  }
  return null
}

// 瀑布流排版算法：寻找高度最短的列
function distributeToColumns(postList) {
  const isMobile = window.innerWidth <= 768
  const isTablet = window.innerWidth <= 1024
  const colCount = isMobile ? 1 : (isTablet ? 2 : 3)
  
  const newColumns = Array.from({ length: colCount }, () => [])
  const colHeights = Array(colCount).fill(0)
  
  postList.forEach(post => {
    // 估算卡片高度 (图片比例随机化一点模拟，实际应当等图片加载或后端传长宽比)
    const cover = getCoverImage(post)
    const estimatedImgHeight = cover ? 130 + Math.random() * 15 : 0
    const textHeight = 80 // 标题和底部信息的大致高度
    const totalHeight = estimatedImgHeight + textHeight
    
    // 找到当前最短的列
    let minIndex = 0
    for (let i = 1; i < colCount; i++) {
      if (colHeights[i] < colHeights[minIndex]) {
        minIndex = i
      }
    }
    
    newColumns[minIndex].push(post)
    colHeights[minIndex] += totalHeight
  })
  
  columns.value = newColumns
}

// 后端分页参数是 page + size（原来传的 limit 会被忽略，每页永远只有 20 条）
const PAGE_SIZE = 20
const page = ref(1)
const hasMore = ref(false)
const loadingMore = ref(false)
// 每次请求独立编号，只允许最新请求写入状态，避免旧响应覆盖新筛选结果。
let postsRequestSeq = 0
let usersRequestSeq = 0

async function loadPosts(reset = true) {
  const requestSeq = ++postsRequestSeq
  const requestedPage = reset ? 1 : page.value
  if (reset) {
    page.value = 1
    posts.value = []
    loading.value = true
  } else {
    loadingMore.value = true
  }
  error.value = ''
  try {
    const { data } = await http.get('/forum/posts/explore', {
      params: { page: requestedPage, size: PAGE_SIZE, sort: sort.value, keyword: keyword.value.trim() },
    })
    if (requestSeq !== postsRequestSeq) return
    if (data.code === 200) {
      const list = data.data ?? []
      posts.value = reset ? list : posts.value.concat(list)
      hasMore.value = list.length === PAGE_SIZE
      distributeToColumns(posts.value)
    } else {
      error.value = data.message || '加载失败'
    }
  } catch (e) {
    if (requestSeq === postsRequestSeq) {
      error.value = e.response?.data?.message || e.message || '网络错误'
    }
  } finally {
    if (requestSeq === postsRequestSeq) {
      loading.value = false
      loadingMore.value = false
    }
  }
}

async function loadMore() {
  if (loading.value || loadingMore.value || !hasMore.value) return
  page.value += 1
  await loadPosts(false)
}

async function loadUsers() {
  const requestSeq = ++usersRequestSeq
  const q = keyword.value.trim()
  if (!q) {
    users.value = []
    return
  }
  users.value = []
  try {
    const { data } = await http.get('/search', { params: { keyword: q, type: 'user', page: 1, size: 20 } })
    if (requestSeq !== usersRequestSeq) return
    if (data.code === 200) {
      users.value = data.data?.users ?? []
    }
  } catch {
    if (requestSeq === usersRequestSeq) users.value = []
  }
}

async function onSearch() {
  await Promise.all([loadPosts(), loadUsers()])
}

watch(() => route.query.q, async (newQ) => {
  if (newQ !== undefined) {
    keyword.value = newQ
    await onSearch()
  }
})

watch(sort, async () => {
  await loadPosts()
})

// 防止由于图片加载触发 ResizeObserver 死循环
let lastClientWidth = 0

onMounted(() => {
  onSearch()
  loadTrendingTopics()
  
  lastClientWidth = document.body.clientWidth
  
  resizeObserver = new ResizeObserver((entries) => {
    if (posts.value.length > 0) {
      // 只有当窗口宽度真正改变时，才重新计算瀑布流列。
      // 如果只是高度变化（如图片加载导致的高度撑开），则忽略，避免死循环！
      const newWidth = document.body.clientWidth
      if (newWidth !== lastClientWidth) {
        lastClientWidth = newWidth
        nextTick(() => {
          distributeToColumns(posts.value)
        })
      }
    }
  })
  resizeObserver.observe(document.body)
})

onUnmounted(() => {
  if (resizeObserver) resizeObserver.disconnect()
})
</script>

<template>
  <div class="page explore">
    <header class="page-hero">
      <h1 class="page-hero-title">探索</h1>
      <p class="page-hero-desc">发现社区热门内容与新朋友</p>
      <div class="tools">
        <div class="search-bar">
          <IconSearch :size="16" class="search-icon" />
          <input
            v-model="keyword"
            class="search-input"
            placeholder="搜索帖子或用户"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="divider"></div>
        <div class="sort-tabs">
          <button class="btn-ghost" :class="{ active: sort === 'recommend' }" @click="sort = 'recommend'">综合</button>
          <button class="btn-ghost" :class="{ active: sort === 'latest' }" @click="sort = 'latest'">最新</button>
          <button class="btn-ghost" :class="{ active: sort === 'hottest' }" @click="sort = 'hottest'">最热</button>
          <button class="btn-ghost" :class="{ active: sort === 'featured' }" @click="sort = 'featured'">精华</button>
        </div>
      </div>
      
      <div v-if="trendingTopics.length > 0" class="topics-slider-container">
        <div class="topics-slider" @wheel="handleTopicsWheel">
          <button 
            v-for="t in trendingTopics" 
            :key="t" 
            class="topic-chip" 
            :class="{ active: keyword === `#${t}#` }"
            @click="handleTopicClick(t)"
          >
            <IconHash :size="14" class="topic-ic" />
            <span>{{ t }}</span>
          </button>
        </div>
      </div>
    </header>

    <section v-if="users.length" class="panel mb">
      <h3 class="section-title">用户发现</h3>
      <ul class="user-list">
        <li v-for="u in users" :key="u.id" class="user-item">
          <div class="avatar">
            <img
              v-if="isAvatarImageUrl(u.avatar)"
              :src="resolveAvatarSrc(u.avatar)"
              alt=""
              class="avatar-img"
              referrerpolicy="no-referrer"
            />
            <template v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</template>
          </div>
          <div>
            <RouterLink :to="`/u/${u.id}`" class="user-name">{{ u.nickname || u.username }}</RouterLink>
            <p class="user-meta">@{{ u.username }}</p>
          </div>
        </li>
      </ul>
    </section>

    <div class="waterfall-container">
      <p v-if="loading" class="state muted">加载中…</p>
      <p v-else-if="error" class="state err">{{ error }}</p>
      <p v-else-if="!posts.length" class="state muted">暂无帖子，去首页逛逛吧</p>
      
      <div v-else class="waterfall-grid">
        <!-- 瀑布流列 -->
        <div v-for="(col, colIndex) in columns" :key="colIndex" class="waterfall-col">
          <RouterLink 
            v-for="p in col" 
            :key="p.id" 
            :to="`/post/${p.id}`" 
            class="waterfall-card"
          >
            <!-- 封面图 -->
            <div class="card-cover-wrap" v-if="getCoverImage(p)">
              <!-- referrerPolicy="no-referrer" 解决小红书等外链图片防盗链 403 闪烁死循环问题 -->
              <img :src="getCoverImage(p)" class="card-cover" loading="lazy" alt="封面" @error="handleImageError" />
              <div v-if="p.videoUrl" class="video-indicator">
                <IconVideo :size="24" />
              </div>
            </div>
            
            <!-- 内容信息 -->
            <div class="card-info">
              <h3 class="card-title">
                <span v-if="p.isTop === 1" class="badge badge-top">置顶</span>
                <span v-if="p.isFeatured === 1" class="badge badge-featured">精华</span>
                {{ p.title }}
              </h3>
              
              <div class="card-footer">
                <div class="card-author">
                  <div class="card-avatar">
                    <img v-if="isAvatarImageUrl(p.authorAvatar)" :src="resolveAvatarSrc(p.authorAvatar)" alt="" referrerpolicy="no-referrer" />
                    <template v-else>{{ avatarFallbackLetter(p.authorNickname, '') }}</template>
                  </div>
                  <span class="card-author-name">{{ p.authorNickname || '匿名' }}</span>
                  <span class="lv-badge lv-badge-sm" :class="`lv-${getUserLevelInfo(p.authorPoints).level}`">
                    Lv.{{ getUserLevelInfo(p.authorPoints).level }}
                  </span>
                </div>
                <div class="card-likes">
                  <IconHeart :size="14" class="like-icon" />
                  <span>{{ p.likeCount ?? 0 }}</span>
                </div>
              </div>
            </div>
          </RouterLink>
        </div>
      </div>

      <div v-if="posts.length && hasMore" class="load-more-wrap">
        <button class="btn-ghost" :disabled="loadingMore" @click="loadMore">
          {{ loadingMore ? '加载中…' : '加载更多' }}
        </button>
      </div>
      <p v-else-if="posts.length && !loading" class="state muted">已经到底啦</p>
    </div>
  </div>
</template>

<style scoped>
.load-more-wrap { display: flex; justify-content: center; padding: 1.5rem 0; }
.explore { max-width: 1200px; margin: 0 auto; padding: 0 1.25rem 4rem; }
.page-hero { margin-bottom: 2rem; display: flex; flex-direction: column; align-items: center; text-align: center; }
.page-hero-title { font-family: 'DM Serif Display', serif; font-size: 2.5rem; margin: 0 0 .5rem; color: var(--text); }
.page-hero-desc { margin: 0 0 1.5rem; color: var(--muted); font-size: 1.1rem; }

.tools { 
  display: flex; 
  flex-wrap: wrap; 
  gap: 1.5rem; 
  align-items: center; 
  justify-content: center; 
  background: var(--surface); 
  padding: 0.6rem 1.5rem; 
  border-radius: 24px; 
  box-shadow: 0 12px 36px rgba(0,0,0,0.04); 
  border: 1px solid var(--border); 
}
.search-bar {
  display: flex;
  align-items: center;
  background: var(--surface-hover);
  border-radius: 16px;
  padding: 0 1rem;
  transition: all 0.2s;
  border: 1px solid transparent;
}
.search-bar:focus-within {
  background: var(--surface);
  border-color: var(--accent);
  box-shadow: 0 0 0 3px rgba(194, 8, 6, .1);
}
.search-icon {
  color: var(--muted);
  margin-right: 0.5rem;
}
.search-input { 
  width: 240px; 
  border: none; 
  background: transparent; 
  padding: .65rem 0; 
  font: inherit; 
}
.search-input:focus { outline: none; }

.divider {
  width: 1px;
  height: 24px;
  background: var(--border);
}

.sort-tabs {
  display: flex;
  gap: 0.5rem;
}
.btn-ghost { background: transparent; border: none; color: var(--muted); font-weight: 600; border-radius: 12px; padding: 0.6rem 1rem; cursor: pointer; transition: all 0.2s; }
.btn-ghost:hover { background: var(--surface-hover); color: var(--text); }
.btn-ghost.active { background: var(--accent); color: white; box-shadow: 0 4px 12px rgba(194,8,6,0.2); }

/* Topics Slider */
.topics-slider-container {
  width: 100%;
  margin-top: 1.5rem;
  overflow: hidden;
}
.topics-slider {
  display: flex;
  gap: 0.8rem;
  overflow-x: auto;
  padding-bottom: 0.5rem;
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none;  /* IE and Edge */
}
.topics-slider::-webkit-scrollbar {
  display: none; /* Chrome, Safari, Opera */
}

.topic-chip {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.5rem 1.1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 20px;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--text);
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.2, 0, 0, 1);
  box-shadow: 0 2px 8px rgba(0,0,0,0.02);
}
.topic-chip:hover {
  background: var(--surface-hover);
  transform: translateY(-1px);
  border-color: rgba(194, 8, 6, 0.2);
}
.topic-ic {
  color: var(--accent);
}
.topic-chip.active {
  background: var(--accent);
  color: white;
  border-color: var(--accent);
  box-shadow: 0 4px 12px rgba(194, 8, 6, 0.25);
}
.topic-chip.active .topic-ic {
  color: white;
}

/* Waterfall Grid */
.waterfall-container { margin-top: 1rem; }
.waterfall-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1.5rem;
  align-items: start;
}
@media (max-width: 1024px) {
  .waterfall-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 768px) {
  .waterfall-grid { grid-template-columns: 1fr; }
}

.waterfall-col {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

/* Card Style */
.waterfall-card {
  display: flex;
  flex-direction: column;
  background: var(--surface);
  border-radius: 16px;
  overflow: hidden;
  text-decoration: none;
  border: 1px solid var(--border);
  box-shadow: 0 4px 12px rgba(0,0,0,0.02);
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1), box-shadow 0.3s;
}
.waterfall-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(0,0,0,0.08);
}

.card-cover-wrap {
  width: 100%;
  position: relative;
  background: var(--surface-hover);
  /* 横版小长条封面：固定比例，不再让竖版大图撑高卡片 */
  aspect-ratio: 2.5 / 1;
  overflow: hidden;
}
.card-cover {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  border-bottom: 1px solid rgba(0,0,0,0.02);
}
.video-indicator {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(0,0,0,0.5);
  color: white;
  border-radius: 50%;
  padding: 6px;
  display: flex;
  backdrop-filter: blur(4px);
}

.card-info {
  padding: 1rem 1rem 1.2rem;
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
}

.card-title {
  margin: 0;
  font-size: 1.05rem;
  font-weight: 600;
  color: var(--text);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.badge { display: inline-flex; padding: 0.1rem 0.4rem; border-radius: 4px; font-size: 0.75rem; font-weight: 700; flex-shrink: 0; vertical-align: bottom; margin-right: 4px; }
.badge-top { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.badge-featured { background: rgba(255, 152, 0, 0.1); color: #ff9800; border: 1px solid rgba(255, 152, 0, 0.3); }

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 0.2rem;
}

.card-author {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.card-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--surface-hover);
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.7rem;
  font-weight: bold;
  color: var(--muted);
  border: 1px solid rgba(0,0,0,0.05);
}
.card-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-author-name {
  font-size: 0.85rem;
  color: var(--muted);
  max-width: 120px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-likes {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  color: var(--muted);
  font-size: 0.85rem;
  transition: color 0.2s;
}
.waterfall-card:hover .like-icon {
  color: var(--accent);
}

.state { padding: 2rem 1.5rem; margin: 0; text-align: center; }
.muted { color: var(--muted); }
.err { color: #c62828; }
.panel { background: var(--surface); border-radius: 16px; border: 1px solid rgba(0, 0, 0, 0.05); box-shadow: 0 12px 36px rgba(0, 0, 0, 0.04); padding: 0.5rem 0; }
.mb { margin-bottom: 1rem; padding: .8rem 1rem; }
.section-title { margin: .2rem 0 .65rem; font-family: 'DM Sans', sans-serif; font-size: .98rem; font-weight: 600; }
.user-list { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(auto-fill,minmax(220px,1fr)); gap: .55rem; }
.user-item { display:flex; gap:.6rem; align-items:center; padding: .5rem; border:1px solid rgba(0,0,0,.05); border-radius: 10px; }
.avatar { width: 34px; height: 34px; border-radius: 50%; background: rgba(194,8,6,.12); color: var(--accent); display:flex; align-items:center; justify-content:center; font-weight:700; overflow: hidden; flex-shrink: 0; }
.avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.user-name { font-weight: 600; }
.user-name:hover { color: var(--accent); }
.user-meta { margin: .1rem 0 0; color: var(--muted); font-size: .76rem; }

/* 手机 / 触屏：封面再扁一点，让一屏能看到更多卡片 */
@media (max-width: 900px), (pointer: coarse) {
  .card-cover-wrap { aspect-ratio: 2.8 / 1; }
  .card-info { padding: .8rem .9rem 1rem; gap: .6rem; }
}
</style>
