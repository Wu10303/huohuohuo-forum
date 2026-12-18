<script setup>
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { http } from '../api/http'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from '../utils/avatar'

const route = useRoute()
const mode = computed(() => String(route.meta.mode || 'following'))

const titleMap = {
  following: '我的关注',
  followers: '我的粉丝',
  friends: '互关好友',
}

const hintMap = {
  following: '下列账号是你主动关注的用户。',
  followers: '下列用户关注了你（你的粉丝）。',
  friends: '下列用户与你互相关注（互为好友）。',
}

const loading = ref(true)
const error = ref('')
const users = ref([])

async function load() {
  loading.value = true
  error.value = ''
  try {
    const me = await http.get('/user/me')
    if (me.data.code !== 200) throw new Error(me.data.message || '请先登录')
    const userId = me.data.data.id
    const endpoint =
      mode.value === 'followers'
        ? `/user/${userId}/followers`
        : mode.value === 'friends'
          ? `/user/${userId}/friends`
          : `/user/${userId}/following`
    const res = await http.get(endpoint, { params: { page: 1, size: 100 } })
    if (res.data.code !== 200) throw new Error(res.data.message || '加载失败')
    users.value = res.data.data ?? []
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
  } finally {
    loading.value = false
  }
}

// 三个路由共用本组件，切换「关注 / 粉丝 / 好友」时不会再次 onMounted，需按路由重拉数据
watch(
  () => route.name,
  () => {
    load()
  },
  { immediate: true },
)
</script>

<template>
  <div class="page me-page">
    <header class="head">
      <h1>{{ titleMap[mode] }}</h1>
      <nav class="tabs">
        <RouterLink to="/me/follows" class="tab" :class="{ active: mode === 'following' }">关注</RouterLink>
        <RouterLink to="/me/fans" class="tab" :class="{ active: mode === 'followers' }">粉丝</RouterLink>
        <RouterLink to="/me/friends" class="tab" :class="{ active: mode === 'friends' }">好友</RouterLink>
      </nav>
      <p class="page-hint">{{ hintMap[mode] }}</p>
    </header>

    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>

    <div v-else class="panel">
      <p v-if="!users.length" class="muted">暂无数据</p>
      <ul v-else class="list">
        <li v-for="u in users" :key="u.id" class="item">
          <div class="avatar">
            <img
              v-if="isAvatarImageUrl(u.avatar)"
              :src="resolveAvatarSrc(u.avatar)"
              alt=""
              class="avatar-img"
            />
            <template v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</template>
          </div>
          <div class="main">
            <RouterLink :to="`/u/${u.id}`" class="name">{{ u.nickname || u.username || `用户${u.id}` }}</RouterLink>
            <p class="meta">@{{ u.username }}</p>
          </div>
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.me-page { max-width: 860px; margin: 0 auto; padding: 0 1.25rem 4rem; }
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; gap: 1rem; }
.head h1 { margin: 0; font-size: 1.5rem; }
.page-hint { margin: .35rem 0 0; font-size: .85rem; color: var(--muted); line-height: 1.45; max-width: 42rem; }
.tabs { display: flex; gap: .35rem; }
.tab { padding: .35rem .75rem; border-radius: 999px; color: var(--muted); font-size: .85rem; border: 1px solid transparent; }
.tab.active { color: var(--accent); border-color: rgba(194,8,6,.25); background: rgba(194,8,6,.06); }
.state { text-align: center; padding: 2rem; }
.muted { color: var(--muted); }
.err { color: #c62828; }
.panel { background: var(--surface); border-radius: 16px; border: 1px solid rgba(0,0,0,.06); }
.list { list-style: none; margin: 0; padding: 0; }
.item { display: flex; gap: .75rem; align-items: center; padding: .9rem 1.2rem; border-bottom: 1px solid rgba(0,0,0,.05); }
.item:last-child { border-bottom: none; }
.avatar { width: 40px; height: 40px; border-radius: 50%; background: rgba(194,8,6,.12); color: var(--accent); display:flex; align-items:center; justify-content:center; font-weight: 700; overflow: hidden; flex-shrink: 0; }
.avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.name { font-weight: 600; }
.name:hover { color: var(--accent); }
.meta { margin: .2rem 0 0; color: var(--muted); font-size: .8rem; }

/* 小屏：标题 / 标签 / 说明改为纵向排列，避免「我的关注」被挤成两行、说明文字贴边 */
@media (max-width: 900px), (pointer: coarse) {
  .me-page { padding: 0 1rem 2.5rem; }
  .head { flex-direction: column; align-items: flex-start; gap: .6rem; }
  .head h1 { font-size: 1.35rem; white-space: nowrap; }
  .tabs { flex-wrap: wrap; }
  .page-hint { max-width: 100%; font-size: .8rem; }
  .item { padding: .8rem 1rem; }
}
</style>
