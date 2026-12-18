<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { resolveAssetUrl, resolvePostImageUrl, handleImageError } from '../config/runtime'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'
import { useAuth, refreshCurrentUser } from '../composables/auth'
import { useToast } from '../composables/toast'
import { isAvatarImageUrl, avatarFallbackLetter, resolveAvatarSrc } from '../utils/avatar'
import { getUserLevelInfo } from '../utils/level'
import { sanitizeHtml, escapeHtml } from '../utils/sanitize'
import RichTextEditor from '../components/RichTextEditor.vue'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const route = useRoute()
const router = useRouter()
const { isLoggedIn, user: currentUser } = useAuth()
const { success, error: toastError, info } = useToast()
const postId = computed(() => Number(route.params.postId))

const loading = ref(true)
const error = ref('')
const post = ref(null)
const categoryName = ref('分区')
const authorProfile = ref(null)
const followLoading = ref(false)
const deleting = ref(false)

const isPostAuthor = computed(() => {
  const uid = currentUser.value?.id
  return uid != null && post.value?.userId != null && Number(uid) === Number(post.value.userId)
})

const comments = ref([])
const commentsLoading = ref(false)
const commentsError = ref('')
const commentContent = ref('')
const submittingComment = ref(false)
const commentLikePending = ref(new Set())
let detailRequestSeq = 0
let commentsRequestSeq = 0

const liked = ref(false)
const favorited = ref(false)
const likeBusy = ref(false)
const favBusy = ref(false)

// 回复相关状态
const replyingTo = ref(null) // 记录当前正在回复的评论ID
const replyContent = ref('') // 回复框的内容
const submittingReply = ref(false)

const formattedTime = computed(() => {
  const t = post.value?.createTime
  return t ? dayjs(t).format('YYYY-MM-DD HH:mm') : ''
})

/** 帖子上的作者快照优先：库中常见 user_id 占位与真实博主不一致时，仍应对齐标题里的博主 */
const displayAuthorName = computed(() => {
  const snap = typeof post.value?.authorNickname === 'string' ? post.value.authorNickname.trim() : ''
  if (snap) return snap
  return (
    authorProfile.value?.user?.nickname
    || authorProfile.value?.user?.username
    || '匿名用户'
  )
})

const parsedImageUrls = computed(() => {
  if (!post.value?.imageUrls) return []
  
  let urlsStr = post.value.imageUrls
  if (urlsStr.startsWith('[') && urlsStr.endsWith(']')) {
    try {
      const arr = JSON.parse(urlsStr.replace(/'/g, '"'))
      if (Array.isArray(arr)) {
        return arr.filter(Boolean).map((u, i) => resolvePostImageUrl(u, (post.value?.id ?? 0) + i))
      }
    } catch {
      urlsStr = urlsStr.slice(1, -1)
    }
  }
  
  return urlsStr.split(',')
    .map(u => u.trim().replace(/^['"]|['"]$/g, ''))
    .filter(Boolean)
    .map((u, i) => resolvePostImageUrl(u, (post.value?.id ?? 0) + i))
})

const parsedContent = computed(() => {
  if (!post.value?.content) return ''
  // 匹配 #话题# 并替换为高亮链接：话题文本先转义，最后整体按白名单净化后再交给 v-html
  const linked = post.value.content.replace(/#([^#]+)#/g, (_match, topic) => {
    const safeTopic = escapeHtml(topic)
    return `<a href="/explore?q=%23${encodeURIComponent(topic)}%23" class="content-topic-link">#${safeTopic}#</a>`
  })
  return sanitizeHtml(linked)
})

const authorAvatarSrc = computed(() => {
  const fromPost = post.value?.authorAvatar
  const fromUser = authorProfile.value?.user?.avatar
  const a = isAvatarImageUrl(fromPost) ? fromPost : isAvatarImageUrl(fromUser) ? fromUser : ''
  return resolveAvatarSrc(typeof a === 'string' ? a : '')
})

const authorAvatarLetter = computed(() =>
  avatarFallbackLetter(
    (typeof post.value?.authorNickname === 'string' ? post.value.authorNickname.trim() : '') ||
      authorProfile.value?.user?.nickname,
    authorProfile.value?.user?.username,
  ),
)

/** 快照昵称与账号资料不一致时（如演示数据 user_id 全为 1），不展示错误的 @用户名 */
const showAuthorProfileHandle = computed(() => {
  const un = authorProfile.value?.user?.username
  if (!un) return false
  const snap = typeof post.value?.authorNickname === 'string' ? post.value.authorNickname.trim() : ''
  if (!snap) return true
  const pn = (authorProfile.value?.user?.nickname || '').trim()
  return snap === pn || snap === un
})

async function load() {
  const requestSeq = ++detailRequestSeq
  const requestedPostId = postId.value
  // 路由变化立即使旧详情及评论请求失效，不必等待新详情返回。
  commentsRequestSeq += 1
  commentLikePending.value = new Set()
  comments.value = []
  commentsLoading.value = false
  commentsError.value = ''
  loading.value = true
  error.value = ''
  post.value = null
  authorProfile.value = null
  try {
    const [postRes, catRes] = await Promise.all([
      http.get(`/forum/post/${requestedPostId}`),
      http.get('/forum/categories'),
    ])
    if (requestSeq !== detailRequestSeq) return
    if (postRes.data.code === 200) {
      post.value = postRes.data.data
      if (catRes.data.code === 200) {
        const c = (catRes.data.data ?? []).find((x) => Number(x.id) === Number(post.value.categoryId))
        categoryName.value = c?.name || `分区 #${post.value.categoryId}`
      }

      if (post.value?.userId) {
        try {
          const p = await http.get(`/user/${post.value.userId}/profile`)
          if (requestSeq === detailRequestSeq && p.data.code === 200) authorProfile.value = p.data.data
        } catch {
          // ignore author profile errors to avoid blocking detail rendering
        }
      }
      
      loadComments()
      await fetchInteractionState(requestSeq)
    } else {
      error.value = postRes.data.message || '加载失败'
    }
  } catch (e) {
    if (requestSeq === detailRequestSeq) {
      error.value = e.response?.data?.message || e.message || '网络错误'
    }
  } finally {
    if (requestSeq === detailRequestSeq) loading.value = false
  }
}

async function fetchInteractionState(requestSeq = detailRequestSeq) {
  const requestedPostId = postId.value
  liked.value = false
  favorited.value = false
  try {
    const { data } = await http.get(`/interaction/post/${requestedPostId}/state`)
    if (requestSeq !== detailRequestSeq) return
    if (data.code === 200 && data.data) {
      liked.value = Boolean(data.data.liked)
      favorited.value = Boolean(data.data.favorited)
    }
  } catch {
    /* 忽略 */
  }
}

async function loadComments() {
  const requestSeq = ++commentsRequestSeq
  const requestedPostId = postId.value
  commentsLoading.value = true
  commentsError.value = ''
  try {
    const { data } = await http.get(`/comment/post/${requestedPostId}`)
    if (requestSeq !== commentsRequestSeq) return
    if (data.code === 200) {
      // 拿到扁平的评论列表，在前端组装成树状结构
      const flatList = data.data ?? []
      comments.value = buildCommentTree(flatList)
    } else {
      commentsError.value = data.message || '加载评论失败'
    }
  } catch (e) {
    if (requestSeq === commentsRequestSeq) {
      commentsError.value = e.response?.data?.message || e.message || '加载评论失败'
    }
  } finally {
    if (requestSeq === commentsRequestSeq) commentsLoading.value = false
  }
}

function buildCommentTree(flatList) {
  const commentMap = new Map()
  const tree = []

  // 第一步：把所有评论放入 Map 中，并初始化 children 数组
  flatList.forEach(c => {
    commentMap.set(c.id, { ...c, children: [] })
  })

  // 第二步：遍历找出父子关系
  flatList.forEach(c => {
    const commentWithChildren = commentMap.get(c.id)
    if (c.parentId && c.parentId !== 0) {
      // 如果有 parentId，把它加到父评论的 children 里
      const parent = commentMap.get(c.parentId)
      if (parent) {
        parent.children.push(commentWithChildren)
      } else {
        // 如果找不到父评论（可能被删了），作为主评论显示
        tree.push(commentWithChildren)
      }
    } else {
      // 如果没有 parentId，说明是主评论
      tree.push(commentWithChildren)
    }
  })

  return tree
}

async function submitComment() {
  if (!isLoggedIn.value) {
    info('请先登录后再发表评论')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  
  if (!commentContent.value || !commentContent.value.trim().replace(/<[^>]*>/g, '')) {
    toastError('评论内容不能为空')
    return
  }

  submittingComment.value = true
  try {
    const formData = new FormData()
    formData.append('postId', postId.value)
    formData.append('content', commentContent.value.trim())
    
    const { data } = await http.post('/comment', formData)
    if (data.code === 200) {
      success('评论发表成功')
      commentContent.value = ''
      await loadComments()
      await refreshCurrentUser(http)
    } else {
      throw new Error(data.message || '发表失败')
    }
  } catch (e) {
    toastError(e.message || e.response?.data?.message || '网络错误')
  } finally {
    submittingComment.value = false
  }
}

// 切换回复框显示状态
function toggleReplyBox(commentId) {
  if (!isLoggedIn.value) {
    info('请先登录后再回复')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (replyingTo.value === commentId) {
    replyingTo.value = null
  } else {
    replyingTo.value = commentId
    replyContent.value = ''
  }
}

// 点赞评论
async function toggleCommentLike(comment) {
  if (commentLikePending.value.has(comment.id)) return
  if (!isLoggedIn.value) {
    info('请先登录后再点赞')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const requestedPostId = postId.value
  commentLikePending.value.add(comment.id)
  try {
    const { data } = await http.post(`/comment/${comment.id}/like`)
    if (requestedPostId !== postId.value) return
    if (data.code === 200) {
      const nowLiked = Boolean(data.data)
      // 我们在前端判断之前的状态。如果后端返回 true，说明点赞成功，如果 false，说明取消点赞。
      // 因为之前我们没有在评论对象中保存当前用户是否已点赞的状态 (liked 字段)，
      // 临时可以通过一个本地的 liked 状态来做：
      if (nowLiked) {
        comment.likeCount = (comment.likeCount || 0) + 1
        success('点赞成功')
      } else {
        comment.likeCount = Math.max(0, (comment.likeCount || 0) - 1)
        success('已取消点赞')
      }
    } else {
      throw new Error(data.message || '操作失败')
    }
  } catch (e) {
    if (requestedPostId === postId.value) {
      toastError(e.response?.data?.message || e.message || '网络错误')
    }
  } finally {
    commentLikePending.value.delete(comment.id)
  }
}

// 取消回复
function cancelReply() {
  replyingTo.value = null
  replyContent.value = ''
}

// 提交回复
async function submitReply(parentId, replyToUserId) {
  if (!replyContent.value || !replyContent.value.trim().replace(/<[^>]*>/g, '')) {
    toastError('回复内容不能为空')
    return
  }

  submittingReply.value = true
  try {
    const formData = new FormData()
    formData.append('postId', postId.value)
    formData.append('content', replyContent.value.trim())
    // 关键参数：设置父级评论ID和被回复者ID
    formData.append('parentId', parentId)
    formData.append('replyToUserId', replyToUserId)
    
    const { data } = await http.post('/comment', formData)
    if (data.code === 200) {
      success('回复成功')
      cancelReply()
      await loadComments() // 重新加载评论列表
      await refreshCurrentUser(http) // 评论加积分后同步顶栏等级
    } else {
      throw new Error(data.message || '回复失败')
    }
  } catch (e) {
    toastError(e.response?.data?.message || e.message || '网络错误')
  } finally {
    submittingReply.value = false
  }
}

async function toggleLike() {
  if (!isLoggedIn.value) {
    info('登录后可以点赞')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (likeBusy.value || !post.value) return
  likeBusy.value = true
  try {
    const { data } = await http.post(`/interaction/post/${postId.value}/like`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    const nowLiked = Boolean(data.data)
    const was = liked.value
    liked.value = nowLiked
    const base = Number(post.value.likeCount) || 0
    if (nowLiked && !was) post.value.likeCount = base + 1
    else if (!nowLiked && was) post.value.likeCount = Math.max(0, base - 1)
    success(nowLiked ? '已点赞' : '已取消点赞')
    await refreshCurrentUser(http)
  } catch (e) {
    toastError(e.response?.data?.message || e.message || '网络错误')
  } finally {
    likeBusy.value = false
  }
}

async function toggleFavorite() {
  if (!isLoggedIn.value) {
    info('登录后可以收藏')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (favBusy.value || !post.value) return
  favBusy.value = true
  try {
    const { data } = await http.post(`/interaction/post/${postId.value}/favorite`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    favorited.value = Boolean(data.data)
    success(favorited.value ? '已收藏' : '已取消收藏')
  } catch (e) {
    toastError(e.response?.data?.message || e.message || '网络错误')
  } finally {
    favBusy.value = false
  }
}

async function deleteOwnPost() {
  if (deleting.value) return
  if (!window.confirm('确定删除这篇帖子吗？删除后将从列表移除。')) return
  deleting.value = true
  try {
    const { data } = await http.delete(`/forum/post/${postId.value}`)
    if (data.code === 200) {
      success('帖子已删除')
      router.push('/')
    } else {
      toastError(data.message || '删除失败')
    }
  } catch (e) {
    toastError(e.response?.data?.message || e.message || '删除失败')
  } finally {
    deleting.value = false
  }
}

function copyShareLink() {
  const url = window.location.href
  if (navigator.clipboard?.writeText) {
    navigator.clipboard.writeText(url).then(() => success('链接已复制')).catch(() => info('请手动复制浏览器地址栏链接'))
  } else {
    info('请手动复制浏览器地址栏链接')
  }
}

async function toggleFollowAuthor() {
  if (!post.value?.userId) return
  if (!isLoggedIn.value) {
    info('请先登录后再关注')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  followLoading.value = true
  try {
    const { data } = await http.post(`/interaction/user/${post.value.userId}/follow`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    const followed = Boolean(data.data)
    const p = await http.get(`/user/${post.value.userId}/profile`)
    if (p.data.code === 200) authorProfile.value = p.data.data
    success(followed ? '关注成功' : '已取消关注')
  } catch (e) {
    error.value = e.response?.data?.message || e.message || '关注失败'
    toastError(error.value)
  } finally {
    followLoading.value = false
  }
}

onMounted(load)
watch(postId, () => load())
watch(isLoggedIn, () => {
  if (post.value) fetchInteractionState()
})
</script>

<template>
  <div class="page post-page">
    <nav class="breadcrumb">
      <RouterLink to="/">首页</RouterLink>
      <span class="sep">/</span>
      <RouterLink v-if="post" :to="`/category/${post.categoryId}`">{{ categoryName }}</RouterLink>
      <template v-if="post">
        <span class="sep">/</span>
        <span class="current">正文</span>
      </template>
    </nav>

    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>
    <article v-else-if="post" class="article-card">
      <header class="article-header">
        <RouterLink :to="`/category/${post.categoryId}`" class="category-pill">{{ categoryName }}</RouterLink>
        <h1 class="title">
          <span v-if="post.isTop === 1" class="badge badge-top">置顶</span>
          <span v-if="post.isFeatured === 1" class="badge badge-featured">精华</span>
          {{ post.title }}
        </h1>
        <div class="article-meta" aria-label="帖子信息">
          <time v-if="formattedTime" class="meta-item" :datetime="String(post.createTime)">{{ formattedTime }}</time>
          <span v-if="formattedTime" class="meta-sep" aria-hidden="true">·</span>
          <span class="meta-item meta-item--icon">
            <IconEye :size="15" class="meta-ic" aria-hidden="true" />
            {{ post.viewCount ?? 0 }} 浏览
          </span>
          <span class="meta-sep" aria-hidden="true">·</span>
          <span class="meta-item meta-item--icon">
            <IconMessageSquare :size="15" class="meta-ic" aria-hidden="true" />
            {{ post.replyCount ?? 0 }} 回复
          </span>
          <button
            v-if="isPostAuthor"
            type="button"
            class="delete-btn"
            :disabled="deleting"
            @click="deleteOwnPost"
          >{{ deleting ? '删除中…' : '删除' }}</button>
        </div>
      </header>

      <section v-if="authorProfile" class="author-box" aria-label="作者">
        <div class="author-left">
          <div class="author-avatar" aria-hidden="true">
            <img v-if="authorAvatarSrc" :src="authorAvatarSrc" alt="" class="author-avatar-img" referrerpolicy="no-referrer" />
            <template v-else>{{ authorAvatarLetter }}</template>
          </div>
          <div class="author-main">
            <div class="author-name-wrap">
              <RouterLink :to="`/u/${authorProfile.user.id}`" class="author-name">
                {{ displayAuthorName }}
              </RouterLink>
              <span class="lv-badge" :class="`lv-${getUserLevelInfo(authorProfile.user.points).level}`">
                Lv.{{ getUserLevelInfo(authorProfile.user.points).level }} {{ getUserLevelInfo(authorProfile.user.points).title }}
              </span>
            </div>
            <span v-if="authorProfile.user?.username" class="author-meta">@{{ authorProfile.user.username }}</span>
          </div>
        </div>
        <button
          v-if="!authorProfile.relation?.self"
          type="button"
          class="follow-btn"
          :disabled="followLoading"
          @click="toggleFollowAuthor"
        >
          {{
            followLoading
              ? '处理中…'
              : authorProfile.relation?.following
                ? authorProfile.relation?.friend
                  ? '已互关'
                  : '已关注'
                : '关注'
          }}
        </button>
      </section>

      <section v-else-if="post.userId" class="author-box author-box--compact" aria-label="作者">
        <div class="author-left">
          <div class="author-avatar" aria-hidden="true">
            <img
              v-if="isAvatarImageUrl(post.authorAvatar)"
              :src="resolveAvatarSrc(post.authorAvatar)"
              alt=""
              class="author-avatar-img"
              referrerpolicy="no-referrer"
            />
            <template v-else>{{ avatarFallbackLetter(post.authorNickname, '') }}</template>
          </div>
          <div class="author-main">
            <div class="author-name-wrap">
              <RouterLink :to="`/u/${post.userId}`" class="author-name">{{ displayAuthorName }}</RouterLink>
              <span v-if="post.authorPoints != null" class="lv-badge" :class="`lv-${getUserLevelInfo(post.authorPoints).level}`">
                Lv.{{ getUserLevelInfo(post.authorPoints).level }} {{ getUserLevelInfo(post.authorPoints).title }}
              </span>
            </div>
          </div>
        </div>
      </section>

      <div v-if="post.videoUrl" class="post-video-container">
        <video :src="resolveAssetUrl(post.videoUrl)" controls class="post-video" playsinline></video>
      </div>

      <div class="article-body content" v-html="parsedContent"></div>

      <div v-if="parsedImageUrls.length > 0" class="post-images-grid">
        <img
          v-for="(img, idx) in parsedImageUrls"
          :key="idx"
          :src="img"
          class="post-image"
          alt=""
          loading="lazy"
          @error="handleImageError"
        />
      </div>

      <footer class="engagement-panel" role="group" aria-label="互动">
        <p class="engage-hint">觉得不错？支持一下作者</p>
        <div class="engage-actions">
          <button
            type="button"
            class="engage-btn"
            :class="{ 'engage-btn--active': liked }"
            :disabled="likeBusy"
            :aria-pressed="liked"
            @click="toggleLike"
          >
            <IconHeart :size="18" class="engage-ic" :fill="liked ? 'currentColor' : 'none'" aria-hidden="true" />
            <span class="engage-text">{{ liked ? '已赞' : '点赞' }}</span>
            <span class="engage-num">{{ post.likeCount ?? 0 }}</span>
          </button>
          <button
            type="button"
            class="engage-btn"
            :class="{ 'engage-btn--active': favorited }"
            :disabled="favBusy"
            :aria-pressed="favorited"
            @click="toggleFavorite"
          >
            <IconBookmark :size="18" class="engage-ic" :fill="favorited ? 'currentColor' : 'none'" aria-hidden="true" />
            <span class="engage-text">{{ favorited ? '已收藏' : '收藏' }}</span>
          </button>
          <button type="button" class="engage-btn engage-btn--ghost" @click="copyShareLink">
            <IconShare2 :size="18" class="engage-ic" aria-hidden="true" />
            <span class="engage-text">分享</span>
          </button>
        </div>
      </footer>
    </article>

    <div v-if="post" class="comments-section">
      <div class="comments-head">
        <h2 class="comments-title">评论区</h2>
        <span class="comments-count">{{ commentsLoading ? '加载中…' : `${comments.length} 条` }}</span>
      </div>

      <div class="comment-editor-wrapper panel panel--editor" aria-labelledby="comment-editor-heading">
        <p id="comment-editor-heading" class="editor-label">发表看法</p>
        <RichTextEditor v-model="commentContent" placeholder="文明讨论，尊重不同观点…" />
        <div class="comment-actions">
          <button type="button" class="btn-submit" :disabled="submittingComment" @click="submitComment">
            {{ submittingComment ? '发送中…' : '发布评论' }}
          </button>
        </div>
      </div>

      <p v-if="commentsLoading" class="state muted">评论加载中…</p>
      <div v-else-if="commentsError" class="panel comments-error" role="alert">
        <p class="no-comments-title">{{ commentsError }}</p>
        <button type="button" class="btn-submit" @click="loadComments">重试加载评论</button>
      </div>
      <div v-else-if="comments.length" class="comments-list panel">
        <div v-for="c in comments" :key="c.id" class="comment-item">
          <div class="comment-av" aria-hidden="true">
            <img v-if="isAvatarImageUrl(c.userAvatar)" :src="resolveAvatarSrc(c.userAvatar)" alt="" class="comment-av-img" referrerpolicy="no-referrer" />
            <template v-else>{{ avatarFallbackLetter(c.userNickname, c.userUsername) }}</template>
          </div>
          <div class="comment-body">
            <div class="comment-header">
              <div class="comment-author-wrap">
                <span class="comment-author">{{ c.userNickname || c.userUsername || '匿名用户' }}</span>
                <span v-if="c.userPoints != null" class="lv-badge lv-badge-sm" :class="`lv-${getUserLevelInfo(c.userPoints).level}`">
                  Lv.{{ getUserLevelInfo(c.userPoints).level }}
                </span>
              </div>
            </div>
            <div class="comment-content" v-html="sanitizeHtml(c.content)"></div>
            
            <!-- B站风格操作栏：时间、点赞、回复 -->
            <div class="comment-actions-bar">
              <time class="comment-time" :datetime="String(c.createTime)">{{ dayjs(c.createTime).fromNow() }}</time>
              <button class="action-btn" title="点赞" :disabled="commentLikePending.has(c.id)" @click="toggleCommentLike(c)">
                <IconHeart :size="14" /> {{ c.likeCount || 0 }}
              </button>
              <button class="action-btn" @click="toggleReplyBox(c.id)">
                回复
              </button>
            </div>
            
            <!-- 回复框 -->
            <div v-if="replyingTo === c.id" class="reply-box">
              <RichTextEditor v-model="replyContent" :placeholder="`回复 @${c.userNickname || c.userUsername}...`" />
              <div class="flex justify-end gap-2 mt-2">
                <button class="btn-ghost text-sm py-1 px-3" @click="cancelReply">取消</button>
                <button class="btn-primary text-sm py-1 px-3 rounded-md" :disabled="submittingReply" @click="submitReply(c.id, c.userId)">
                  {{ submittingReply ? '发送中...' : '回复' }}
                </button>
              </div>
            </div>
            
            <!-- 这里递归渲染子评论 (如果有的话) -->
            <div v-if="c.children && c.children.length > 0" class="sub-comments">
              <div v-for="sub in c.children" :key="sub.id" class="sub-comment-item">
                <div class="comment-av" aria-hidden="true">
                  <img v-if="isAvatarImageUrl(sub.userAvatar)" :src="resolveAvatarSrc(sub.userAvatar)" alt="" class="comment-av-img" referrerpolicy="no-referrer" />
                  <template v-else>{{ avatarFallbackLetter(sub.userNickname, sub.userUsername) }}</template>
                </div>
                <div class="comment-body">
                  <div class="comment-header" style="margin-bottom: 0.2rem;">
                    <div class="comment-author-wrap text-sm">
                      <span class="comment-author">{{ sub.userNickname || sub.userUsername || '匿名用户' }}</span>
                      <span v-if="sub.replyToUserId && sub.replyToUserId !== c.userId" class="text-gray-400 mx-1">回复</span>
                      <span v-if="sub.replyToUserId && sub.replyToUserId !== c.userId" class="text-accent">@{{ sub.replyToUserNickname || '用户' }}</span>
                      <span class="comment-content ml-2" v-html="sanitizeHtml(sub.content)"></span>
                    </div>
                  </div>
                  
                  <!-- B站风格子评论操作栏 -->
                  <div class="comment-actions-bar mt-1">
                    <time class="comment-time text-xs" :datetime="String(sub.createTime)">{{ dayjs(sub.createTime).fromNow() }}</time>
                    <button class="action-btn" title="点赞" :disabled="commentLikePending.has(sub.id)" @click="toggleCommentLike(sub)">
                      <IconHeart :size="12" /> {{ sub.likeCount || 0 }}
                    </button>
                    <button class="action-btn" @click="toggleReplyBox(sub.id)">
                      回复
                    </button>
                  </div>
                  
                  <!-- 针对子评论的回复框 -->
                  <div v-if="replyingTo === sub.id" class="reply-box">
                    <RichTextEditor v-model="replyContent" :placeholder="`回复 @${sub.userNickname || sub.userUsername}...`" />
                    <div class="flex justify-end gap-2 mt-2">
                      <button class="btn-ghost text-xs py-1 px-2" @click="cancelReply">取消</button>
                      <button class="btn-primary text-xs py-1 px-2 rounded" :disabled="submittingReply" @click="submitReply(c.id, sub.userId)">
                        {{ submittingReply ? '发送中...' : '回复' }}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            
          </div>
        </div>
      </div>
      <div v-else class="panel no-comments">
        <IconMessageSquare :size="28" class="no-comments-icon" aria-hidden="true" />
        <p class="no-comments-title">还没有评论</p>
        <p class="muted no-comments-desc">第一个留言，开启讨论吧</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.post-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 0 1.25rem 4rem;
}

.breadcrumb {
  font-size: 0.875rem;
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

.state {
  text-align: center;
  padding: 3rem 1rem;
}

.muted {
  color: var(--muted);
}

.err {
  color: #c62828;
}

.article-card {
  background: var(--surface);
  border-radius: 20px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.06);
  padding: clamp(1.25rem, 4vw, 2rem) clamp(1.25rem, 4vw, 2.25rem) 1.75rem;
}

.article-header {
  margin-bottom: 1.25rem;
}

.category-pill {
  display: inline-flex;
  align-items: center;
  padding: 0.28rem 0.75rem;
  margin-bottom: 0.75rem;
  font-size: 0.78rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: var(--accent);
  background: rgba(194, 8, 6, 0.08);
  border: 1px solid rgba(194, 8, 6, 0.18);
  border-radius: 999px;
  text-decoration: none;
  transition: background 0.2s, border-color 0.2s;
}

.category-pill:hover {
  background: rgba(194, 8, 6, 0.12);
  border-color: rgba(194, 8, 6, 0.28);
}

.title {
  font-family: 'DM Serif Display', serif;
  font-size: clamp(1.45rem, 4vw, 2rem);
  line-height: 1.28;
  margin: 0 0 0.85rem;
  color: var(--text);
  letter-spacing: -0.02em;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.badge { display: inline-flex; padding: 0.1rem 0.5rem; border-radius: 6px; font-size: 0.85rem; font-family: system-ui, -apple-system, sans-serif; font-weight: 700; flex-shrink: 0; vertical-align: middle; }
.badge-top { background: rgba(194, 8, 6, 0.1); color: var(--accent); }
.badge-featured { background: rgba(255, 152, 0, 0.1); color: #ff9800; border: 1px solid rgba(255, 152, 0, 0.3); }

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.35rem 0.5rem;
  font-size: 0.8125rem;
  color: var(--muted);
}

.meta-item--icon {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
}

.meta-ic {
  flex-shrink: 0;
  opacity: 0.75;
}

.meta-sep {
  opacity: 0.45;
  user-select: none;
}

.author-box {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  margin: 0 0 1.5rem;
  padding: 0.9rem 1rem;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 14px;
  background: linear-gradient(135deg, rgba(194, 8, 6, 0.04), rgba(255, 255, 255, 0.5));
}

.author-box--compact {
  background: rgba(0, 0, 0, 0.02);
}

.author-left {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  min-width: 0;
  flex: 1;
}

.author-avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: rgba(194, 8, 6, 0.12);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 0.95rem;
  flex-shrink: 0;
  overflow: hidden;
}

.author-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.author-main {
  /* 纵向排列：第一行昵称 + 等级，第二行 @用户名；避免窄屏被关注按钮挤成竖排 */
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  gap: 0.28rem;
  min-width: 0;
  flex: 1;
}

.author-name-wrap {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.28rem 0.5rem;
  min-width: 0;
  max-width: 100%;
}

/* 等级徽章整块不可拆字；宽度不够时整体换到下一行 */
.author-name-wrap .lv-badge {
  white-space: nowrap;
  flex-shrink: 0;
  line-height: 1.4;
  padding: 0.16rem 0.4rem;
}

.author-name {
  font-weight: 600;
  font-size: 1rem;
  color: var(--text);
  text-decoration: none;
  /* 昵称完整显示，过长才省略，绝不逐字换行 */
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  min-width: 0;
  max-width: 100%;
}

.author-name:hover {
  color: var(--accent);
}

.author-meta {
  color: var(--muted);
  font-size: 0.8125rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.follow-btn {
  flex-shrink: 0;
  white-space: nowrap;
  align-self: center;
  border: none;
  border-radius: 10px;
  padding: 0.5rem 1rem;
  min-height: 40px;
  background: var(--accent);
  color: #fff;
  font-family: inherit;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease, opacity 0.15s;
  box-shadow: 0 2px 10px rgba(194, 8, 6, 0.25);
}

.follow-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 14px rgba(194, 8, 6, 0.3);
}

.follow-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.delete-btn {
  margin-left: auto;
  border: 1px solid rgba(194, 8, 6, 0.35);
  background: transparent;
  color: var(--accent);
  border-radius: 8px;
  padding: 0.25rem 0.75rem;
  font-family: inherit;
  font-size: 0.8125rem;
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}

.delete-btn:hover:not(:disabled) {
  background: var(--accent);
  color: #fff;
}

.delete-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.post-video-container {
  margin: 0 0 1.5rem;
  border-radius: 14px;
  overflow: hidden;
  background: #0a0a0a;
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.12);
}

.post-video {
  width: 100%;
  max-height: min(56vh, 420px);
  display: block;
}

.article-body {
  margin-top: 0;
  padding-top: 0;
  border-top: none;
}

.content {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.78;
  font-size: 1.0625rem;
  color: var(--text);
}

.content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 10px;
  margin: 0.75rem 0;
}

.content :deep(a) {
  color: var(--accent);
  text-underline-offset: 2px;
}

.content :deep(a.content-topic-link) {
  display: inline-block;
  color: var(--accent);
  background: rgba(194, 8, 6, 0.08);
  padding: 0.15rem 0.5rem;
  border-radius: 12px;
  margin: 0.15rem 0.25rem;
  text-decoration: none;
  font-weight: 600;
  font-size: 0.92rem;
  transition: all 0.2s cubic-bezier(0.2, 0, 0, 1);
  border: 1px solid transparent;
}

.content :deep(a.content-topic-link:hover) {
  background: rgba(194, 8, 6, 0.12);
  border-color: rgba(194, 8, 6, 0.25);
  transform: translateY(-1px);
}

.content :deep(p) {
  margin: 0 0 0.85rem;
}

.content :deep(p:last-child) {
  margin-bottom: 0;
}

.post-images-grid {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  margin-top: 1.5rem;
}

.post-image {
  width: 100%;
  height: auto;
  max-height: 75vh;
  object-fit: contain;
  background: var(--surface-hover);
  border-radius: 16px;
  border: 1px solid rgba(0, 0, 0, 0.04);
}

.engagement-panel {
  margin-top: 2rem;
  padding: 1.15rem 1.2rem 1.2rem;
  border-radius: 16px;
  background: rgba(194, 8, 6, 0.045);
  border: 1px solid rgba(194, 8, 6, 0.1);
}

.engage-hint {
  margin: 0 0 0.85rem;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--text);
}

.engage-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
}

.engage-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.45rem;
  min-height: 44px;
  padding: 0 1rem;
  border-radius: 12px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  background: var(--surface);
  font-family: inherit;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--text);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s, color 0.2s, transform 0.12s;
}

.engage-btn:hover:not(:disabled) {
  border-color: rgba(194, 8, 6, 0.35);
  transform: translateY(-1px);
}

.engage-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
  transform: none;
}

.engage-btn--active {
  background: rgba(194, 8, 6, 0.12);
  border-color: rgba(194, 8, 6, 0.35);
  color: var(--accent);
}

.engage-btn--ghost {
  background: transparent;
}

.engage-ic {
  flex-shrink: 0;
}

.engage-num {
  font-variant-numeric: tabular-nums;
  padding: 0.1rem 0.45rem;
  margin-left: 0.1rem;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.05);
  font-size: 0.8125rem;
}

.engage-btn--active .engage-num {
  background: rgba(194, 8, 6, 0.15);
}

@media (max-width: 640px) {
  .engage-actions {
    flex-direction: column;
  }

  .engage-btn {
    width: 100%;
  }
}

.comments-section {
  margin-top: 2.25rem;
}

.comments-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.comments-title {
  font-family: 'DM Sans', sans-serif;
  font-size: 1.15rem;
  font-weight: 700;
  margin: 0;
  color: var(--text);
}

.comments-count {
  font-size: 0.8125rem;
  color: var(--muted);
  font-weight: 500;
}

.panel {
  background: var(--surface);
  border-radius: 16px;
  border: 1px solid rgba(0, 0, 0, 0.07);
  padding: 1.25rem 1.35rem;
  margin-bottom: 1rem;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
}

.panel--editor {
  padding-top: 1rem;
}

.editor-label {
  margin: 0 0 0.5rem;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--text);
}

.comment-editor-wrapper {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.comment-actions {
  display: flex;
  justify-content: flex-end;
}

.btn-submit {
  min-height: 42px;
  padding: 0 1.35rem;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-family: inherit;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s, transform 0.12s;
  box-shadow: 0 2px 10px rgba(194, 8, 6, 0.22);
}

.btn-submit:hover:not(:disabled) {
  transform: translateY(-1px);
}

.btn-submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.comment-item {
  display: flex;
  gap: 1rem;
  padding: 1.25rem 0;
  border-bottom: 1px solid #f0f0f0;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-av {
  width: 48px;
  height: 48px;
  flex-shrink: 0;
  border-radius: 50%;
  background: rgba(194, 8, 6, 0.08);
  color: var(--accent);
  font-size: 0.9rem;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  box-shadow: inset 0 0 0 1px rgba(0,0,0,0.05);
}

.comment-av-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.comment-body {
  flex: 1;
  min-width: 0;
  padding-top: 0.2rem;
}

.comment-header {
  display: flex;
  align-items: baseline;
  margin-bottom: 0.5rem;
}

.comment-author-wrap {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.comment-author {
  font-weight: 600;
  font-size: 0.95rem;
  color: #fb7299; /* B站风格的粉色名字 */
}

.lv-badge-sm {
  font-size: 0.65rem;
  padding: 0.1rem 0.35rem;
}

.comment-content {
  line-height: 1.6;
  font-size: 0.95rem;
  color: #222;
  margin-bottom: 0.5rem;
}

.comment-content :deep(img) {
  max-width: 100%;
  border-radius: 8px;
  margin-top: 0.5rem;
}

.comment-actions-bar {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  color: #999;
  font-size: 0.8rem;
  margin-top: 0.5rem;
}

.comment-time {
  color: #999;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  cursor: pointer;
  transition: color 0.2s;
  background: none;
  border: none;
  padding: 0;
  color: inherit;
}

.action-btn:hover:not(:disabled) {
  color: #00a1d6; /* B站蓝 */
}

.action-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.comments-error {
  text-align: center;
}

.sub-comments {
  margin-top: 0.75rem;
  padding: 1rem;
  background: #f4f5f7; /* B站二级评论区的浅灰底色 */
  border-radius: 4px;
}

.sub-comment-item {
  display: flex;
  gap: 0.75rem;
  padding: 0.75rem 0;
}

.sub-comment-item .comment-av {
  width: 32px;
  height: 32px;
  font-size: 0.7rem;
}

.sub-comment-item .comment-body {
  padding-top: 0;
}

.sub-comment-item .comment-author {
  font-size: 0.85rem;
  color: #6d757a; /* 子评论作者名颜色稍暗 */
}

.sub-comment-item .comment-content {
  font-size: 0.85rem;
  display: inline; /* 紧凑排版 */
}

.reply-box {
  margin-top: 0.75rem;
  background: #fff;
  border-radius: 4px;
  border: 1px solid #e5e9ef;
  padding: 0.75rem;
}

.no-comments {
  text-align: center;
  padding: 2.5rem 1.5rem;
}

.no-comments-icon {
  color: rgba(194, 8, 6, 0.25);
  margin-bottom: 0.75rem;
}

.no-comments-title {
  margin: 0 0 0.35rem;
  font-weight: 600;
  color: var(--text);
}

.no-comments-desc {
  margin: 0;
  font-size: 0.875rem;
}

/* 小屏 / 触屏：作者卡片收紧，昵称与等级保持完整横排，关注按钮不被挤压 */
@media (max-width: 900px), (pointer: coarse) {
  .author-box {
    gap: 0.5rem;
    padding: 0.75rem 0.8rem;
    align-items: flex-start;
  }
  .author-left { gap: 0.6rem; }
  .author-avatar { width: 42px; height: 42px; font-size: 0.85rem; }
  .author-name { font-size: 0.94rem; }
  .author-name-wrap { gap: 0.25rem 0.4rem; }
  .author-name-wrap .lv-badge { font-size: 0.66rem; }
  .author-meta { font-size: 0.75rem; }
  .follow-btn {
    padding: 0.42rem 0.75rem;
    min-height: 36px;
    font-size: 0.8rem;
    border-radius: 999px;
  }
}
</style>
