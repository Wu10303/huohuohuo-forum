<script setup>
import { RouterLink } from 'vue-router'
import { useAuth } from '../composables/auth'

const { isLoggedIn } = useAuth()
</script>

<template>
  <div class="page about">
    <header class="page-hero">
      <h1 class="page-hero-title">关于火火火论坛</h1>
      <p class="page-hero-lead">每一次交流都有温度，每一个声音都被看见。</p>
    </header>

    <div class="about-grid">
      <section class="about-card">
        <h2>我们是谁</h2>
        <p>
          火火火论坛面向多元兴趣社区——游戏、美食、音乐、阅读、旅行与日常闲聊。你可以按分区浏览、发帖讨论，与同好建立真实连接。
        </p>
      </section>
      <section class="about-card">
        <h2>使用提示</h2>
        <p>
          注册账号后即可参与发帖与评论（部分功能需登录）。请遵守社区规范，尊重他人，拒绝人身攻击与违法内容。
        </p>
      </section>
      <section class="about-card accent">
        <h2>开始参与</h2>
        <p>{{ isLoggedIn ? '你已登录，可以立即参与讨论。' : '还没有账号？注册只需一分钟。' }}</p>
        <div class="about-actions">
          <template v-if="isLoggedIn">
            <RouterLink to="/" class="btn">去首页发帖</RouterLink>
            <RouterLink to="/messages" class="btn btn-ghost">消息中心</RouterLink>
          </template>
          <template v-else>
            <RouterLink to="/register" class="btn">注册</RouterLink>
            <RouterLink to="/login" class="btn btn-ghost">登录</RouterLink>
          </template>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.about {
  max-width: 900px;
  margin: 0 auto;
  padding: 0 1.25rem 4rem;
}

.page-hero {
  text-align: center;
  margin-bottom: 2.5rem;
  padding: 1rem 0 0;
}

.page-hero-title {
  font-family: 'DM Serif Display', serif;
  font-size: 2.25rem;
  margin: 0 0 0.75rem;
  color: var(--text);
}

.page-hero-lead {
  margin: 0;
  font-size: 1.15rem;
  color: var(--accent);
  font-weight: 500;
}

.about-grid {
  display: grid;
  gap: 1.25rem;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
}

.about-card {
  background: var(--surface);
  border-radius: 16px;
  padding: 1.5rem 1.5rem 1.75rem;
  border: 1px solid rgba(0, 0, 0, 0.05);
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.04);
}

.about-card h2 {
  font-family: 'DM Sans', sans-serif;
  font-size: 1.05rem;
  font-weight: 600;
  margin: 0 0 0.75rem;
  color: var(--text);
}

.about-card p {
  margin: 0;
  font-size: 0.95rem;
  line-height: 1.65;
  color: var(--muted);
}

.about-card.accent {
  border-color: rgba(194, 8, 6, 0.15);
  background: linear-gradient(135deg, rgba(194, 8, 6, 0.04), transparent);
}

.about-actions {
  margin-top: 1.25rem;
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0.55rem 1.25rem;
  border-radius: 999px;
  font-size: 0.9rem;
  font-weight: 600;
  background: var(--accent);
  color: #fff;
  transition: transform 0.2s, box-shadow 0.2s;
}

.btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(194, 8, 6, 0.3);
}

.btn-ghost {
  background: transparent;
  color: var(--accent);
  border: 1px solid rgba(194, 8, 6, 0.35);
  box-shadow: none;
}

.btn-ghost:hover {
  background: rgba(194, 8, 6, 0.06);
  box-shadow: none;
}
</style>
