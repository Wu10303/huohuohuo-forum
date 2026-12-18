<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from '../utils/avatar'
import { useAuth } from '../composables/auth'
import { useToast } from '../composables/toast'

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()
const { success, error: toastError, info } = useToast()
const userId = computed(() => Number(route.params.userId))

const loading = ref(true)
const error = ref('')
const profile = ref(null)
const posts = ref([])
const followLoading = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [profileRes, postRes] = await Promise.all([
      http.get(`/user/${userId.value}/profile`),
      http.get(`/user/${userId.value}/posts`, { params: { page: 1, size: 6 } }),
    ])
    if (profileRes.data.code !== 200) throw new Error(profileRes.data.message || '加载失败')
    if (postRes.data.code !== 200) throw new Error(postRes.data.message || '加载失败')
    profile.value = profileRes.data.data
    posts.value = postRes.data.data ?? []
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
  } finally {
    loading.value = false
  }
}

onMounted(load)

// /u/1 → /u/2 时组件会被复用，必须重新拉取，否则一直显示上一个用户的资料
watch(userId, () => {
  profile.value = null
  posts.value = []
  load()
})

async function toggleFollow() {
  if (!profile.value?.user?.id) return
  if (!isLoggedIn.value) {
    info('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  followLoading.value = true
  try {
    const { data } = await http.post(`/interaction/user/${profile.value.user.id}/follow`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    success(data.data ? '关注成功' : '已取消关注')
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '关注失败'
    toastError(error.value)
  } finally {
    followLoading.value = false
  }
}
</script>

<template>
  <div class="page profile-page">
    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>
    <template v-else-if="profile">
      <section class="profile-card">
        <div class="avatar">
          <img
            v-if="isAvatarImageUrl(profile.user.avatar)"
            :src="resolveAvatarSrc(profile.user.avatar)"
            alt=""
            class="avatar-img"
          />
          <template v-else>{{ avatarFallbackLetter(profile.user.nickname, profile.user.username) }}</template>
        </div>
        <div class="profile-main">
          <h1>{{ profile.user.nickname || profile.user.username }}</h1>
          <p class="meta">@{{ profile.user.username }}</p>
          <div class="stats" :class="{ 'stats--mine': profile.relation?.self }">
            <span>{{ profile.stats.posts }} 帖子</span>
            <template v-if="profile.relation?.self">
              <RouterLink class="stat-link" to="/me/follows">{{ profile.stats.following }} 关注</RouterLink>
              <RouterLink class="stat-link" to="/me/fans">{{ profile.stats.followers }} 粉丝</RouterLink>
              <RouterLink class="stat-link" to="/me/friends">{{ profile.stats.friends }} 好友</RouterLink>
            </template>
            <template v-else>
              <span>{{ profile.stats.following }} 关注</span>
              <span>{{ profile.stats.followers }} 粉丝</span>
              <span>{{ profile.stats.friends }} 好友</span>
            </template>
          </div>
          <p v-if="!profile.relation?.self" class="stats-note">
            以上为 <strong>{{ profile.user.nickname || profile.user.username || `用户${profile.user.id}` }}</strong> 的公开数据（关注 / 粉丝 / 互关）。
          </p>
        </div>
        <div class="actions" v-if="!profile.relation?.self">
          <button class="follow-btn" :disabled="followLoading" @click="toggleFollow">
            {{
              followLoading
                ? '处理中…'
                : profile.relation?.following
                  ? (profile.relation?.friend ? '已互关' : '已关注')
                  : '关注'
            }}
          </button>
          <RouterLink :to="{ path: '/messages', query: { toUserId: profile.user.id } }" class="msg-link">发消息</RouterLink>
        </div>
      </section>

      <section class="panel mt">
        <h2>最新帖子</h2>
        <p v-if="!posts.length" class="muted">还没有发布帖子</p>
        <ul v-else class="list">
          <li v-for="p in posts" :key="p.id" class="item">
            <RouterLink :to="`/post/${p.id}`" class="title">{{ p.title }}</RouterLink>
            <div class="item-meta">浏览 {{ p.viewCount ?? 0 }} · 回复 {{ p.replyCount ?? 0 }}</div>
          </li>
        </ul>
      </section>
    </template>
  </div>
</template>

<style scoped>
.profile-page { max-width: 860px; margin: 0 auto; padding: 0 1.25rem 4rem; }
.state { text-align: center; padding: 2rem; }
.muted { color: var(--muted); }
.err { color: #c62828; }
.profile-card { display: flex; gap: 1rem; align-items: center; background: var(--surface); border: 1px solid rgba(0,0,0,.06); border-radius: 16px; padding: 1.25rem; }
.profile-main { flex: 1; min-width: 0; }
.avatar { width: 64px; height: 64px; border-radius: 50%; background: rgba(194,8,6,.12); color: var(--accent); display:flex; align-items:center; justify-content:center; font-weight:700; font-size:1.4rem; overflow: hidden; flex-shrink: 0; }
.avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.profile-main h1 { margin: 0; font-size: 1.4rem; }
.meta { margin: .2rem 0 .5rem; color: var(--muted); }
.stats { display: flex; flex-wrap: wrap; gap: .65rem 1rem; font-size: .9rem; color: var(--text); align-items: center; }
.stats--mine .stat-link { color: var(--text); font-weight: 500; text-decoration: none; border-bottom: 1px dashed rgba(194,8,6,.35); }
.stats--mine .stat-link:hover { color: var(--accent); border-bottom-color: var(--accent); }
.stats-note { margin: .5rem 0 0; font-size: .8rem; color: var(--muted); line-height: 1.45; max-width: 36rem; }
.stats-note strong { color: var(--text); font-weight: 600; }
.actions { margin-left: auto; display: flex; align-items: center; gap: .65rem; }
.follow-btn { border:none; border-radius:999px; background:var(--accent); color:#fff; padding:.5rem .95rem; font:inherit; font-size:.85rem; font-weight:600; cursor:pointer; white-space:nowrap; flex-shrink:0; }
.follow-btn:disabled { opacity:.7; cursor:not-allowed; }
.msg-link { color: var(--accent); font-weight: 600; white-space: nowrap; flex-shrink: 0; }
.msg-link:hover { text-decoration: underline; }
.mt { margin-top: 1rem; }
.panel { background: var(--surface); border: 1px solid rgba(0,0,0,.06); border-radius: 16px; padding: 1rem 1.25rem; }
.panel h2 { margin: 0 0 .75rem; font-size: 1.05rem; font-family: 'DM Sans', sans-serif; font-weight: 600; }
.list { list-style: none; margin: 0; padding: 0; }
.item { padding: .8rem 0; border-bottom: 1px solid rgba(0,0,0,.05); }
.item:last-child { border-bottom: none; }
.title { font-weight: 600; }
.title:hover { color: var(--accent); }
.item-meta { margin-top: .35rem; font-size: .8rem; color: var(--muted); }

/* 小屏：资料与按钮分行，两个按钮横排平分宽度，避免中文被挤成竖列 */
@media (max-width: 900px), (pointer: coarse) {
  .profile-page { padding: 0 1rem 3rem; }
  .profile-card { flex-wrap: wrap; align-items: flex-start; padding: 1rem; gap: .75rem; }
  .avatar { width: 52px; height: 52px; font-size: 1.2rem; }
  .profile-main { flex: 1 1 calc(100% - 64px); min-width: 0; }
  .profile-main h1 { font-size: 1.25rem; }
  .stats { gap: .4rem .75rem; font-size: .82rem; }
  .stats-note { font-size: .75rem; }
  .actions {
    flex: 1 1 100%;
    margin-left: 0;
    display: flex;
    gap: .6rem;
    padding-top: .25rem;
  }
  .follow-btn {
    flex: 1;
    min-height: 42px;
    padding: .55rem .8rem;
  }
  .msg-link {
    flex: 1;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 42px;
    padding: .5rem .8rem;
    border: 1px solid rgba(194,8,6,.25);
    border-radius: 999px;
    text-decoration: none;
    font-size: .85rem;
  }
}
</style>
