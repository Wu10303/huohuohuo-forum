import { createRouter, createWebHistory } from 'vue-router'

const TOKEN_KEY = 'huoh_token'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('../views/HomeView.vue'),
    meta: { title: '首页' },
  },
  {
    path: '/explore',
    name: 'explore',
    component: () => import('../views/ExploreView.vue'),
    meta: { title: '探索' },
  },
  {
    path: '/about',
    name: 'about',
    component: () => import('../views/AboutView.vue'),
    meta: { title: '关于' },
  },
  {
    path: '/u/:userId',
    name: 'user-profile',
    component: () => import('../views/UserProfileView.vue'),
    meta: { title: '个人主页' },
  },
  {
    path: '/me/posts',
    name: 'me-posts',
    component: () => import('../views/MePostsView.vue'),
    meta: { title: '我的帖子', requiresAuth: true },
  },
  {
    path: '/me/favorites',
    name: 'me-favorites',
    component: () => import('../views/MeFavoritesView.vue'),
    meta: { title: '我的收藏', requiresAuth: true },
  },
  {
    path: '/me/follows',
    name: 'me-follows',
    component: () => import('../views/MeRelationsView.vue'),
    meta: { title: '我的关注', requiresAuth: true, mode: 'following' },
  },
  {
    path: '/me/fans',
    name: 'me-fans',
    component: () => import('../views/MeRelationsView.vue'),
    meta: { title: '我的粉丝', requiresAuth: true, mode: 'followers' },
  },
  {
    path: '/me/friends',
    name: 'me-friends',
    component: () => import('../views/MeRelationsView.vue'),
    meta: { title: '互关好友', requiresAuth: true, mode: 'friends' },
  },
  {
    path: '/messages',
    name: 'messages',
    component: () => import('../views/MessagesView.vue'),
    meta: { title: '消息中心', requiresAuth: true },
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '登录', guestOnly: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/RegisterView.vue'),
    meta: { title: '注册', guestOnly: true },
  },
  {
    path: '/category/:categoryId',
    name: 'category-posts',
    component: () => import('../views/CategoryPostsView.vue'),
    meta: { title: '帖子列表' },
  },
  {
    path: '/post/create',
    name: 'post-create',
    component: () => import('../views/CreatePostView.vue'),
    meta: { title: '发布新主题', requiresAuth: true },
  },
  {
    path: '/post/:postId',
    name: 'post-detail',
    component: () => import('../views/PostDetailView.vue'),
    meta: { title: '帖子详情' },
  },
  {
    path: '/settings',
    name: 'settings',
    component: () => import('../views/SettingsView.vue'),
    meta: { title: '个人设置', requiresAuth: true },
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('../views/AdminView.vue'),
    meta: { title: '后台管理', requiresAuth: true, requiresAdmin: true },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  if (to.meta?.requiresAuth && !localStorage.getItem(TOKEN_KEY)) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta?.guestOnly && localStorage.getItem(TOKEN_KEY)) {
    return { path: '/' }
  }
  if (to.meta?.requiresAdmin) {
    const userInfoStr = localStorage.getItem('huoh_user')
    if (userInfoStr) {
      try {
        const userInfo = JSON.parse(userInfoStr)
        if (userInfo.role !== 1) {
          return { path: '/' }
        }
      } catch (e) {
        return { path: '/' }
      }
    } else {
      return { path: '/' }
    }
  }
  return true
})

router.afterEach((to) => {
  if (to.meta?.title) {
    document.title = `${to.meta.title} · 火火火论坛`
  }
})

export default router
