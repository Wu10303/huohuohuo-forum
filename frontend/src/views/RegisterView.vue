<script setup>
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { useToast } from '../composables/toast'

const route = useRoute()
const router = useRouter()
const { success, error: toastError } = useToast()

const username = ref('')
const password = ref('')
const password2 = ref('')
const nickname = ref('')
const email = ref('')
const phone = ref('')
const submitting = ref(false)
const error = ref('')

const pwdHint =
  '8–20 位，须同时包含大写字母、小写字母与数字（仅字母与数字）'
const userHint = '4–20 位，仅字母、数字与下划线'

const redirectTo = computed(() => {
  const r = route.query.redirect
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : '/'
})

const usernameOk = computed(() => /^[a-zA-Z0-9_]{4,20}$/.test(username.value))
const passwordOk = computed(() =>
  /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[a-zA-Z\d]{8,20}$/.test(password.value),
)
const passwordMatch = computed(() => password.value === password2.value && password.value.length > 0)

async function onSubmit() {
  error.value = ''
  if (!usernameOk.value) {
    error.value = `用户名不符合要求：${userHint}`
    toastError(error.value)
    return
  }
  if (!passwordOk.value) {
    error.value = `密码不符合要求：${pwdHint}`
    toastError(error.value)
    return
  }
  if (!passwordMatch.value) {
    error.value = '两次输入的密码不一致'
    toastError(error.value)
    return
  }
  if (!nickname.value.trim()) {
    error.value = '请填写昵称'
    toastError(error.value)
    return
  }

  const payload = {
    username: username.value.trim(),
    password: password.value,
    nickname: nickname.value.trim(),
  }
  const em = email.value.trim()
  if (em) payload.email = em
  const ph = phone.value.trim()
  if (ph) payload.phone = ph

  submitting.value = true
  try {
    const { data } = await http.post('/auth/register', payload)
    if (data.code === 200) {
      success('注册成功，请登录')
      await router.replace({ path: '/login', query: { ...route.query, registered: '1' } })
    } else {
      error.value = data.message || '注册失败'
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
        <p class="auth-tag">加入我们</p>
        <h2 class="auth-headline">找到你的同好圈子</h2>
        <p class="auth-sub">游戏、美食、旅行、阅读……多元分区，从一条帖子开始建立连接。</p>
      </div>
    </div>
    <div class="auth-panel">
      <div class="auth-card auth-card--wide">
        <h1 class="auth-title">创建账号</h1>
        <p class="auth-lead">填写信息完成注册，即可发帖与评论</p>

        <form class="auth-form" @submit.prevent="onSubmit">
          <label class="field">
            <span class="label">用户名</span>
            <input v-model="username" type="text" autocomplete="username" required maxlength="20" placeholder="字母、数字、下划线" />
            <span class="hint">{{ userHint }}</span>
          </label>
          <label class="field">
            <span class="label">昵称</span>
            <input v-model="nickname" type="text" autocomplete="nickname" required maxlength="50" placeholder="展示名称" />
          </label>
          <label class="field">
            <span class="label">密码</span>
            <input v-model="password" type="password" autocomplete="new-password" required placeholder="设置登录密码" />
            <span class="hint">{{ pwdHint }}</span>
          </label>
          <label class="field">
            <span class="label">确认密码</span>
            <input v-model="password2" type="password" autocomplete="new-password" required placeholder="再次输入密码" />
          </label>
          <label class="field">
            <span class="label">邮箱（选填）</span>
            <input v-model="email" type="email" autocomplete="email" placeholder="用于找回与通知" />
          </label>
          <label class="field">
            <span class="label">手机号（选填）</span>
            <input v-model="phone" type="tel" autocomplete="tel" maxlength="11" placeholder="11 位中国大陆手机号" />
          </label>

          <p v-if="error" class="form-error" role="alert">{{ error }}</p>

          <button type="submit" class="btn-submit" :disabled="submitting">
            {{ submitting ? '提交中…' : '注册' }}
          </button>
        </form>

        <p class="auth-switch">
          已有账号？
          <RouterLink :to="{ path: '/login', query: route.query }">去登录</RouterLink>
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
  background: linear-gradient(145deg, #1a1a2e 0%, #3d1520 50%, #c20806 100%);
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
  background: radial-gradient(circle at 70% 30%, rgba(255, 255, 255, 0.1), transparent 45%),
    radial-gradient(circle at 20% 70%, rgba(194, 8, 6, 0.35), transparent 40%);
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

.auth-card--wide {
  max-width: 440px;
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

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.label {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--text);
}

.hint {
  font-size: 0.75rem;
  color: var(--muted);
  line-height: 1.35;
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
    min-height: 200px;
    padding: 2rem 1.5rem;
  }

  .auth-headline {
    font-size: 1.65rem;
  }
}
</style>
