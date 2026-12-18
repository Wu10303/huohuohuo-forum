<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { http } from '../api/http'

const route = useRoute()
const categoryId = computed(() => Number(route.params.categoryId))

const loading = ref(true)
const error = ref('')
const posts = ref([])
const categoryName = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [catRes, postRes] = await Promise.all([
      http.get('/forum/categories'),
      http.get(`/forum/category/${categoryId.value}/posts`, { params: { page: 1, size: 30 } }),
    ])
    if (catRes.data.code === 200) {
      const list = catRes.data.data ?? []
      const c = list.find((x) => Number(x.id) === categoryId.value)
      categoryName.value = c?.name ?? `分区 #${categoryId.value}`
    }
    if (postRes.data.code === 200) {
      posts.value = postRes.data.data ?? []
    } else {
      error.value = postRes.data.message || '加载失败'
    }
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(categoryId, () => load())
</script>

<template>
  <div class="page category-page">
    <nav class="breadcrumb">
      <RouterLink to="/">首页</RouterLink>
      <span class="sep">/</span>
      <span class="current">{{ categoryName }}</span>
    </nav>

    <header class="page-hero">
      <h1 class="page-hero-title">{{ categoryName }}</h1>
      <p class="page-hero-desc">浏览本版帖子，点击标题进入讨论</p>
    </header>

    <div class="panel">
      <p v-if="loading" class="state muted">加载中…</p>
      <p v-else-if="error" class="state err">{{ error }}</p>
      <p v-else-if="!posts.length" class="state muted">该分区暂无帖子</p>
      <ul v-else class="post-list">
        <li v-for="p in posts" :key="p.id" class="post-item">
          <RouterLink :to="`/post/${p.id}`" class="post-title">{{ p.title }}</RouterLink>
          <div class="post-meta">
            <span v-if="p.authorNickname" class="author">{{ p.authorNickname }}</span>
            <span>浏览 {{ p.viewCount ?? 0 }}</span>
            <span>回复 {{ p.replyCount ?? 0 }}</span>
            <span v-if="p.isTop" class="badge-top">置顶</span>
          </div>
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.category-page {
  max-width: 880px;
  margin: 0 auto;
  padding: 0 1.25rem 4rem;
}

.breadcrumb {
  font-size: 0.88rem;
  color: var(--muted);
  margin-bottom: 1.25rem;
}

.breadcrumb a {
  color: var(--muted);
  transition: color 0.2s;
}

.breadcrumb a:hover {
  color: var(--accent);
}

.sep {
  margin: 0 0.4rem;
  opacity: 0.5;
}

.current {
  color: var(--text);
  font-weight: 500;
}

.page-hero {
  margin-bottom: 1.75rem;
}

.page-hero-title {
  font-family: 'DM Serif Display', serif;
  font-size: 1.85rem;
  margin: 0 0 0.4rem;
  color: var(--text);
}

.page-hero-desc {
  margin: 0;
  color: var(--muted);
  font-size: 0.95rem;
}

.panel {
  background: var(--surface);
  border-radius: 16px;
  border: 1px solid rgba(0, 0, 0, 0.05);
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.04);
  overflow: hidden;
}

.state {
  padding: 2.5rem 1.5rem;
  margin: 0;
  text-align: center;
}

.muted {
  color: var(--muted);
}

.err {
  color: #c62828;
}

.post-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.post-item {
  padding: 1.15rem 1.5rem;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  transition: background 0.2s;
}

.post-item:last-child {
  border-bottom: none;
}

.post-item:hover {
  background: rgba(194, 8, 6, 0.03);
}

.post-title {
  font-weight: 600;
  font-size: 1.02rem;
  color: var(--text);
  line-height: 1.45;
}

.post-title:hover {
  color: var(--accent);
}

.post-meta {
  margin-top: 0.45rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.65rem 1rem;
  font-size: 0.8rem;
  color: var(--muted);
}

.author {
  color: var(--text);
  font-weight: 500;
}

.badge-top {
  color: var(--accent);
  font-weight: 600;
}
</style>
