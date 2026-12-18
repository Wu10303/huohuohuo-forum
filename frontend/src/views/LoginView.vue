<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { useAuth } from '../composables/auth'
import { useToast } from '../composables/toast'

const route = useRoute()
const router = useRouter()
const { setSession } = useAuth()
const { success, error: toastError, info } = useToast()

const username = ref('')
const password = ref('')
const submitting = ref(false)
const error = ref('')
const justRegistered = ref(false)

onMounted(() => {
  if (route.query.registered === '1') {
    justRegistered.value = true
    info('注册成功，请登录')
  }
})

const redirectTo = computed(() => {
  const r = route.query.redirect
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : '/'
})

async function onSubmit() {
  error.value = ''
  submitting.value = true
  try {
    const { data } = await http.post('/auth/login', {
      username: username.value.trim(),
      password: password.value,
    })
    if (data.code === 200 && data.data) {
      setSession(data.data.token, data.data.userInfo)
      success('登录成功')
      await router.replace(redirectTo.value)
    } else {
      error.value = data.message || '登录失败'
      toastError(error.value)
    }
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '网络错误'
    toastError(error.value)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-visual">
      <div class="auth-visual-inner">
        <p class="auth-tag">火火火论坛</p>
        <h2 class="auth-headline">每一次交流都有温度</h2>
        <p class="auth-sub">每一个声音都被看见。登录后与同好一起发帖、评论与互动。</p>
      </div>
    </div>
    <div class="auth-panel">
      <div class="auth-card">
        <h1 class="auth-title">欢迎回来</h1>
        <p class="auth-lead">使用账号登录，继续你的讨论</p>
        <p v-if="justRegistered" class="auth-banner">注册成功，请使用新账号登录</p>

        <form class="auth-form" @submit.prevent="onSubmit">
          <label class="field">
            <span class="label">用户名</span>
            <input
              v-model="username"
              type="text"
              autocomplete="username"
              required
              maxlength="50"
              placeholder="请输入用户名"
            />
          </label>
          <label class="field">
            <span class="label">密码</span>
            <input
              v-model="password"
              type="password"
              autocomplete="current-password"
              required
              placeholder="请输入密码"
            />
          </label>

          <p v-if="error" class="form-error" role="alert">{{ error }}</p>

          <button type="submit" class="btn-submit" :disabled="submitting">
            {{ submitting ? '登录中…' : '登录' }}
          </button>
        </form>

        <p class="auth-switch">
          还没有账号？
          <RouterLink :to="{ path: '/register', query: route.query }">立即注册</RouterLink>
        </p>
        <p class="auth-back">
          <RouterLink to="/">← 返回首页</RouterLink>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: calc(100vh - 80px);
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: 100vw;
  margin-left: calc(50% - 50vw);
}

.auth-visual {
  background: linear-gradient(145deg, #2a0a0a 0%, #5c1010 45%, #c20806 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 3rem;
  position: relative;
  overflow: hidden;
}

.auth-visual::before {
  content: '';
  position: absolute;
  inset: -40%;
  background: radial-gradient(circle at 30% 20%, rgba(255, 255, 255, 0.12), transparent 45%),
    radial-gradient(circle at 80% 80%, rgba(0, 0, 0, 0.2), transparent 40%);
  pointer-events: none;
}

.auth-visual-inner {
  position: relative;
  z-index: 1;
  max-width: 400px;
}

.auth-tag {
  font-size: 0.8rem;
  font-weight: 600;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  opacity: 0.85;
  margin: 0 0 1rem;
}

.auth-headline {
  font-family: 'DM Serif Display', serif;
  font-size: 2.25rem;
  line-height: 1.2;
  margin: 0 0 1rem;
  font-weight: normal;
}

.auth-sub {
  margin: 0;
  font-size: 1rem;
  line-height: 1.65;
  opacity: 0.9;
}

.auth-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2.5rem 2rem;
  background: var(--bg);
}

.auth-card {
  width: 100%;
  max-width: 400px;
  background: var(--surface);
  border-radius: 20px;
  padding: 2.5rem 2rem;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.06), 0 0 0 1px rgba(194, 8, 6, 0.06);
}

.auth-title {
  font-family: 'DM Serif Display', serif;
  font-size: 1.75rem;
  margin: 0 0 0.35rem;
  color: var(--text);
}

.auth-lead {
  margin: 0 0 1.75rem;
  color: var(--muted);
  font-size: 0.95rem;
}

.auth-banner {
  margin: -0.5rem 0 1.25rem;
  padding: 0.65rem 1rem;
  border-radius: 10px;
  font-size: 0.88rem;
  background: rgba(76, 175, 80, 0.12);
  color: #2e7d32;
  border: 1px solid rgba(76, 175, 80, 0.25);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 1.15rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.label {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--text);
}

.field input {
  width: 100%;
  padding: 0.75rem 1rem;
  border-radius: 12px;
  border: 1px solid var(--border);
  font-family: inherit;
  font-size: 0.95rem;
  color: var(--text);
  background: #fff;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.field input:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px rgba(194, 8, 6, 0.12);
}

.form-error {
  margin: 0;
  font-size: 0.88rem;
  color: #c62828;
}

.btn-submit {
  margin-top: 0.25rem;
  width: 100%;
  padding: 0.85rem 1rem;
  border: none;
  border-radius: 12px;
  background: var(--accent);
  color: #fff;
  font-family: inherit;
  font-size: 1rem;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, background 0.2s;
}

.btn-submit:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 8px 24px rgba(194, 8, 6, 0.35);
  background: #a00605;
}

.btn-submit:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.auth-switch {
  margin: 1.5rem 0 0;
  text-align: center;
  font-size: 0.9rem;
  color: var(--muted);
}

.auth-switch a {
  color: var(--accent);
  font-weight: 600;
}

.auth-switch a:hover {
  text-decoration: underline;
}

.auth-back {
  margin: 1rem 0 0;
  text-align: center;
  font-size: 0.85rem;
}

.auth-back a {
  color: var(--muted);
}

.auth-back a:hover {
  color: var(--accent);
}

@media (max-width: 900px) {
  .auth-page {
    grid-template-columns: 1fr;
    width: 100%;
    margin-left: 0;
  }

  .auth-visual {
    min-height: 220px;
    padding: 2rem 1.5rem;
  }

  .auth-headline {
    font-size: 1.65rem;
  }
}
</style>
