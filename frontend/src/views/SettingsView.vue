<script setup>
import { ref, onMounted } from 'vue'
import { http } from '../api/http'
import { useAuth } from '../composables/auth'
import { useToast } from '../composables/toast'
import { resolveAvatarSrc, avatarFallbackLetter } from '../utils/avatar'

const { user, token, setSession } = useAuth()
const { success, error: toastError } = useToast()

const currentTab = ref('profile')

// 个人资料表单
const profileForm = ref({
  nickname: '',
  avatar: ''
})
const profileLoading = ref(false)

// 头像上传
const fileInputRef = ref(null)
const uploadingAvatar = ref(false)

// 密码表单
const pwdForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const pwdLoading = ref(false)

onMounted(() => {
  if (user.value) {
    profileForm.value.nickname = user.value.nickname || ''
    profileForm.value.avatar = user.value.avatar || ''
  }
})

function triggerAvatarUpload() {
  if (fileInputRef.value) {
    fileInputRef.value.click()
  }
}

async function handleAvatarChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  uploadingAvatar.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await http.post('/upload/avatar', formData)
    if (data.code === 200) {
      profileForm.value.avatar = data.data.url
      success('头像上传成功')
    } else {
      toastError(data.message || '头像上传失败')
    }
  } catch (err) {
    toastError(err.response?.data?.message || '上传异常')
  } finally {
    uploadingAvatar.value = false
    if (fileInputRef.value) fileInputRef.value.value = ''
  }
}

async function saveProfile() {
  profileLoading.value = true
  try {
    const body = new URLSearchParams()
    body.append('nickname', profileForm.value.nickname.trim())
    body.append('avatar', profileForm.value.avatar || '')

    const { data } = await http.put('/user/profile', body, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    })
    if (data.code === 200) {
      success('个人资料已更新')
      if (token.value && user.value) {
        setSession(token.value, {
          ...user.value,
          nickname: profileForm.value.nickname.trim(),
          avatar: profileForm.value.avatar,
        })
      }
    } else {
      toastError(data.message || '更新失败')
    }
  } catch (err) {
    toastError(err.response?.data?.message || '网络错误')
  } finally {
    profileLoading.value = false
  }
}

async function updatePassword() {
  if (!pwdForm.value.oldPassword) {
    return toastError('请输入原密码')
  }
  if (!pwdForm.value.newPassword) {
    return toastError('请输入新密码')
  }
  if (pwdForm.value.newPassword.length < 6) {
    return toastError('新密码长度不能少于6位')
  }
  if (pwdForm.value.newPassword !== pwdForm.value.confirmPassword) {
    return toastError('两次输入的新密码不一致')
  }

  pwdLoading.value = true
  try {
    const formData = new URLSearchParams()
    formData.append('oldPassword', pwdForm.value.oldPassword)
    formData.append('newPassword', pwdForm.value.newPassword)

    const { data } = await http.put('/user/password', formData)
    if (data.code === 200) {
      success('密码修改成功，请妥善保管新密码')
      pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
    } else {
      toastError(data.message || '修改失败')
    }
  } catch (err) {
    toastError(err.response?.data?.message || '网络错误')
  } finally {
    pwdLoading.value = false
  }
}
</script>

<template>
  <div class="page settings-page">
    <div class="settings-layout">
      <!-- 侧边栏导航 -->
      <aside class="settings-sidebar panel">
        <h2 class="sidebar-title">个人设置</h2>
        <nav class="sidebar-nav">
          <button 
            class="nav-item" 
            :class="{ active: currentTab === 'profile' }" 
            @click="currentTab = 'profile'"
          >
            编辑资料
          </button>
          <button 
            class="nav-item" 
            :class="{ active: currentTab === 'password' }" 
            @click="currentTab = 'password'"
          >
            修改密码
          </button>
        </nav>
      </aside>

      <!-- 主内容区 -->
      <main class="settings-content panel">
        <!-- 编辑资料 -->
        <div v-show="currentTab === 'profile'" class="settings-section">
          <h3 class="section-title">基本信息</h3>
          <p class="section-desc">管理你在社区中展示的公开信息。</p>
          
          <div class="profile-form">
            <!-- 头像部分 -->
            <div class="form-group avatar-group">
              <label>头像</label>
              <div class="avatar-uploader">
                <div class="avatar-preview">
                  <img v-if="profileForm.avatar" :src="resolveAvatarSrc(profileForm.avatar)" alt="Avatar" />
                  <div v-else class="avatar-fallback">{{ avatarFallbackLetter(profileForm.nickname, user?.username) }}</div>
                </div>
                <div class="avatar-actions">
                  <button type="button" class="btn-outline" @click="triggerAvatarUpload" :disabled="uploadingAvatar">
                    {{ uploadingAvatar ? '上传中...' : '更换头像' }}
                  </button>
                  <p class="avatar-hint">支持 JPG、PNG 格式，大小限制 5MB 内。</p>
                  <input type="file" ref="fileInputRef" accept="image/jpeg, image/png, image/gif, image/webp" class="hidden-input" @change="handleAvatarChange" />
                </div>
              </div>
            </div>

            <div class="form-group">
              <label>登录名</label>
              <input type="text" class="form-input" :value="user?.username" disabled title="登录名不可修改" />
            </div>

            <div class="form-group">
              <label>用户昵称</label>
              <input type="text" class="form-input" v-model="profileForm.nickname" placeholder="给你的账号起个好听的名字" />
            </div>

            <div class="form-actions">
              <button class="btn-primary" :disabled="profileLoading" @click="saveProfile">
                {{ profileLoading ? '保存中...' : '保存更改' }}
              </button>
            </div>
          </div>
        </div>

        <!-- 修改密码 -->
        <div v-show="currentTab === 'password'" class="settings-section">
          <h3 class="section-title">安全设置</h3>
          <p class="section-desc">建议定期更换密码以保护账号安全。</p>

          <div class="profile-form">
            <div class="form-group">
              <label>原密码</label>
              <input type="password" class="form-input" v-model="pwdForm.oldPassword" placeholder="请输入当前密码" />
            </div>

            <div class="form-group">
              <label>新密码</label>
              <input type="password" class="form-input" v-model="pwdForm.newPassword" placeholder="请输入新密码（至少6位）" />
            </div>

            <div class="form-group">
              <label>确认新密码</label>
              <input type="password" class="form-input" v-model="pwdForm.confirmPassword" placeholder="请再次输入新密码" />
            </div>

            <div class="form-actions">
              <button class="btn-primary" :disabled="pwdLoading" @click="updatePassword">
                {{ pwdLoading ? '提交中...' : '更新密码' }}
              </button>
            </div>
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.settings-page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 2rem 1.25rem 4rem;
}

.settings-layout {
  display: grid;
  grid-template-columns: 240px 1fr;
  gap: 1.5rem;
  align-items: start;
}

.panel {
  background: var(--surface);
  border-radius: 16px;
  border: 1px solid var(--border);
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.04);
}

.settings-sidebar {
  padding: 1.5rem 1rem;
}

.sidebar-title {
  font-size: 1.2rem;
  font-weight: 700;
  margin: 0 0 1.5rem 0.5rem;
  color: var(--text);
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.nav-item {
  text-align: left;
  padding: 0.75rem 1rem;
  background: transparent;
  border: none;
  border-radius: 10px;
  font-size: 0.95rem;
  font-weight: 500;
  color: var(--muted);
  cursor: pointer;
  transition: all 0.2s;
}

.nav-item:hover {
  background: var(--surface-hover);
  color: var(--text);
}

.nav-item.active {
  background: rgba(194, 8, 6, 0.08);
  color: var(--accent);
  font-weight: 600;
}

.settings-content {
  padding: 2.5rem;
  min-height: 500px;
}

.section-title {
  font-family: 'DM Serif Display', serif;
  font-size: 1.5rem;
  margin: 0 0 0.5rem;
  color: var(--text);
}

.section-desc {
  color: var(--muted);
  font-size: 0.95rem;
  margin: 0 0 2rem;
}

.profile-form {
  max-width: 500px;
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.form-group label {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--text);
}

.form-input {
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 0.75rem 1rem;
  font: inherit;
  width: 100%;
  background: var(--surface);
  transition: border-color 0.2s, box-shadow 0.2s;
}

.form-input:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 2px rgba(194, 8, 6, 0.12);
}

.form-input:disabled {
  background: var(--surface-hover);
  color: var(--muted);
  cursor: not-allowed;
}

.avatar-uploader {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  margin-top: 0.5rem;
}

.avatar-preview {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--surface-hover);
  border: 1px solid var(--border);
  flex-shrink: 0;
}

.avatar-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2rem;
  font-weight: bold;
  color: var(--accent);
  background: rgba(194, 8, 6, 0.1);
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  align-items: flex-start;
}

.avatar-hint {
  font-size: 0.8rem;
  color: var(--muted);
  margin: 0;
}

.btn-outline {
  padding: 0.5rem 1rem;
  border: 1px solid var(--border);
  background: transparent;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-outline:hover:not(:disabled) {
  border-color: var(--accent);
  color: var(--accent);
}

.btn-primary {
  padding: 0.75rem 1.5rem;
  background: var(--accent);
  color: white;
  border: none;
  border-radius: 10px;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-primary:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(194, 8, 6, 0.2);
}

.btn-primary:disabled, .btn-outline:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.hidden-input {
  display: none;
}

.form-actions {
  margin-top: 1rem;
}

@media (max-width: 768px) {
  .settings-layout {
    grid-template-columns: 1fr;
  }
  .settings-sidebar {
    padding: 1rem;
  }
  .sidebar-nav {
    flex-direction: row;
    overflow-x: auto;
  }
  .nav-item {
    white-space: nowrap;
  }
}
</style>