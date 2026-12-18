<script setup>
import dayjs from 'dayjs'
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { http } from '../api/http'
import { useToast } from '../composables/toast'

const { success, error: toastError } = useToast()

const loading = ref(true)
const error = ref('')
const items = ref([])
const busyId = ref(null)

function formatAt(t) {
  return t ? dayjs(t).format('YYYY-MM-DD HH:mm') : ''
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await http.get('/interaction/user/favorites', { params: { page: 1, size: 100 } })
    if (data.code !== 200) throw new Error(data.message || '加载失败')
    items.value = data.data ?? []
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
  } finally {
    loading.value = false
  }
}

async function unfavorite(p) {
  if (busyId.value != null) return
  busyId.value = p.id
  try {
    const { data } = await http.post(`/interaction/post/${p.id}/favorite`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    if (!data.data) {
      items.value = items.value.filter((x) => x.id !== p.id)
      success('已取消收藏')
    }
  } catch (e) {
    toastError(e.response?.data?.message || e.message || '网络错误')
  } finally {
    busyId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="page me-page">
    <header class="head">
      <h1>我的收藏</h1>
      <div class="head-links">
        <RouterLink to="/me/posts" class="link">我的帖子</RouterLink>
        <RouterLink to="/explore" class="link">去探索</RouterLink>
      </div>
    </header>
    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>
    <div v-else class="panel">
      <p v-if="!items.length" class="muted">还没有收藏帖子，在帖子详情页点击「收藏」即可加入这里</p>
      <ul v-else class="list">
        <li v-for="p in items" :key="p.id" class="item">
          <div class="item-main">
            <RouterLink :to="`/post/${p.id}`" class="title">{{ p.title }}</RouterLink>
            <div class="item-meta">
              <span v-if="p.authorNickname" class="meta-author">{{ p.authorNickname }}</span>
              <span>浏览 {{ p.viewCount ?? 0 }} · 回复 {{ p.replyCount ?? 0 }}</span>
              <span v-if="p.favoritedAt" class="meta-time">收藏于 {{ formatAt(p.favoritedAt) }}</span>
            </div>
          </div>
          <button
            type="button"
            class="unfav"
            :disabled="busyId === p.id"
            @click="unfavorite(p)"
          >
            {{ busyId === p.id ? '…' : '取消收藏' }}
          </button>
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.me-page { max-width: 860px; margin: 0 auto; padding: 0 1.25rem 4rem; }
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; flex-wrap: wrap; gap: 0.5rem; }
.head h1 { margin: 0; font-size: 1.6rem; }
.head-links { display: flex; gap: 1rem; flex-wrap: wrap; }
.link { color: var(--accent); font-weight: 600; }
.link:hover { text-decoration: underline; }
.state { text-align: center; padding: 2rem; }
.muted { color: var(--muted); }
.err { color: #c62828; }
.panel { background: var(--surface); border-radius: 16px; border: 1px solid rgba(0,0,0,.06); padding: .75rem 1.25rem; }
.list { list-style: none; margin: 0; padding: 0; }
.item {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  padding: .9rem 0;
  border-bottom: 1px solid rgba(0,0,0,.05);
}
.item:last-child { border-bottom: none; }
.item-main { min-width: 0; flex: 1; }
.title { font-weight: 600; display: inline-block; max-width: 100%; }
.title:hover { color: var(--accent); }
.item-meta { margin-top: .35rem; font-size: .8rem; color: var(--muted); display: flex; flex-wrap: wrap; gap: 0.35rem 0.75rem; }
.meta-author::after { content: '·'; margin-left: 0.75rem; opacity: 0.5; }
.unfav {
  flex-shrink: 0;
  font-size: 0.8rem;
  padding: 0.35rem 0.75rem;
  border-radius: 10px;
  border: 1px solid rgba(0,0,0,.12);
  background: var(--surface);
  color: var(--muted);
  cursor: pointer;
}
.unfav:hover:not(:disabled) {
  border-color: var(--accent);
  color: var(--accent);
}
.unfav:disabled { opacity: 0.6; cursor: not-allowed; }
</style>
