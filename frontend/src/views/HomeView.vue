<script setup>
import { onMounted, ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import { http } from '../api/http'
import { useAuth } from '../composables/auth'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from '../utils/avatar'
import { getUserLevelInfo } from '../utils/level'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const { isLoggedIn } = useAuth()

const loading = ref(true)
const categories = ref([])
const recentThreads = ref([])
const forumStats = ref({
  totalMembers: "0",
  totalThreads: "0",
  totalPosts: "0",
  onlineUsers: "0",
  newMembersToday: 0
})
const topMembers = ref([])
const recentActivities = ref([])

function pickIcon(categoryName = '') {
  if (categoryName.includes('美食')) return '🍜'
  if (categoryName.includes('旅行') || categoryName.includes('摄影')) return '📷'
  if (categoryName.includes('运动')) return '🏃'
  if (categoryName.includes('游戏')) return '🎮'
  if (categoryName.includes('音乐')) return '🎵'
  if (categoryName.includes('读书') || categoryName.includes('影音')) return '📚'
  if (categoryName.includes('AI')) return '🤖'
  if (categoryName.includes('前端')) return '⚡'
  if (categoryName.includes('后端')) return '⚙️'
  return '💬'
}

const displayGroups = computed(() => {
  if (!categories.value.length) return []
  const firstPostByCategory = new Map()
  recentThreads.value.forEach((thread) => {
    if (!firstPostByCategory.has(thread.categoryId)) {
      firstPostByCategory.set(thread.categoryId, thread)
    }
  })
  return [{
    id: 'all-categories',
    name: '论坛分区',
    nodes: categories.value.map((c) => {
      const lp = firstPostByCategory.get(c.id)
      return {
        id: c.id,
        name: c.name,
        desc: c.description || '进入分区查看最新讨论',
        icon: pickIcon(c.name),
        threads: c.threadCount || 0,
        posts: (c.threadCount || 0) + (c.replyTotal || 0),
        today: 0,
        lastPost: lp
          ? {
              title: lp.title,
              author: lp.author,
              time: lp.lastReplyTime,
              avatar: lp.authorAvatar || '',
            }
          : { title: '暂无帖子', author: '系统', time: '-', avatar: '' },
      }
    }),
  }]
})

const fetchRecentPosts = async () => {
  try {
    const { data } = await http.get('/forum/posts/recent?limit=10')
    if (data.code === 200 && data.data && data.data.length > 0) {
      recentThreads.value = data.data.map(post => {
        // 根据 categoryId 反查板块名称
        let categoryName = "综合讨论"
        const remoteCat = categories.value.find(c => Number(c.id) === Number(post.categoryId))
        if (remoteCat) categoryName = remoteCat.name

        return {
          id: post.id,
          categoryId: Number(post.categoryId),
          title: post.title,
          category: categoryName,
          author: post.authorNickname || '匿名用户',
          authorAvatar: post.authorAvatar || '',
          authorPoints: post.authorPoints || 0,
          replies: post.replyCount,
          views: post.viewCount,
          lastReplyTime: dayjs(post.createTime).fromNow(),
          isTop: post.isTop,
          isFeatured: post.isFeatured
        }
      })
    } else {
      recentThreads.value = []
    }
  } catch (e) {
    console.error("加载最新帖子失败", e)
    recentThreads.value = []
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const { data } = await http.get('/forum/categories')
    if (data.code === 200) categories.value = data.data ?? []
  } catch (e) {
    console.error("加载分类失败，使用默认配置", e)
  }

  // 获取首页假数据 (统计、成员、动态、分组)
  try {
    const { data } = await http.get('/forum/home/mockData')
    if (data.code === 200) {
      forumStats.value = data.data.forumStats || {}
      topMembers.value = data.data.topMembers || []
      recentActivities.value = data.data.recentActivities || []
    }
  } catch (e) {
    console.error("加载首页动态数据失败", e)
  }
  
  await fetchRecentPosts()

  loading.value = false
  setTimeout(() => {
    document.querySelectorAll('.reveal-target').forEach((el, index) => {
      el.style.animationDelay = `${index * 100}ms`
      el.classList.add('revealed')
    })
  }, 100)
})
</script>

<template>
  <div class="home-container">

    <!-- Immersive Cinematic Hero -->
    <section class="hero-immersive reveal-target" aria-labelledby="hero-heading">
      <div class="hero-video-bg">
        <video src="/video/doubao_video.mp4" autoplay loop muted playsinline class="creative-video" aria-hidden="true"></video>
        <div class="hero-overlay"></div>
      </div>
      <div class="hero-content-glass">
        <div class="tagline-pill">
          <span class="pulse-dot"></span> 多元兴趣社区
        </div>
        <h1 id="hero-heading" class="hero-title-elegant">
          <span class="hero-title-line">每一次交流都有温度</span>
          <span class="hero-title-accent">每一个声音都被看见</span>
        </h1>
        <p class="hero-subtitle-light">
          游戏、美食、音乐、阅读、旅行、运动与日常闲聊——无论你关注什么，都能在这里遇见同好。已有 {{ forumStats.totalMembers }} 位成员在此分享生活与热爱。
        </p>
        <div class="hero-actions-row">
          <RouterLink to="/post/create" class="btn-glass-primary">发布新主题</RouterLink>
          <RouterLink to="/explore" class="btn-glass-secondary">逛逛社区</RouterLink>
        </div>
        <p v-if="!isLoggedIn" class="hero-footnote-light">登录后即可发帖与互动</p>
      </div>
    </section>

    <div class="content-wrapper">
      <!-- 主内容区：大型论坛核心列表 -->
      <div class="main-column">
        
        <!-- 循环渲染版块分组 -->
        <section v-for="group in displayGroups" :key="group.id" class="forum-group glass-panel reveal-target">
          <div class="group-header">
            <h2 class="group-title">{{ group.name }}</h2>
          </div>
          
          <div class="node-list">
            <RouterLink 
              v-for="node in group.nodes" 
              :key="node.id" 
              :to="`/category/${node.id}`" 
              class="node-row clickable"
            >
              <!-- 图标 -->
              <div class="node-icon-wrapper">
                <span class="node-icon">{{ node.icon }}</span>
              </div>
              
              <!-- 节点信息 -->
              <div class="node-info">
                <h3 class="node-name">
                  {{ node.name }}
                  <span v-if="node.today > 0" class="badge-today">今日 +{{ node.today }}</span>
                </h3>
                <p class="node-desc">{{ node.desc }}</p>
              </div>
              
              <!-- 统计数据 -->
              <div class="node-stats">
                <div class="stat-col">
                  <span class="stat-num">{{ node.threads }}</span>
                  <span class="stat-label">主题</span>
                </div>
                <div class="stat-col">
                  <span class="stat-num">{{ node.posts }}</span>
                  <span class="stat-label">贴子</span>
                </div>
              </div>
              
              <!-- 最后回复 -->
              <div class="node-lastpost">
                <div class="lp-avatar" aria-hidden="true">
                  <img
                    v-if="isAvatarImageUrl(node.lastPost.avatar)"
                    :src="resolveAvatarSrc(node.lastPost.avatar)"
                    alt=""
                    class="lp-avatar-img"
                    referrerpolicy="no-referrer"
                  />
                  <template v-else>{{ avatarFallbackLetter(node.lastPost.author, '') }}</template>
                </div>
                <div class="lp-details">
                  <div class="lp-title">{{ node.lastPost.title }}</div>
                  <div class="lp-meta">{{ node.lastPost.time }} · {{ node.lastPost.author }}</div>
                </div>
              </div>
            </RouterLink>
          </div>
        </section>
        <section v-if="!displayGroups.length" class="forum-group glass-panel reveal-target">
          <p class="empty-tip">暂无分区数据，请检查后端服务是否启动。</p>
        </section>

        <!-- 最新/热门主题表格 -->
        <section class="forum-group glass-panel reveal-target mt-6">
          <div class="group-header flex-between">
            <h2 class="group-title">最新主题</h2>
            <RouterLink to="/explore" class="view-more clickable">查看全部 →</RouterLink>
          </div>
          <div class="thread-list">
            <RouterLink v-for="thread in recentThreads" :key="thread.id" :to="`/post/${thread.id}`" class="thread-row clickable">
              <div class="thread-main">
                <span class="thread-cat-badge">{{ thread.category }}</span>
                <div class="thread-title-wrap">
                  <span v-if="thread.isTop === 1" class="badge badge-top">置顶</span>
                  <span v-if="thread.isFeatured === 1" class="badge badge-featured">精华</span>
                  <span class="thread-title">{{ thread.title }}</span>
                </div>
              </div>
              <div class="thread-author">
                {{ thread.author }}
                <span class="lv-badge lv-badge-sm" :class="`lv-${getUserLevelInfo(thread.authorPoints).level}`">Lv.{{ getUserLevelInfo(thread.authorPoints).level }}</span>
              </div>
              <div class="thread-stats">
                <span>{{ thread.replies }} 回复</span>
                <span class="divider">/</span>
                <span>{{ thread.views }} 浏览</span>
              </div>
              <div class="thread-time">{{ thread.lastReplyTime }}</div>
            </RouterLink>
            <p v-if="!recentThreads.length" class="empty-tip">暂无可展示的帖子</p>
          </div>
        </section>

      </div>

      <!-- 右侧边栏 -->
      <aside class="sidebar reveal-target">
        
        <!-- 论坛统计看板 -->
        <div class="glass-panel stats-panel">
          <h3 class="sidebar-title">社区数据</h3>
          <div class="stats-grid">
            <div class="stat-box">
              <span class="sb-num">{{ forumStats.totalMembers }}</span>
              <span class="sb-label">总会员</span>
            </div>
            <div class="stat-box">
              <span class="sb-num highlight">{{ forumStats.onlineUsers }}</span>
              <span class="sb-label">近期在线</span>
              <span class="sb-note">约15分钟内在线</span>
            </div>
            <div class="stat-box">
              <span class="sb-num">{{ forumStats.totalThreads }}</span>
              <span class="sb-label">总主题</span>
            </div>
            <div class="stat-box">
              <span class="sb-num">{{ forumStats.totalPosts }}</span>
              <span class="sb-label">总帖子</span>
            </div>
          </div>
          <div class="welcome-new">
            今日新加入 <strong>{{ forumStats.newMembersToday }}</strong> 位成员
          </div>
        </div>

        <!-- 活跃成员榜单 -->
        <div class="glass-panel mt-4">
          <h3 class="sidebar-title">荣誉榜单</h3>
          <p v-if="!topMembers.length" class="sidebar-empty">暂无榜单数据，发帖互动可积累积分</p>
          <ul v-else class="member-list">
            <li v-for="member in topMembers" :key="member.userId ?? member.name" class="member-li-wrap">
              <RouterLink :to="`/u/${member.userId}`" class="member-item member-item-link clickable">
                <div class="avatar">
                  <img
                    v-if="isAvatarImageUrl(member.avatar)"
                    :src="resolveAvatarSrc(String(member.avatar))"
                    alt=""
                    class="avatar-img"
                    referrerpolicy="no-referrer"
                  />
                  <template v-else>{{ avatarFallbackLetter(member.name, '') }}</template>
                </div>
                <div class="member-info">
                  <span class="member-name">{{ member.name }}</span>
                  <span class="member-role">{{ member.role }}</span>
                </div>
                <div class="member-points">{{ member.points }}</div>
              </RouterLink>
            </li>
          </ul>
        </div>

        <!-- 最新动态时间线 -->
        <div class="glass-panel mt-4">
          <h3 class="sidebar-title">全站动态</h3>
          <p v-if="!recentActivities.length" class="sidebar-empty">暂无动态，去分区里发条帖子吧</p>
          <ul v-else class="activity-list">
            <li v-for="(act, idx) in recentActivities" :key="idx" class="activity-item">
              <div class="act-dot"></div>
              <div class="act-content">
                <p><strong>{{ act.user }}</strong> {{ act.action }} <span class="act-target">{{ act.target }}</span></p>
                <span class="act-time">{{ act.time }}</span>
              </div>
            </li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
/* 容器 */
.home-container {
  max-width: 1440px;
  margin: 0 auto;
  padding: 0 2rem;
  position: relative;
}

/* 进场动画 */
.reveal-target { opacity: 0; transform: translateY(30px); }
.reveal-target.revealed { animation: revealUp 0.8s cubic-bezier(0.16, 1, 0.3, 1) forwards; }
@keyframes revealUp { to { opacity: 1; transform: translateY(0); } }

/* Immersive Cinematic Hero */
.hero-immersive {
  position: relative;
  width: 100%;
  max-width: 1440px;
  height: clamp(480px, 60vh, 600px);
  margin: 1rem auto 3rem;
  border-radius: 28px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 24px 64px rgba(194, 8, 6, 0.08), 0 0 0 1px rgba(0, 0, 0, 0.04);
}

.hero-video-bg {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  z-index: 1;
}

.creative-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transform: scale(1.05); /* 防止边缘漏出 */
}

.hero-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(
    135deg,
    rgba(0, 0, 0, 0.75) 0%,
    rgba(30, 0, 0, 0.65) 50%,
    rgba(194, 8, 6, 0.35) 100%
  );
  z-index: 2;
}

.hero-content-glass {
  position: relative;
  z-index: 3;
  text-align: center;
  padding: 2.5rem;
  max-width: 800px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.tagline-pill {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
  font-weight: 600;
  letter-spacing: 0.05em;
  color: #fff;
  background: rgba(255, 255, 255, 0.15);
  padding: 0.4rem 1rem;
  border-radius: 999px;
  margin-bottom: 1.5rem;
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.25);
  text-transform: uppercase;
}

.pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ff5252;
  box-shadow: 0 0 0 0 rgba(255, 82, 82, 0.7);
  animation: pulse 1.5s infinite cubic-bezier(0.66, 0, 0, 1);
}
@keyframes pulse {
  to { box-shadow: 0 0 0 10px rgba(255, 82, 82, 0); }
}

.hero-title-elegant {
  margin: 0 0 1.25rem;
  font-size: clamp(2.5rem, 5vw, 4rem);
  line-height: 1.15;
  letter-spacing: -0.02em;
  font-weight: 700;
  color: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  text-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

.hero-title-accent {
  font-family: 'DM Serif Display', serif;
  font-style: italic;
  font-weight: 400;
  color: #ffcccc; /* 柔和亮红色 */
  background: linear-gradient(135deg, #ffffff 0%, #ffcccc 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.hero-subtitle-light {
  font-size: clamp(1rem, 1.5vw, 1.15rem);
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.7;
  margin: 0 0 2rem;
  max-width: 36em;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

.hero-actions-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 1rem;
}

.btn-glass-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 52px;
  padding: 0 2rem;
  background: var(--accent);
  color: #fff;
  border-radius: 16px;
  font-family: inherit;
  font-size: 1rem;
  font-weight: 600;
  text-decoration: none;
  box-shadow: 0 8px 24px rgba(194, 8, 6, 0.4);
  transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}
.btn-glass-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 32px rgba(194, 8, 6, 0.5);
  background: #e50a08;
}

.btn-glass-secondary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 52px;
  padding: 0 2rem;
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 16px;
  font-family: inherit;
  font-size: 1rem;
  font-weight: 600;
  text-decoration: none;
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  transition: all 0.2s ease;
}
.btn-glass-secondary:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.5);
  transform: translateY(-2px);
}

.hero-footnote-light {
  margin: 1.25rem 0 0;
  font-size: 0.85rem;
  color: rgba(255, 255, 255, 0.6);
}

/* 布局 */
.content-wrapper { display: grid; grid-template-columns: minmax(0, 1fr) 340px; gap: 2rem; padding-bottom: 6rem; }
/* grid/flex 子项默认 min-width:auto，会被长标题撑宽，进而把整列/整行推到容器右侧之外 */
.main-column { min-width: 0; }
.mt-6 { margin-top: 2rem; }
.flex-between { display: flex; justify-content: space-between; align-items: center; }

/* 面板通用样式 (Light Theme) */
.glass-panel {
  background: var(--surface); border: 1px solid rgba(255, 255, 255, 0.9); border-radius: 16px;
  backdrop-filter: var(--glass-blur); -webkit-backdrop-filter: var(--glass-blur);
  overflow: hidden; margin-bottom: 2rem;
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.03), 0 0 0 1px rgba(194, 8, 6, 0.03);
}
.group-header {
  padding: 1.25rem 1.5rem; border-bottom: 1px solid rgba(0, 0, 0, 0.04); 
  background: linear-gradient(to right, rgba(194, 8, 6, 0.03), transparent);
}
.group-title { font-family: 'DM Sans', sans-serif; font-size: 1.15rem; font-weight: 600; color: var(--text); margin: 0; }
.view-more { font-size: 0.9rem; color: var(--accent); font-weight: 600; transition: color 0.3s; }
.view-more:hover { color: #A00605; }

/* 传统大型论坛节点列表 */
.node-list { display: flex; flex-direction: column; }
.node-row {
  display: flex; align-items: center; padding: 1.5rem; border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  transition: all 0.3s ease; gap: 1.5rem; text-decoration: none; color: inherit;
}
.node-row:last-child { border-bottom: none; }
.node-row:hover { background: rgba(194, 8, 6, 0.02); padding-left: 1.75rem; }

.node-icon-wrapper {
  width: 48px; height: 48px; background: #fff; border-radius: 12px;
  display: flex; align-items: center; justify-content: center; font-size: 1.5rem;
  border: 1px solid rgba(194, 8, 6, 0.1); flex-shrink: 0; box-shadow: 0 4px 12px rgba(194, 8, 6, 0.05);
}
.node-row:hover .node-icon-wrapper { border-color: rgba(194, 8, 6, 0.3); box-shadow: 0 6px 16px rgba(194, 8, 6, 0.15); }

.node-info { flex: 1; min-width: 0; }
.node-name { font-size: 1.1rem; font-weight: 600; margin: 0 0 0.4rem 0; display: flex; align-items: center; gap: 0.5rem; color: var(--text); }
.badge-today {
  font-size: 0.7rem; background: rgba(76, 175, 80, 0.1); color: var(--success);
  padding: 0.15rem 0.5rem; border-radius: 10px; border: 1px solid rgba(76, 175, 80, 0.2); font-weight: 600;
}
.node-desc { font-size: 0.85rem; color: var(--muted); margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.node-stats { display: flex; gap: 1.5rem; text-align: center; width: 140px; flex-shrink: 0; }
.stat-col { display: flex; flex-direction: column; gap: 0.2rem; }
.stat-num { font-size: 1rem; font-weight: 600; color: var(--text); }
.stat-label { font-size: 0.75rem; color: var(--muted); }

.node-lastpost {
  display: flex; align-items: center; gap: 0.75rem; width: 260px; flex-shrink: 0;
  border-left: 1px solid rgba(0, 0, 0, 0.06); padding-left: 1.5rem;
}
.lp-avatar {
  width: 32px; height: 32px; background: rgba(194, 8, 6, 0.08); color: var(--accent); border-radius: 50%;
  display: flex; align-items: center; justify-content: center; font-size: 0.8rem; font-weight: bold; flex-shrink: 0;
  overflow: hidden;
}
.lp-avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.lp-details { min-width: 0; display: flex; flex-direction: column; gap: 0.2rem; }
.lp-title { font-size: 0.85rem; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-weight: 500; }
.lp-meta { font-size: 0.75rem; color: var(--muted); }

/* 最新主题列表 */
.thread-list { display: flex; flex-direction: column; }
.thread-row {
  display: flex; align-items: center; padding: 1.25rem 1.5rem; border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  transition: background 0.3s ease; gap: 1.5rem;
  text-decoration: none;
  color: inherit;
  min-width: 0; max-width: 100%;
}
.thread-row:last-child { border-bottom: none; }
.thread-row:hover { background: rgba(194, 8, 6, 0.02); }

.thread-main { flex: 1; display: flex; align-items: center; gap: 0.75rem; min-width: 0; }
.thread-cat-badge {
  font-size: 0.7rem; padding: 0.2rem 0.5rem; border-radius: 6px; background: rgba(194, 8, 6, 0.06);
  color: var(--accent); border: 1px solid rgba(194, 8, 6, 0.1); white-space: nowrap; flex-shrink: 0; font-weight: 600;
}
.thread-title-wrap { display: flex; align-items: center; flex-wrap: wrap; gap: 0.4rem; flex: 1; min-width: 0; }
.badge { display: inline-flex; padding: 0.1rem 0.4rem; border-radius: 4px; font-size: 0.75rem; font-weight: 700; flex-shrink: 0; }
.badge-top { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.badge-featured { background: rgba(255, 152, 0, 0.1); color: #ff9800; border: 1px solid rgba(255, 152, 0, 0.3); }
.thread-title { font-size: 0.95rem; color: var(--text); font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; transition: color 0.3s; flex: 1; min-width: 0; max-width: 100%; }
.thread-row:hover .thread-title { color: var(--accent); }

.thread-author { width: 100px; font-size: 0.85rem; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.thread-stats { width: 140px; font-size: 0.8rem; color: var(--muted); display: flex; align-items: center; gap: 0.4rem; }
.divider { opacity: 0.3; }
.thread-time { width: 80px; font-size: 0.8rem; color: var(--muted); text-align: right; }
.empty-tip { margin: 0; padding: 1.2rem 1.5rem; color: var(--muted); }

/* 侧边栏样式 */
.sidebar { position: sticky; top: 100px; }
.sidebar-title { font-size: 1.15rem; padding: 1.25rem 1.5rem 0.5rem; margin: 0; font-family: 'DM Sans', sans-serif; color: var(--text); }
.mt-4 { margin-top: 1.5rem; }

/* 论坛统计看板 */
.stats-panel { padding-bottom: 1.5rem; }
.stats-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; padding: 1rem 1.5rem; }
.stats-grid .stat-box { background: #fff; padding: 1rem; border-radius: 12px; border: 1px solid rgba(0,0,0,0.04); box-shadow: 0 4px 12px rgba(0,0,0,0.02); display: flex; flex-direction: column; align-items: center; gap: 0.25rem; }
.sb-note { font-size: 0.65rem; color: var(--muted); line-height: 1.2; text-align: center; max-width: 7.5rem; }
.sb-num { font-size: 1.2rem; font-weight: 600; font-family: 'DM Serif Display', serif; color: var(--text); }
.sb-num.highlight { color: var(--success); text-shadow: 0 2px 10px rgba(76, 175, 80, 0.2); }
.sb-label { font-size: 0.75rem; color: var(--muted); }
.sidebar-empty { margin: 0; padding: 0 1.5rem 1.25rem; font-size: 0.85rem; color: var(--muted); line-height: 1.5; }
.welcome-new { text-align: center; font-size: 0.8rem; color: var(--muted); margin-top: 0.5rem; padding: 0 1.5rem; }
.welcome-new strong { color: var(--success); }

/* 活跃成员 */
.member-list { list-style: none; padding: 0 1.5rem 1.5rem; margin: 1rem 0 0; display: flex; flex-direction: column; gap: 0.35rem; }
.member-li-wrap { margin: 0; padding: 0; list-style: none; }
.member-item { display: flex; align-items: center; gap: 1rem; padding: 0.5rem; border-radius: 12px; transition: background 0.3s ease; }
.member-item-link { text-decoration: none; color: inherit; }
.member-item:hover { background: rgba(194, 8, 6, 0.04); }
.member-item .avatar { width: 36px; height: 36px; background: rgba(194, 8, 6, 0.1); color: var(--accent); border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 0.85rem; font-weight: bold; overflow: hidden; flex-shrink: 0; }
.member-item .avatar .avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.member-info { display: flex; flex-direction: column; flex: 1; }
.member-name { font-weight: 600; font-size: 0.95rem; color: var(--text); }
.member-role { font-size: 0.8rem; color: var(--muted); }
.member-points { font-size: 0.8rem; font-weight: 600; color: var(--accent); background: rgba(194, 8, 6, 0.08); padding: 0.2rem 0.5rem; border-radius: 10px; }

/* 最新动态样式 */
.activity-list { list-style: none; padding: 0 1.5rem 1.5rem; margin: 1rem 0 0; position: relative; }
.activity-list::before { content: ''; position: absolute; left: calc(1.5rem + 4px); top: 8px; bottom: 24px; width: 1px; background: rgba(194, 8, 6, 0.15); }
.activity-item { display: flex; gap: 1rem; margin-bottom: 1.25rem; position: relative; }
.activity-item:last-child { margin-bottom: 0; }
.act-dot { width: 9px; height: 9px; border-radius: 50%; background: var(--accent); margin-top: 5px; box-shadow: 0 0 0 4px var(--bg); position: relative; z-index: 2; flex-shrink: 0; }
.act-content p { margin: 0 0 0.25rem 0; font-size: 0.9rem; line-height: 1.4; color: var(--text); }
.act-target { color: var(--accent); cursor: pointer; transition: color 0.3s; font-weight: 500; }
.act-target:hover { color: #A00605; text-decoration: underline; }
.act-time { font-size: 0.75rem; color: var(--muted); }

/* 响应式 */
@media (max-width: 1200px) {
  .node-lastpost { display: none; }
  .thread-stats { display: none; }
}
@media (max-width: 1024px) {
  .content-wrapper { grid-template-columns: minmax(0, 1fr); }
  .sidebar { position: static; display: grid; grid-template-columns: repeat(2, 1fr); gap: 1.5rem; }
  .mt-4 { margin-top: 0; }
}
@media (max-width: 900px), (pointer: coarse) {
  .hero-immersive {
    border-radius: 0;
    margin-top: 0;
  }
  .hero-title-elegant {
    font-size: 2.25rem;
  }
}
@media (max-width: 768px), (pointer: coarse) {
  .home-container { padding: 0 1rem; }
  .hero-immersive {
    height: auto;
    min-height: min(72vh, 560px);
    padding: 1rem;
    margin: 0.5rem auto 1.5rem;
    border-radius: 18px;
  }
  .hero-content-glass { padding: 1.25rem 0.75rem; }
  .tagline-pill { font-size: 0.72rem; padding: 0.3rem 0.75rem; margin-bottom: 0.9rem; }
  .hero-title-elegant {
    font-size: clamp(1.55rem, 6.5vw, 1.95rem);
    line-height: 1.25;
    gap: 0.2rem;
    margin-bottom: 0.85rem;
  }
  .hero-subtitle-light {
    font-size: 0.9rem;
    line-height: 1.6;
    margin-bottom: 1.15rem;
    max-width: 30em;
  }
  .hero-actions-row { gap: 0.6rem; width: 100%; }
  .btn-glass-primary, .btn-glass-secondary {
    width: 100%;
    min-height: 46px;
    font-size: 0.9rem;
    border-radius: 12px;
  }
  .content-wrapper { padding-bottom: 4rem; }
  /* 分区列表收紧，一屏能看到更多内容 */
  .node-row { padding: 0.9rem 1rem; gap: 0.9rem; }
  .node-icon-wrapper { width: 44px; height: 44px; font-size: 1.3rem; }
  .node-name { font-size: 1rem; margin-bottom: 0.25rem; }
  .node-desc { font-size: 0.8rem; }
  .node-stats { display: none; }
  .sidebar { grid-template-columns: 1fr; }
  /* 最新主题：小屏两行紧凑展示；整条链 min-width:0，长标题只省略、不撑宽容器 */
  .thread-row { flex-wrap: wrap; gap: .35rem .75rem; padding: .85rem 1rem; min-width: 0; max-width: 100%; }
  .thread-main { flex: 1 1 100%; min-width: 0; }
  .thread-title-wrap { flex: 1; min-width: 0; }
  .thread-title { font-size: .9rem; flex: 1; min-width: 0; max-width: 100%; }
  .thread-cat-badge { font-size: .65rem; }
  .thread-author, .thread-stats, .thread-time {
    display: flex; align-items: center; width: auto; min-width: 0;
    font-size: .72rem; line-height: 1.3; white-space: nowrap;
  }
  .thread-author { flex: 1 1 auto; overflow: hidden; text-overflow: ellipsis; }
  .thread-stats { flex: 0 1 auto; gap: .3rem; }
  .thread-time { flex: 0 1 auto; margin-left: auto; text-align: right; }
}
</style>