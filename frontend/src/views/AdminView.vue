<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { http } from '../api/http'
import { useToast } from '../composables/toast'
import dayjs from 'dayjs'

const { success, error: toastError } = useToast()

const currentTab = ref('dashboard')
const loading = ref(false)

// Dashboard Data
const stats = ref({
  totalUsers: 0,
  totalPosts: 0,
  totalComments: 0,
  todayNewUsers: 0,
  todayNewPosts: 0,
  activeUsers: 0
})

// Users Data
const users = ref([])
const userTotal = ref(0)
const userQuery = ref({ keyword: '', page: 1, size: 10 })

// Posts Data
const posts = ref([])
const postTotal = ref(0)
const postQuery = ref({ keyword: '', page: 1, size: 10 })

async function loadDashboard() {
  loading.value = true
  try {
    const { data } = await http.get('/admin/dashboard')
    if (data.code === 200) {
      stats.value = data.data
    }
  } catch (e) {
    toastError('加载仪表盘失败')
  } finally {
    loading.value = false
  }
}

async function loadUsers() {
  loading.value = true
  try {
    const { data } = await http.get('/admin/users', { params: userQuery.value })
    if (data.code === 200) {
      users.value = data.data.list ?? []
      userTotal.value = data.data.total ?? 0
    }
  } catch (e) {
    toastError('加载用户列表失败')
  } finally {
    loading.value = false
  }
}

async function loadPosts() {
  loading.value = true
  try {
    const { data } = await http.get('/admin/posts', { params: postQuery.value })
    if (data.code === 200) {
      posts.value = data.data.list ?? []
      postTotal.value = data.data.total ?? 0
    }
  } catch (e) {
    toastError('加载帖子列表失败')
  } finally {
    loading.value = false
  }
}

// Handlers for User Search & Pagination
function onUserSearch() {
  userQuery.value.page = 1
  loadUsers()
}
function changeUserPage(p) {
  if (p >= 1 && p <= Math.ceil(userTotal.value / userQuery.value.size)) {
    userQuery.value.page = p
    loadUsers()
  }
}

// Handlers for Post Search & Pagination
function onPostSearch() {
  postQuery.value.page = 1
  loadPosts()
}
function changePostPage(p) {
  if (p >= 1 && p <= Math.ceil(postTotal.value / postQuery.value.size)) {
    postQuery.value.page = p
    loadPosts()
  }
}

async function toggleUserStatus(user) {
  const newStatus = user.status === 1 ? 0 : 1
  try {
    const { data } = await http.put(`/admin/user/${user.id}/status`, null, { params: { status: newStatus } })
    if (data.code === 200) {
      user.status = newStatus
      success(newStatus === 1 ? '已解封该用户' : '已封禁该用户')
    } else {
      toastError(data.message)
    }
  } catch (e) {
    toastError('操作失败')
  }
}

async function togglePostStatus(post) {
  const newStatus = post.status === 1 ? 0 : 1
  try {
    const { data } = await http.put(`/admin/post/${post.id}/status`, null, { params: { status: newStatus } })
    if (data.code === 200) {
      post.status = newStatus
      success(newStatus === 1 ? '已恢复该帖子' : '已隐藏该帖子')
    } else {
      toastError(data.message)
    }
  } catch (e) {
    toastError('操作失败')
  }
}

async function togglePostTop(post) {
  const newTop = post.isTop === 1 ? 0 : 1
  try {
    const { data } = await http.put(`/admin/post/${post.id}/top`, null, { params: { isTop: newTop } })
    if (data.code === 200) {
      post.isTop = newTop
      success(newTop === 1 ? '帖子已置顶' : '已取消置顶')
    } else {
      toastError(data.message)
    }
  } catch (e) {
    toastError('操作失败')
  }
}

async function togglePostFeatured(post) {
  const newFeatured = post.isFeatured === 1 ? 0 : 1
  try {
    const { data } = await http.put(`/admin/post/${post.id}/featured`, null, { params: { isFeatured: newFeatured } })
    if (data.code === 200) {
      post.isFeatured = newFeatured
      success(newFeatured === 1 ? '帖子已加精' : '已取消精华')
    } else {
      toastError(data.message)
    }
  } catch (e) {
    toastError('操作失败')
  }
}

function switchTab(tab) {
  currentTab.value = tab
  if (tab === 'dashboard') loadDashboard()
  else if (tab === 'users') loadUsers()
  else if (tab === 'posts') loadPosts()
}

onMounted(() => {
  loadDashboard()
})
</script>

<template>
  <div class="page admin-page">
    <div class="admin-layout">
      <!-- 侧边栏 -->
      <aside class="admin-sidebar panel">
        <h2 class="sidebar-title">管理后台</h2>
        <nav class="sidebar-nav">
          <button 
            class="nav-item" 
            :class="{ active: currentTab === 'dashboard' }" 
            @click="switchTab('dashboard')"
          >
            仪表盘
          </button>
          <button 
            class="nav-item" 
            :class="{ active: currentTab === 'users' }" 
            @click="switchTab('users')"
          >
            用户管理
          </button>
          <button 
            class="nav-item" 
            :class="{ active: currentTab === 'posts' }" 
            @click="switchTab('posts')"
          >
            帖子管理
          </button>
        </nav>
      </aside>

      <!-- 主内容区 -->
      <main class="admin-content panel">
        <!-- 仪表盘 -->
        <div v-if="currentTab === 'dashboard'" class="dashboard-wrapper">
          <div class="dashboard-header">
            <h3>核心运营指标</h3>
            <p class="muted">数据实时统计</p>
          </div>
          <div class="dashboard-grid">
            <div class="stat-card primary-stat">
              <div class="stat-title">总用户数</div>
              <div class="stat-value">{{ stats.totalUsers }}</div>
              <div class="stat-trend">+{{ stats.todayNewUsers }} 今日新增</div>
            </div>
            <div class="stat-card primary-stat">
              <div class="stat-title">总帖子数</div>
              <div class="stat-value">{{ stats.totalPosts }}</div>
              <div class="stat-trend">+{{ stats.todayNewPosts }} 今日新增</div>
            </div>
            <div class="stat-card">
              <div class="stat-title">总评论数</div>
              <div class="stat-value">{{ stats.totalComments }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-title">7日活跃用户</div>
              <div class="stat-value text-success">{{ stats.activeUsers }}</div>
            </div>
          </div>
        </div>

        <!-- 用户管理 -->
        <div v-if="currentTab === 'users'" class="management-wrapper">
          <div class="toolbar">
            <h3>用户列表</h3>
            <div class="search-bar">
              <input 
                type="text" 
                v-model="userQuery.keyword" 
                placeholder="搜索用户名或昵称..." 
                class="search-input"
                @keyup.enter="onUserSearch"
              />
              <button class="btn-search" @click="onUserSearch">搜索</button>
            </div>
          </div>
          
          <div class="data-table-container">
            <table class="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>用户名</th>
                  <th>昵称</th>
                  <th>角色</th>
                  <th>注册时间</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="u in users" :key="u.id">
                  <td data-label="ID">{{ u.id }}</td>
                  <td data-label="用户名">{{ u.username }}</td>
                  <td data-label="昵称">{{ u.nickname || '-' }}</td>
                  <td data-label="角色">
                    <span class="role-badge" :class="u.role === 1 ? 'role-admin' : 'role-user'">
                      {{ u.role === 1 ? '管理员' : '普通用户' }}
                    </span>
                  </td>
                  <td data-label="注册时间">{{ dayjs(u.createTime).format('YYYY-MM-DD HH:mm') }}</td>
                  <td data-label="状态">
                    <span class="status-dot" :class="u.status === 1 ? 'status-ok' : 'status-err'"></span>
                    {{ u.status === 1 ? '正常' : '封禁' }}
                  </td>
                  <td data-label="操作">
                    <button 
                      v-if="u.role !== 1"
                      class="btn-action" 
                      :class="u.status === 1 ? 'btn-danger' : 'btn-success'"
                      @click="toggleUserStatus(u)"
                    >
                      {{ u.status === 1 ? '封禁' : '解封' }}
                    </button>
                  </td>
                </tr>
                <tr v-if="!users.length && !loading">
                  <td colspan="7" class="text-center muted">暂无匹配数据</td>
                </tr>
              </tbody>
            </table>
          </div>
          
          <!-- 用户分页器 -->
          <div class="pagination" v-if="userTotal > 0">
            <span class="page-info">共 {{ userTotal }} 条数据</span>
            <div class="page-controls">
              <button :disabled="userQuery.page <= 1" @click="changeUserPage(userQuery.page - 1)">上一页</button>
              <span class="page-current">{{ userQuery.page }} / {{ Math.ceil(userTotal / userQuery.size) }}</span>
              <button :disabled="userQuery.page >= Math.ceil(userTotal / userQuery.size)" @click="changeUserPage(userQuery.page + 1)">下一页</button>
            </div>
          </div>
        </div>

        <!-- 帖子管理 -->
        <div v-if="currentTab === 'posts'" class="management-wrapper">
          <div class="toolbar">
            <h3>内容审核</h3>
            <div class="search-bar">
              <input 
                type="text" 
                v-model="postQuery.keyword" 
                placeholder="搜索帖子标题或内容..." 
                class="search-input"
                @keyup.enter="onPostSearch"
              />
              <button class="btn-search" @click="onPostSearch">搜索</button>
            </div>
          </div>

          <div class="data-table-container">
            <table class="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>标题</th>
                  <th>作者ID</th>
                  <th>发布时间</th>
                  <th>数据 (浏/评/赞)</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="p in posts" :key="p.id">
                  <td data-label="ID">{{ p.id }}</td>
                  <td class="td-title" data-label="标题">
                    <a :href="`/post/${p.id}`" target="_blank" class="post-link">
                      <span v-if="p.isTop === 1" class="badge badge-top">置顶</span>
                      <span v-if="p.isFeatured === 1" class="badge badge-featured">精华</span>
                      {{ p.title }}
                    </a>
                  </td>
                  <td data-label="作者ID">{{ p.userId }}</td>
                  <td data-label="发布时间">{{ dayjs(p.createTime).format('YYYY-MM-DD HH:mm') }}</td>
                  <td class="muted" data-label="数据(浏/评/赞)">{{ p.viewCount }}/{{ p.replyCount }}/{{ p.likeCount }}</td>
                  <td data-label="状态">
                    <span class="status-dot" :class="p.status === 1 ? 'status-ok' : 'status-err'"></span>
                    {{ p.status === 1 ? '正常' : '隐藏' }}
                  </td>
                  <td class="actions-td" data-label="操作">
                    <button 
                      class="btn-action" 
                      :class="p.status === 1 ? 'btn-danger' : 'btn-success'"
                      @click="togglePostStatus(p)"
                    >
                      {{ p.status === 1 ? '隐藏' : '恢复' }}
                    </button>
                    <button 
                      v-if="p.status === 1"
                      class="btn-action" 
                      :class="p.isTop === 1 ? 'btn-outline' : 'btn-primary'"
                      @click="togglePostTop(p)"
                    >
                      {{ p.isTop === 1 ? '取消置顶' : '置顶' }}
                    </button>
                    <button 
                      v-if="p.status === 1"
                      class="btn-action" 
                      :class="p.isFeatured === 1 ? 'btn-outline' : 'btn-primary'"
                      @click="togglePostFeatured(p)"
                    >
                      {{ p.isFeatured === 1 ? '取消精华' : '加精' }}
                    </button>
                  </td>
                </tr>
                <tr v-if="!posts.length && !loading">
                  <td colspan="7" class="text-center muted">暂无匹配数据</td>
                </tr>
              </tbody>
            </table>
          </div>
          
          <!-- 帖子分页器 -->
          <div class="pagination" v-if="postTotal > 0">
            <span class="page-info">共 {{ postTotal }} 条数据</span>
            <div class="page-controls">
              <button :disabled="postQuery.page <= 1" @click="changePostPage(postQuery.page - 1)">上一页</button>
              <span class="page-current">{{ postQuery.page }} / {{ Math.ceil(postTotal / postQuery.size) }}</span>
              <button :disabled="postQuery.page >= Math.ceil(postTotal / postQuery.size)" @click="changePostPage(postQuery.page + 1)">下一页</button>
            </div>
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.admin-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem 1.25rem 4rem;
}

.admin-layout {
  display: grid;
  /* minmax(0,...) 防止宽表格把 grid 轨道撑破导致整页横向溢出 */
  grid-template-columns: minmax(0, 240px) minmax(0, 1fr);
  gap: 1.5rem;
  align-items: start;
}

.panel {
  background: var(--surface);
  border-radius: 16px;
  border: 1px solid var(--border);
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.04);
}

.admin-sidebar {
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

.admin-content {
  padding: 2rem;
  min-height: 600px;
  min-width: 0;
}

/* Dashboard enhancements */
.dashboard-header {
  margin-bottom: 2rem;
}
.dashboard-header h3 {
  font-family: 'DM Serif Display', serif;
  font-size: 1.6rem;
  margin: 0 0 0.5rem;
}
.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 1.5rem;
}
.stat-card {
  padding: 1.5rem;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: var(--surface-hover);
  position: relative;
  overflow: hidden;
}
.primary-stat {
  background: linear-gradient(135deg, var(--surface) 0%, var(--surface-hover) 100%);
  border-color: rgba(194, 8, 6, 0.1);
  box-shadow: 0 4px 12px rgba(194, 8, 6, 0.03);
}
.stat-title {
  font-size: 0.9rem;
  color: var(--muted);
  margin-bottom: 0.5rem;
}
.stat-value {
  font-size: 2.2rem;
  font-weight: 700;
  font-family: 'DM Serif Display', serif;
  color: var(--text);
}
.stat-trend {
  margin-top: 0.5rem;
  font-size: 0.8rem;
  color: var(--success);
  font-weight: 600;
}
.text-accent { color: var(--accent); }
.text-success { color: var(--success); }

/* Toolbar & Search */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
  flex-wrap: wrap;
  gap: 1rem;
}
.toolbar h3 {
  font-size: 1.4rem;
  margin: 0;
  font-family: 'DM Serif Display', serif;
}
.search-bar {
  display: flex;
  gap: 0.5rem;
}
.search-input {
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 0.5rem 1rem;
  font-size: 0.9rem;
  width: 260px;
  outline: none;
  transition: border-color 0.2s;
}
.search-input:focus {
  border-color: var(--accent);
}
.btn-search {
  background: var(--surface-hover);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 0 1rem;
  cursor: pointer;
  font-weight: 600;
  color: var(--text);
  transition: all 0.2s;
}
.btn-search:hover {
  border-color: var(--accent);
  color: var(--accent);
}

/* Table */
.data-table-container {
  overflow-x: auto;
  border-radius: 12px;
  border: 1px solid var(--border);
}
.data-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
  font-size: 0.9rem;
  background: var(--surface);
}
.data-table th,
.data-table td {
  padding: 1rem;
  border-bottom: 1px solid var(--border);
}
.data-table th {
  font-weight: 600;
  color: var(--muted);
  background: var(--surface-hover);
  white-space: nowrap;
}
.data-table tbody tr:hover {
  background: rgba(0,0,0,0.01);
}
.td-title {
  max-width: 300px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.post-link {
  color: var(--text);
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 0.4rem;
}
.post-link:hover {
  color: var(--accent);
  text-decoration: underline;
}

.badge { display: inline-flex; padding: 0.1rem 0.4rem; border-radius: 4px; font-size: 0.75rem; font-weight: 700; flex-shrink: 0; }
.badge-top { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.badge-featured { background: rgba(255, 152, 0, 0.1); color: #ff9800; border: 1px solid rgba(255, 152, 0, 0.3); }

.role-badge {
  padding: 0.2rem 0.6rem;
  border-radius: 20px;
  font-size: 0.8rem;
  font-weight: 600;
}
.role-admin { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.role-user { background: var(--surface-hover); color: var(--muted); border: 1px solid var(--border); }

.status-dot {
  display: inline-block;
  width: 8px; height: 8px;
  border-radius: 50%;
  margin-right: 6px;
}
.status-ok { background: var(--success); }
.status-err { background: #c62828; }

.actions-td {
  display: flex;
  gap: 0.5rem;
}
.btn-action {
  padding: 0.4rem 0.8rem;
  border: 1px solid transparent;
  border-radius: 6px;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s;
  white-space: nowrap;
}
.btn-action:hover { opacity: 0.8; }
.btn-danger { background: rgba(198, 40, 40, 0.1); color: #c62828; }
.btn-success { background: var(--success-glow); color: var(--success); }
.btn-primary { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.btn-outline { background: transparent; border-color: var(--border); color: var(--muted); }

/* Pagination */
.pagination {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 1.5rem;
  padding: 0 0.5rem;
}
.page-info {
  font-size: 0.9rem;
  color: var(--muted);
}
.page-controls {
  display: flex;
  align-items: center;
  gap: 1rem;
}
.page-controls button {
  background: var(--surface);
  border: 1px solid var(--border);
  padding: 0.4rem 0.8rem;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.85rem;
  color: var(--text);
  transition: all 0.2s;
}
.page-controls button:hover:not(:disabled) {
  border-color: var(--accent);
  color: var(--accent);
}
.page-controls button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background: var(--surface-hover);
}
.page-current {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--text);
}
.text-center { text-align: center; }

/* ---------- 手机 / 触屏：后台改单栏，表格转卡片 ---------- */
@media (max-width: 900px), (pointer: coarse) {
  .admin-page { padding: 1rem .8rem 2rem; max-width: 100%; overflow-x: hidden; }
  .admin-layout { grid-template-columns: minmax(0, 1fr); gap: .75rem; }

  /* 侧栏变成顶部横向 Tab */
  .admin-sidebar { padding: .5rem; }
  .sidebar-title { display: none; }
  .sidebar-nav { flex-direction: row; gap: .35rem; }
  .nav-item {
    flex: 1 1 0; min-width: 0; text-align: center;
    padding: .55rem .25rem; font-size: .82rem; white-space: nowrap;
  }
  .admin-content { padding: 1rem .75rem; min-height: auto; }

  .dashboard-header { margin-bottom: 1rem; }
  .dashboard-header h3 { font-size: 1.25rem; }
  .dashboard-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: .7rem; }
  .stat-card { padding: .9rem; }
  .stat-value { font-size: 1.6rem; }
  .stat-title { font-size: .78rem; }
  .stat-trend { font-size: .72rem; }

  .toolbar { flex-direction: column; align-items: stretch; gap: .6rem; margin-bottom: 1rem; }
  .toolbar h3 { font-size: 1.2rem; }
  .search-bar { width: 100%; }
  .search-input { flex: 1 1 auto; width: auto; min-width: 0; font-size: 16px; padding: .55rem .7rem; }
  .btn-search { padding: 0 .8rem; }

  /* 表格转卡片：每列前面显示字段名，所有信息都能完整看到，不用横向滑动 */
  .data-table-container { border: none; border-radius: 0; overflow: visible; }
  .data-table { display: block; width: 100%; background: transparent; }
  .data-table thead { display: none; }
  .data-table tbody { display: block; }
  .data-table tr {
    display: block; width: 100%; box-sizing: border-box;
    margin-bottom: .75rem; padding: .75rem .85rem;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 12px;
  }
  .data-table td {
    display: flex; align-items: center; justify-content: space-between;
    gap: .75rem; width: 100%; box-sizing: border-box;
    padding: .4rem 0; border: 0; border-bottom: 1px dashed var(--border);
    font-size: .82rem; text-align: right;
  }
  .data-table tr td:last-child { border-bottom: none; }
  .data-table td::before {
    content: attr(data-label);
    flex: 0 0 auto; font-weight: 600; color: var(--muted);
    text-align: left; white-space: nowrap;
  }
  .data-table td[colspan] { display: block; text-align: center; border: 0; }
  .data-table td[colspan]::before { display: none; }
  .td-title { max-width: none; white-space: normal; overflow: visible; text-overflow: clip; }
  .post-link { display: inline-flex; flex-wrap: wrap; justify-content: flex-end; text-align: right; }
  .actions-td { flex-wrap: wrap; justify-content: flex-end; }

  .pagination { flex-wrap: wrap; gap: .6rem; margin-top: 1rem; padding: 0; }
  .page-controls { gap: .5rem; }
}
</style>