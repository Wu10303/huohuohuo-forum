<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { http } from '../api/http'

const loading = ref(true)
const error = ref('')
const posts = ref([])

async function load() {
  loading.value = true
  error.value = ''
  try {
    const me = await http.get('/user/me')
    if (me.data.code !== 200) throw new Error(me.data.message || '请先登录')
    const userId = me.data.data.id
    const postRes = await http.get(`/user/${userId}/posts`, { params: { page: 1, size: 50 } })
    if (postRes.data.code !== 200) throw new Error(postRes.data.message || '加载失败')
    posts.value = postRes.data.data ?? []
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page me-page">
    <header class="head">
      <h1>我的帖子</h1>
      <div class="head-links">
        <RouterLink to="/me/favorites" class="link">我的收藏</RouterLink>
        <RouterLink to="/explore" class="link">去探索</RouterLink>
      </div>
    </header>
    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>
    <div v-else class="panel">
      <p v-if="!posts.length" class="muted">你还没有发布帖子</p>
      <ul v-else class="list">
        <li v-for="p in posts" :key="p.id" class="item">
          <RouterLink :to="`/post/${p.id}`" class="title">{{ p.title }}</RouterLink>
          <div class="item-meta">浏览 {{ p.viewCount ?? 0 }} · 回复 {{ p.replyCount ?? 0 }}</div>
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
.item { padding: .9rem 0; border-bottom: 1px solid rgba(0,0,0,.05); }
.item:last-child { border-bottom: none; }
.title { font-weight: 600; }
.title:hover { color: var(--accent); }
.item-meta { margin-top: .3rem; font-size: .8rem; color: var(--muted); }
</style>
