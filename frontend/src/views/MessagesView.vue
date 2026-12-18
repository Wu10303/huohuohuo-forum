<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { http } from '../api/http'
import { WS_URL } from '../config/runtime'
import { applyMessageSummaryToNavUnread } from '../composables/navUnread'
import { useToast } from '../composables/toast'
import { resolveAvatarSrc, isAvatarImageUrl, avatarFallbackLetter } from '../utils/avatar'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const route = useRoute()
const router = useRouter()
const activeTab = ref('dm')

/** 与后端 Notification.type 数值一致 */
const NOTIFY_TYPE = {
  SYSTEM: 1,
  COMMENT: 2,
  MENTION: 3,
  LIKE: 4,
  FOLLOW: 5,
  FAVORITE: 6,
}

function notifyTypeCode(n) {
  const t = n?.type
  if (t == null) return null
  const c = Number(t)
  return Number.isFinite(c) ? c : null
}

function notifyRelatedId(n) {
  const r = n?.relatedId ?? n?.targetId
  if (r == null || r === '') return null
  const id = Number(r)
  return Number.isFinite(id) && id > 0 ? id : null
}

/** 详情页路由：帖子类用 relatedId；关注通知为粉丝 userId */
function notifyDetailTo(n) {
  const code = notifyTypeCode(n)
  const rid = notifyRelatedId(n)
  if (rid == null) return null
  if (
    code === NOTIFY_TYPE.LIKE ||
    code === NOTIFY_TYPE.COMMENT ||
    code === NOTIFY_TYPE.MENTION ||
    code === NOTIFY_TYPE.FAVORITE
  ) {
    return `/post/${rid}`
  }
  if (code === NOTIFY_TYPE.FOLLOW) {
    return `/u/${rid}`
  }
  return null
}

function notifyIconWrapClass(n) {
  const c = notifyTypeCode(n)
  switch (c) {
    case NOTIFY_TYPE.LIKE:
      return 'icon-like'
    case NOTIFY_TYPE.COMMENT:
    case NOTIFY_TYPE.MENTION:
      return 'icon-comment'
    case NOTIFY_TYPE.FOLLOW:
      return 'icon-follow'
    case NOTIFY_TYPE.FAVORITE:
      return 'icon-favorite'
    default:
      return 'icon-system'
  }
}

function isNotifyUnread(n) {
  return n?.isRead === 0 || n?.isRead === '0'
}

const notifyType = ref('all')

const summary = ref({ notificationUnread: 0, dmUnread: 0, groupUnread: 0 })
const notifications = ref([])
const notifyUnread = ref({})

const dmSessions = ref([])
/** 已关注、但尚未产生 dm_session 的博主（可点此发起私信） */
const dmFolloweesWithoutSession = ref([])
const selectedSessionId = ref(null)
const dmMessages = ref([])
const dmInput = ref('')
const dmDraftTarget = ref(null)

const groups = ref([])
const selectedGroupId = ref(null)
const groupMessages = ref([])
const groupInput = ref('')
const groupMembers = ref([])
const groupMembersPanelOpen = ref(false)
const groupMemberKeyword = ref('')
const memberActionLoadingMap = ref({})
const myFollowingIds = ref([])
const memberDetailOpen = ref(false)
const memberDetailLoading = ref(false)
const memberDetailProfile = ref(null)
const newGroupName = ref('')

const loading = ref(false)
const error = ref('')
const { success, error: toastError, info } = useToast()
const sendingDm = ref(false)
const sendingGroup = ref(false)
const creatingGroup = ref(false)
const markingAllRead = ref(false)
const dmListRef = ref(null)
const groupListRef = ref(null)
let wsClient = null
let meId = null
/** 与模板同步的当前用户 id（用于群主判断等） */
const meIdRef = ref(null)
const meAvatar = ref('')
const meNickname = ref('')
let groupSub = null
let StompClientCtor = null
let SockJSCtor = null

const selectedSession = computed(() => dmSessions.value.find((s) => s.id === selectedSessionId.value) || null)
const selectedGroup = computed(() => groups.value.find((g) => g.id === selectedGroupId.value) || null)
const selectedGroupMemberCount = computed(() => {
  const n = Number(selectedGroup.value?.memberCount)
  if (Number.isFinite(n) && n > 0) return n
  return groupMembers.value.length
})
const groupMembersStack = computed(() => groupMembers.value.slice(0, 4))
const groupMembersStackExtra = computed(() =>
  Math.max(groupMembers.value.length - groupMembersStack.value.length, 0),
)
const filteredGroupMembers = computed(() => {
  const kw = String(groupMemberKeyword.value || '').trim().toLowerCase()
  const source = groupMembers.value
  if (!kw) return source
  return source.filter((u) => {
    const nickname = String(u?.nickname || '').toLowerCase()
    const username = String(u?.username || '').toLowerCase()
    return nickname.includes(kw) || username.includes(kw) || String(u?.id || '').includes(kw)
  })
})
const isMemberDetailSelf = computed(
  () => Number(memberDetailProfile.value?.user?.id) === Number(meId),
)
const isGroupOwner = computed(
  () => selectedGroup.value != null && Number(selectedGroup.value.ownerId) === Number(meIdRef.value),
)

const groupInviteOpen = ref(false)
const groupInviteLoading = ref(false)
const groupInviteSubmitting = ref(false)
const groupInviteCandidates = ref([])
const groupInviteSelectedIds = ref([])

function truthyFollow(v) {
  return v === true || v === 1 || Number(v) === 1
}

const currentDmTarget = computed(() => {
  if (selectedSession.value) {
    return {
      id: Number(selectedSession.value.partnerId),
      nickname: selectedSession.value.partnerNickname,
      username: selectedSession.value.partnerUsername,
      avatar: selectedSession.value.partnerAvatar,
      fromSession: true,
      followingPartner: truthyFollow(selectedSession.value.followingPartner),
    }
  }
  if (dmDraftTarget.value) {
    return {
      id: Number(dmDraftTarget.value.id),
      nickname: dmDraftTarget.value.nickname,
      username: dmDraftTarget.value.username,
      avatar: dmDraftTarget.value.avatar,
      fromSession: false,
      followingPartner: Boolean(dmDraftTarget.value.followingPartner),
    }
  }
  return null
})

const partnerAvatarResolved = computed(() => resolveAvatarSrc(currentDmTarget.value?.avatar))
const meAvatarResolved = computed(() => resolveAvatarSrc(meAvatar.value))
const partnerLetter = computed(() =>
  avatarFallbackLetter(currentDmTarget.value?.nickname, currentDmTarget.value?.username),
)
const meLetter = computed(() => avatarFallbackLetter(meNickname.value, ''))

function safeMessage(err) {
  return err?.response?.data?.message || err?.message || '网络错误'
}

function applyTargetFromRoute() {
  const raw = route.query.toUserId
  const id = Number(raw)
  if (raw != null && Number.isFinite(id) && id > 0) {
    activeTab.value = 'dm'
    return id
  }
  return null
}

async function ensureWsDeps() {
  if (StompClientCtor && SockJSCtor) return
  const [{ Client }, sockModule] = await Promise.all([
    import('@stomp/stompjs'),
    import('sockjs-client/dist/sockjs'),
  ])
  StompClientCtor = Client
  SockJSCtor = sockModule.default || sockModule
}

async function fetchMe() {
  const meRes = await http.get('/user/me')
  if (meRes.data.code !== 200) throw new Error(meRes.data.message || '请先登录')
  const u = meRes.data.data
  meId = u.id
  meIdRef.value = u.id
  meAvatar.value = u.avatar || ''
  meNickname.value = u.nickname || u.username || ''
}

async function fetchSummary() {
  const res = await http.get('/message/summary')
  if (res.data.code === 200) {
    summary.value = res.data.data || summary.value
    applyMessageSummaryToNavUnread(res.data.data)
  }
}

async function openNotifyDetail(n) {
  if (!n) return
  if (n.id != null && isNotifyUnread(n)) {
    try {
      const res = await http.put(`/notification/${n.id}/read`)
      if (res.data.code === 200) {
        n.isRead = 1
        await fetchSummary()
      }
    } catch {
      // ignore
    }
  }
  const to = notifyDetailTo(n)
  if (to) await router.push(to)
}

async function fetchNotifications() {
  const res = await http.get('/notification/grouped', {
    params: { type: notifyType.value, page: 1, size: 40 },
  })
  if (res.data.code !== 200) throw new Error(res.data.message || '加载通知失败')
  notifications.value = res.data.data?.list ?? []
  notifyUnread.value = res.data.data?.unread ?? {}
}

async function fetchDmSessions() {
  const res = await http.get('/message/dm/sessions', { params: { page: 1, size: 50 } })
  if (res.data.code !== 200) throw new Error(res.data.message || '加载会话失败')
  dmSessions.value = (res.data.data ?? []).sort(
    (a, b) => new Date(b.lastTime || 0).getTime() - new Date(a.lastTime || 0).getTime(),
  )
  if (selectedSessionId.value && !dmSessions.value.some((s) => s.id === selectedSessionId.value)) {
    selectedSessionId.value = null
  }
}

async function fetchDmFolloweesWithoutSession() {
  if (!meId) return
  try {
    const res = await http.get(`/user/${meId}/following`, { params: { page: 1, size: 200 } })
    if (res.data.code !== 200) return
    const following = res.data.data ?? []
    myFollowingIds.value = following.map((u) => Number(u?.id)).filter((id) => Number.isFinite(id) && id > 0)
    const partnerIds = new Set(dmSessions.value.map((s) => Number(s.partnerId)))
    dmFolloweesWithoutSession.value = following.filter((u) => u?.id != null && !partnerIds.has(Number(u.id)))
  } catch {
    dmFolloweesWithoutSession.value = []
    myFollowingIds.value = []
  }
}

async function refreshDmSidebar() {
  await fetchDmSessions()
  await fetchDmFolloweesWithoutSession()
}

function selectFolloweeDraft(u) {
  if (!u?.id) return
  selectedSessionId.value = null
  dmDraftTarget.value = {
    id: Number(u.id),
    nickname: u.nickname,
    username: u.username,
    avatar: u.avatar,
    followingPartner: true,
  }
}

async function prepareDmTarget(targetUserId) {
  const id = Number(targetUserId)
  if (!Number.isFinite(id) || id <= 0 || id === Number(meId)) return
  const existing = dmSessions.value.find((s) => Number(s.partnerId) === id)
  if (existing) {
    selectedSessionId.value = existing.id
    dmDraftTarget.value = null
    return
  }
  const pRes = await http.get(`/user/${id}/profile`)
  if (pRes.data.code !== 200) throw new Error(pRes.data.message || '私信对象不存在')
  const u = pRes.data.data?.user
  if (!u) throw new Error('私信对象不存在')
  const rel = pRes.data.data?.relation
  dmDraftTarget.value = {
    id: Number(u.id),
    nickname: u.nickname,
    username: u.username,
    avatar: u.avatar,
    followingPartner: Boolean(rel?.following),
  }
  selectedSessionId.value = null
}

async function fetchDmMessages() {
  if (!selectedSessionId.value) {
    dmMessages.value = []
    return
  }
  const res = await http.get(`/message/dm/${selectedSessionId.value}/messages`, {
    params: { page: 1, size: 60 },
  })
  if (res.data.code !== 200) throw new Error(res.data.message || '加载私信失败')
  dmMessages.value = res.data.data?.messages ?? []
  await nextTick()
  if (dmListRef.value) dmListRef.value.scrollTop = dmListRef.value.scrollHeight
  await fetchSummary()
  await refreshDmSidebar()
}

async function fetchGroups() {
  const res = await http.get('/group/list')
  if (res.data.code !== 200) throw new Error(res.data.message || '加载群聊失败')
  groups.value = res.data.data ?? []
  if (!selectedGroupId.value && groups.value.length) {
    selectedGroupId.value = groups.value[0].id
  }
}

async function fetchGroupMessages() {
  if (!selectedGroupId.value) {
    groupMessages.value = []
    return
  }
  const res = await http.get(`/group/${selectedGroupId.value}/messages`, {
    params: { page: 1, size: 60 },
  })
  if (res.data.code !== 200) throw new Error(res.data.message || '加载群消息失败')
  groupMessages.value = res.data.data ?? []
  await nextTick()
  if (groupListRef.value) groupListRef.value.scrollTop = groupListRef.value.scrollHeight
  await fetchSummary()
  await fetchGroups()
}

async function fetchGroupMembers() {
  if (!selectedGroupId.value) {
    groupMembers.value = []
    return
  }
  const res = await http.get(`/group/${selectedGroupId.value}/members`)
  if (res.data.code !== 200) throw new Error(res.data.message || '加载群成员失败')
  groupMembers.value = res.data.data ?? []
}

async function sendDm() {
  const content = dmInput.value.trim()
  if (!content) {
    info('请输入私信内容')
    return
  }

  const toUserId = currentDmTarget.value?.id ? Number(currentDmTarget.value.id) : null
  if (!toUserId) {
    error.value = '请先从会话列表选择一个聊天对象'
    info(error.value)
    return
  }

  if (sendingDm.value) return
  sendingDm.value = true
  try {
    const res = await http.post('/message/dm/send', { toUserId, content })
    if (res.data.code !== 200) throw new Error(res.data.message || '发送失败')
    dmInput.value = ''
    error.value = ''
    await refreshDmSidebar()
    const newSession = dmSessions.value.find((s) => Number(s.partnerId) === Number(toUserId))
    if (newSession) {
      selectedSessionId.value = newSession.id
      dmDraftTarget.value = null
    }
    await fetchDmMessages()
    success('私信已发送')
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    sendingDm.value = false
  }
}

async function createGroup() {
  const name = newGroupName.value.trim()
  if (!name) {
    info('请输入群名称')
    return
  }
  if (creatingGroup.value) return
  creatingGroup.value = true
  try {
    const res = await http.post('/group/create', { name })
    if (res.data.code !== 200) throw new Error(res.data.message || '创建群失败')
    newGroupName.value = ''
    await fetchGroups()
    if (res.data.data?.id) selectedGroupId.value = res.data.data.id
    await fetchGroupMessages()
    success('群聊创建成功')
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    creatingGroup.value = false
  }
}

function closeGroupInvite() {
  groupInviteOpen.value = false
  groupInviteCandidates.value = []
  groupInviteSelectedIds.value = []
}

function closeGroupMembersPanel() {
  groupMembersPanelOpen.value = false
  groupMemberKeyword.value = ''
}

function openGroupMembersPanel() {
  if (!selectedGroupId.value) {
    info('请先选择群聊')
    return
  }
  groupMembersPanelOpen.value = true
}

function isFollowingUserId(userId) {
  const id = Number(userId)
  return myFollowingIds.value.includes(id)
}

async function toggleFollowMember(u) {
  const targetId = Number(u?.id)
  if (!Number.isFinite(targetId) || targetId <= 0 || targetId === Number(meId)) return
  if (memberActionLoadingMap.value[targetId]) return
  memberActionLoadingMap.value = { ...memberActionLoadingMap.value, [targetId]: true }
  try {
    const { data } = await http.post(`/interaction/user/${targetId}/follow`)
    if (data.code !== 200) throw new Error(data.message || '操作失败')
    const followed = Boolean(data.data)
    const set = new Set(myFollowingIds.value)
    if (followed) set.add(targetId)
    else set.delete(targetId)
    myFollowingIds.value = Array.from(set)
    success(followed ? '已关注该成员' : '已取消关注')
    await refreshDmSidebar()
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    memberActionLoadingMap.value = { ...memberActionLoadingMap.value, [targetId]: false }
  }
}

function closeMemberDetail() {
  memberDetailOpen.value = false
  memberDetailProfile.value = null
  memberDetailLoading.value = false
}

async function openMemberDetail(u) {
  const targetId = Number(u?.id)
  if (!Number.isFinite(targetId) || targetId <= 0) return
  memberDetailOpen.value = true
  memberDetailLoading.value = true
  memberDetailProfile.value = null
  try {
    const { data } = await http.get(`/user/${targetId}/profile`)
    if (data.code !== 200) throw new Error(data.message || '加载成员详情失败')
    memberDetailProfile.value = data.data || null
  } catch (e) {
    toastError(safeMessage(e))
    closeMemberDetail()
  } finally {
    memberDetailLoading.value = false
  }
}

async function dmMember(u) {
  const targetId = Number(u?.id)
  if (!Number.isFinite(targetId) || targetId <= 0 || targetId === Number(meId)) return
  closeGroupMembersPanel()
  activeTab.value = 'dm'
  await router.push({ path: '/messages', query: { toUserId: targetId } })
}

async function openGroupInvite() {
  if (!selectedGroupId.value) {
    info('请先选择群聊')
    return
  }
  groupInviteOpen.value = true
  groupInviteSelectedIds.value = []
  groupInviteLoading.value = true
  groupInviteCandidates.value = []
  try {
    const res = await http.get(`/group/${selectedGroupId.value}/invite-candidates`)
    if (res.data.code !== 200) throw new Error(res.data.message || '加载粉丝列表失败')
    groupInviteCandidates.value = res.data.data ?? []
  } catch (e) {
    toastError(safeMessage(e))
    closeGroupInvite()
  } finally {
    groupInviteLoading.value = false
  }
}

function setGroupInviteSelected(userId, checked) {
  const id = Number(userId)
  const arr = [...groupInviteSelectedIds.value]
  const i = arr.indexOf(id)
  if (checked && i < 0) arr.push(id)
  if (!checked && i >= 0) arr.splice(i, 1)
  groupInviteSelectedIds.value = arr
}

async function submitGroupInvite() {
  if (!selectedGroupId.value) return
  const ids = groupInviteSelectedIds.value
  if (!ids.length) {
    info('请选择要邀请的粉丝')
    return
  }
  if (groupInviteSubmitting.value) return
  groupInviteSubmitting.value = true
  try {
    const res = await http.post(`/group/${selectedGroupId.value}/invite-followers`, { userIds: ids })
    if (res.data.code !== 200) throw new Error(res.data.message || '邀请失败')
    const payload = res.data.data || {}
    const n = Number(payload.addedCount) || 0
    const skipped = payload.skipped || []
    if (n > 0) success(`已邀请 ${n} 位粉丝入群`)
    else info('没有新成员加入（可能已在群内或不符合条件）')
    if (skipped.length) info(String(skipped.slice(0, 3).join('；')) + (skipped.length > 3 ? '…' : ''))
    closeGroupInvite()
    await Promise.all([fetchGroups(), fetchGroupMembers(), fetchGroupMessages()])
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    groupInviteSubmitting.value = false
  }
}

async function sendGroupMessage() {
  const content = groupInput.value.trim()
  if (!selectedGroupId.value) {
    info('请先选择群聊')
    return
  }
  if (!content) {
    info('请输入群消息')
    return
  }
  if (sendingGroup.value) return
  sendingGroup.value = true
  try {
    const res = await http.post(`/group/${selectedGroupId.value}/send`, { content })
    if (res.data.code !== 200) throw new Error(res.data.message || '发送失败')
    groupInput.value = ''
    await fetchGroupMessages()
    success('群消息已发送')
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    sendingGroup.value = false
  }
}

async function markAllRead() {
  if (markingAllRead.value) return
  markingAllRead.value = true
  try {
    const res = await http.put('/notification/read-all')
    if (res.data.code !== 200) throw new Error(res.data.message || '操作失败')
    await fetchNotifications()
    await fetchSummary()
    success('通知已全部标记为已读')
  } catch (e) {
    toastError(safeMessage(e))
  } finally {
    markingAllRead.value = false
  }
}

// WebSocket 不可用时的轮询兜底：token 过期、STOMP ERROR、连接断开时仍能刷新消息。
// 连接恢复（onConnect）即停止轮询，组件卸载时也会清理。
let wsFallbackTimer = null

function stopWsFallback() {
  if (wsFallbackTimer) {
    clearInterval(wsFallbackTimer)
    wsFallbackTimer = null
  }
}

function startWsFallback() {
  if (wsFallbackTimer) return
  wsFallbackTimer = setInterval(async () => {
    if (typeof document !== 'undefined' && document.hidden) return
    try {
      await fetchSummary()
      if (activeTab.value === 'notification') await fetchNotifications()
      else if (activeTab.value === 'dm') {
        await refreshDmSidebar()
        await fetchDmMessages()
      } else if (activeTab.value === 'group') await fetchGroupMessages()
    } catch (e) {
      // 401 由 http 拦截器统一跳登录；其它错误静默，等下一次轮询重试
      console.warn('WS fallback poll failed:', safeMessage(e))
    }
  }, 15000)
}

async function connectWs() {
  if (!meId) return
  const token = localStorage.getItem('huoh_token')
  if (!token) {
    startWsFallback()
    return // 未登录不建立连接；后端同样会拒绝无 token 的 CONNECT
  }
  try {
    await ensureWsDeps()
    wsClient = new StompClientCtor({
      webSocketFactory: () => new SockJSCtor(WS_URL),
      // CONNECT 帧携带 JWT，后端 WsAuthChannelInterceptor 校验后写入会话身份
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => {
        stopWsFallback()
        wsClient.subscribe(`/topic/user/${meId}/unread`, async () => {
          await fetchSummary()
        })
        wsClient.subscribe(`/topic/user/${meId}/notification`, async () => {
          if (activeTab.value === 'notification') await fetchNotifications()
        })
        wsClient.subscribe(`/topic/user/${meId}/dm`, async () => {
          await refreshDmSidebar()
          if (activeTab.value === 'dm') await fetchDmMessages()
        })
        subscribeSelectedGroup()
      },
      onStompError: (frame) => {
        console.warn('WebSocket STOMP error:', frame?.headers?.message || frame)
        startWsFallback()
      },
      onWebSocketClose: () => {
        startWsFallback()
      },
      debug: () => {},
    })
    wsClient.activate()
  } catch (e) {
    // WebSocket 失败不阻断页面主流程，退化为轮询
    console.warn('WebSocket init failed:', e)
    startWsFallback()
  }
}

function disconnectWs() {
  stopWsFallback()
  if (groupSub) {
    groupSub.unsubscribe()
    groupSub = null
  }
  if (wsClient) {
    wsClient.deactivate()
    wsClient = null
  }
}

function subscribeSelectedGroup() {
  if (!wsClient || !wsClient.connected || !selectedGroupId.value) return
  if (groupSub) {
    groupSub.unsubscribe()
    groupSub = null
  }
  groupSub = wsClient.subscribe(`/topic/group/${selectedGroupId.value}`, async () => {
    if (activeTab.value === 'group') await fetchGroupMessages()
  })
}

async function init() {
  loading.value = true
  error.value = ''
  try {
    const routeTargetId = applyTargetFromRoute()
    await fetchMe()
    await Promise.all([fetchSummary(), fetchNotifications(), fetchGroups()])
    await refreshDmSidebar()
    if (routeTargetId) {
      await prepareDmTarget(routeTargetId)
    }
    await Promise.all([fetchDmMessages(), fetchGroupMessages()])
    await connectWs()
  } catch (e) {
    error.value = safeMessage(e)
    toastError(error.value)
  } finally {
    loading.value = false
  }
}

watch(activeTab, async (tab) => {
  try {
    error.value = ''
    if (tab === 'notification') await fetchNotifications()
    if (tab === 'dm') {
      await refreshDmSidebar()
      await fetchDmMessages()
    }
    if (tab === 'group') {
      await fetchGroups()
      await fetchGroupMembers()
      await fetchGroupMessages()
    }
  } catch (e) {
    error.value = safeMessage(e)
    toastError(error.value)
  }
})

watch(notifyType, async () => {
  try {
    await fetchNotifications()
  } catch (e) {
    error.value = safeMessage(e)
    toastError(error.value)
  }
})

watch(selectedSessionId, async () => {
  try {
    if (selectedSession.value?.partnerId) dmDraftTarget.value = null
    await fetchDmMessages()
  } catch (e) {
    error.value = safeMessage(e)
    toastError(error.value)
  }
})

watch(selectedGroupId, async () => {
  closeGroupInvite()
  closeGroupMembersPanel()
  try {
    await fetchGroupMembers()
    await fetchGroupMessages()
    subscribeSelectedGroup()
  } catch (e) {
    error.value = safeMessage(e)
    toastError(error.value)
  }
})

onMounted(init)
onUnmounted(disconnectWs)
watch(
  () => route.query.toUserId,
  async (val) => {
    const id = Number(val)
    if (!Number.isFinite(id) || id <= 0 || !meId) return
    try {
      await refreshDmSidebar()
      await prepareDmTarget(id)
      await fetchDmMessages()
    } catch (e) {
      error.value = safeMessage(e)
      toastError(error.value)
    }
  },
)
</script>

<template>
  <div class="page msg-page">
    <header class="head">
      <h1>消息中心</h1>
      <div class="badges">
        <button type="button" class="badge-chip" :class="{ 'is-active': activeTab === 'dm' }" @click="activeTab = 'dm'">
          私信 {{ summary.dmUnread ?? 0 }}
        </button>
        <button type="button" class="badge-chip" :class="{ 'is-active': activeTab === 'notification' }" @click="activeTab = 'notification'">
          通知 {{ summary.notificationUnread ?? 0 }}
        </button>
        <button type="button" class="badge-chip" :class="{ 'is-active': activeTab === 'group' }" @click="activeTab = 'group'">
          群聊 {{ summary.groupUnread ?? 0 }}
        </button>
      </div>
    </header>

    <p v-if="loading" class="state muted">加载中…</p>
    <p v-else-if="error" class="state err">{{ error }}</p>

    <template v-else>
      <div class="tabs">
        <button class="tab" :class="{ active: activeTab === 'dm' }" @click="activeTab = 'dm'">私信</button>
        <button class="tab" :class="{ active: activeTab === 'notification' }" @click="activeTab = 'notification'">通知</button>
        <button class="tab" :class="{ active: activeTab === 'group' }" @click="activeTab = 'group'">群聊</button>
      </div>

      <section v-if="activeTab === 'notification'" class="panel notification-panel">
        <div class="notify-header">
          <div class="notify-filters">
            <button class="filter-btn" :class="{ active: notifyType === 'all' }" @click="notifyType = 'all'">全部 ({{ notifyUnread.all ?? 0 }})</button>
            <button class="filter-btn" :class="{ active: notifyType === 'like' }" @click="notifyType = 'like'">点赞 ({{ notifyUnread.like ?? 0 }})</button>
            <button class="filter-btn" :class="{ active: notifyType === 'comment' }" @click="notifyType = 'comment'">评论 ({{ notifyUnread.comment ?? 0 }})</button>
            <button class="filter-btn" :class="{ active: notifyType === 'follow' }" @click="notifyType = 'follow'">关注 ({{ notifyUnread.follow ?? 0 }})</button>
            <button class="filter-btn" :class="{ active: notifyType === 'system' }" @click="notifyType = 'system'">系统 ({{ notifyUnread.system ?? 0 }})</button>
          </div>
          <button class="btn-outline btn-sm" :disabled="markingAllRead" @click="markAllRead">
            {{ markingAllRead ? '处理中…' : '全部标记为已读' }}
          </button>
        </div>

        <ul class="notify-list">
          <li
            v-for="n in notifications"
            :key="n.id"
            class="notify-item"
            :class="{ 'is-unread': isNotifyUnread(n), 'is-clickable': !!notifyDetailTo(n) }"
            :title="notifyDetailTo(n) ? '点击查看详情' : '点击标记已读'"
            role="button"
            tabindex="0"
            @click="openNotifyDetail(n)"
            @keyup.enter="openNotifyDetail(n)"
          >
            <div class="notify-icon-wrap" :class="notifyIconWrapClass(n)">
              <IconHeart v-if="notifyTypeCode(n) === NOTIFY_TYPE.LIKE" :size="20" />
              <IconMessageSquare
                v-else-if="notifyTypeCode(n) === NOTIFY_TYPE.COMMENT || notifyTypeCode(n) === NOTIFY_TYPE.MENTION"
                :size="20"
              />
              <IconUser v-else-if="notifyTypeCode(n) === NOTIFY_TYPE.FOLLOW" :size="20" />
              <IconBookmark v-else-if="notifyTypeCode(n) === NOTIFY_TYPE.FAVORITE" :size="20" />
              <IconBell v-else :size="20" />
            </div>
            <div class="notify-content-wrap">
              <div class="notify-title-row">
                <h4 class="notify-title">{{ n.title }}</h4>
                <span class="notify-time">{{ dayjs(n.createTime).fromNow() }}</span>
              </div>
              <p class="notify-content">{{ n.content }}</p>
              <span v-if="notifyDetailTo(n)" class="notify-link">查看详情 &rarr;</span>
            </div>
            <div v-if="isNotifyUnread(n)" class="unread-dot" title="未读"></div>
          </li>
          <li v-if="!notifications.length" class="empty-state">
            <IconBell :size="48" class="empty-icon" />
            <p>暂无此类通知</p>
          </li>
        </ul>
      </section>

      <section v-if="activeTab === 'dm'" class="split">
        <aside class="left panel">
          <h3>会话</h3>
          <ul class="list session-list">
            <li v-for="s in dmSessions" :key="'s-' + s.id" class="item clickable session-item" :class="{ active: selectedSessionId === s.id }" @click="selectedSessionId = s.id">
              <div class="session-item-inner">
                <div class="session-av">
                  <img
                    v-if="isAvatarImageUrl(s.partnerAvatar)"
                    :src="resolveAvatarSrc(s.partnerAvatar)"
                    alt=""
                  />
                  <span v-else>{{ avatarFallbackLetter(s.partnerNickname, s.partnerUsername) }}</span>
                </div>
                <div class="session-item-body">
                  <div class="row-between">
                    <div class="session-head">
                      <strong>{{ s.partnerNickname || s.partnerUsername }}</strong>
                      <span v-if="truthyFollow(s.followingPartner)" class="tag-blogger">已关注</span>
                    </div>
                    <span v-if="s.unreadCount" class="pill">{{ s.unreadCount }}</span>
                  </div>
                  <p class="muted small">{{ s.lastMessage || '还没有消息' }}</p>
                </div>
              </div>
            </li>
            <li v-if="dmFolloweesWithoutSession.length" class="session-divider" aria-hidden="true">
              <span class="session-divider-text">我关注的博主 · 尚未私信</span>
            </li>
            <li
              v-for="u in dmFolloweesWithoutSession"
              :key="'f-' + u.id"
              class="item clickable item-followee session-item"
              :class="{ active: !selectedSessionId && dmDraftTarget?.id === u.id }"
              @click="selectFolloweeDraft(u)"
            >
              <div class="session-item-inner">
                <div class="session-av">
                  <img v-if="isAvatarImageUrl(u.avatar)" :src="resolveAvatarSrc(u.avatar)" alt="" />
                  <span v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</span>
                </div>
                <div class="session-item-body">
                  <div class="row-between">
                    <div class="session-head">
                      <strong>{{ u.nickname || u.username }}</strong>
                      <span class="tag-blogger">已关注</span>
                    </div>
                  </div>
                  <p class="muted small">点击发起私信</p>
                </div>
              </div>
            </li>
            <li v-if="!dmSessions.length && !dmFolloweesWithoutSession.length" class="muted empty-note">
              暂无会话。可关注用户后在此看到博主，或从用户主页点击「发消息」。
            </li>
          </ul>
        </aside>
        <main class="right panel dm-chat-panel">
          <template v-if="currentDmTarget">
            <header class="dm-header">
              <div class="dm-header-avatar" aria-hidden="true">
                <img v-if="partnerAvatarResolved" :src="partnerAvatarResolved" alt="" />
                <span v-else class="dm-header-avatar-fallback">{{ partnerLetter }}</span>
              </div>
              <div class="dm-header-text">
                <h3 class="dm-chat-title">
                  <span class="dm-chat-title-main">
                    与
                    <span>{{ currentDmTarget.nickname || currentDmTarget.username || '对方' }}</span>
                    的私信
                  </span>
                  <span v-if="currentDmTarget.followingPartner" class="tag-blogger tag-blogger--lg">我关注的博主</span>
                </h3>
              </div>
            </header>

            <div ref="dmListRef" class="dm-chat-scroll">
              <ul class="list dm-chat-list">
                <li v-for="m in dmMessages" :key="m.id" class="chat-row" :class="{ mine: m.senderId === meId }">
                  <div v-if="m.senderId !== meId" class="chat-avatar" aria-hidden="true">
                    <img v-if="partnerAvatarResolved" :src="partnerAvatarResolved" alt="" />
                    <span v-else>{{ partnerLetter }}</span>
                  </div>
                  <div class="bubble">{{ m.content }}</div>
                  <div v-if="m.senderId === meId" class="chat-avatar" aria-hidden="true">
                    <img v-if="meAvatarResolved" :src="meAvatarResolved" alt="" />
                    <span v-else>{{ meLetter }}</span>
                  </div>
                </li>
                <li v-if="!dmMessages.length" class="dm-chat-placeholder">
                  <div class="dm-chat-placeholder-inner">
                    <div class="dm-chat-placeholder-avatars" aria-hidden="true">
                      <div class="ph-av ph-av--partner">
                        <img v-if="partnerAvatarResolved" :src="partnerAvatarResolved" alt="" />
                        <span v-else>{{ partnerLetter }}</span>
                      </div>
                      <div class="ph-av ph-av--me">
                        <img v-if="meAvatarResolved" :src="meAvatarResolved" alt="" />
                        <span v-else>{{ meLetter }}</span>
                      </div>
                    </div>
                    <p class="dm-chat-placeholder-title">还没有消息</p>
                    <p class="dm-chat-placeholder-desc">在下方输入第一条私信，开始对话</p>
                  </div>
                </li>
              </ul>
            </div>

            <footer class="dm-chat-footer">
              <p v-if="!currentDmTarget.fromSession" class="muted small dm-chat-rule">
                首次私信：对方回复前，你最多可发送 1 条消息。
              </p>
              <div class="line dm-composer">
                <input v-model="dmInput" class="input" :disabled="sendingDm" placeholder="输入私信内容" @keyup.enter="sendDm" />
                <button class="btn" :disabled="sendingDm" @click="sendDm">{{ sendingDm ? '发送中…' : '发送' }}</button>
              </div>
            </footer>
          </template>
          <div v-else class="dm-empty">
            <div class="dm-empty-card">
              <p class="dm-empty-eyebrow">私信</p>
              <h3 class="dm-empty-title">先在左侧选择一个会话</h3>
              <p class="dm-empty-desc">暂无会话时，可在用户主页点击「发消息」发起聊天。</p>
            </div>
          </div>
        </main>
      </section>

      <section v-if="activeTab === 'group'" class="split">
        <aside class="left panel">
          <h3>我的群聊</h3>
          <div class="line">
            <input v-model="newGroupName" class="input" :disabled="creatingGroup" placeholder="新建群名称" @keyup.enter="createGroup" />
            <button class="btn" :disabled="creatingGroup" @click="createGroup">{{ creatingGroup ? '创建中…' : '创建' }}</button>
          </div>
          <ul class="list session-list">
            <li v-for="g in groups" :key="g.id" class="item clickable" :class="{ active: selectedGroupId === g.id }" @click="selectedGroupId = g.id">
              <div class="row-between">
                <div class="group-list-title">
                  <strong>{{ g.name }}</strong>
                  <span class="muted small">{{ Number(g.memberCount) || 0 }} 人</span>
                </div>
                <span v-if="g.unreadCount" class="pill">{{ g.unreadCount }}</span>
              </div>
              <p class="muted small">{{ g.lastMessage || '暂无消息' }}</p>
            </li>
          </ul>
        </aside>
        <main class="right panel group-chat-panel">
          <div class="group-panel-head">
            <h3>{{ selectedGroup ? selectedGroup.name : '群聊' }}<span v-if="selectedGroup" class="group-count"> · {{ selectedGroupMemberCount }} 人</span></h3>
            <button
              v-if="isGroupOwner"
              type="button"
              class="btn btn-compact"
              :disabled="!selectedGroupId"
              @click="openGroupInvite"
            >
              邀请粉丝入群
            </button>
          </div>
          <p v-if="selectedGroup" class="muted small group-owner-hint">
            <template v-if="isGroupOwner">你是群主，可将关注你的粉丝拉入本群。</template>
            <template v-else>群成员可在此收发消息。</template>
          </p>
          <div v-if="selectedGroup" class="group-members-inline">
            <div class="group-members-inline-main">
              <span class="group-members-inline-label">成员 {{ selectedGroupMemberCount }}</span>
              <div class="group-avatar-stack" :title="`群成员 ${selectedGroupMemberCount} 人`">
                <span
                  v-for="u in groupMembersStack"
                  :key="'stack-' + u.id"
                  class="group-avatar-stack-item"
                  aria-hidden="true"
                >
                  <img v-if="isAvatarImageUrl(u.avatar)" :src="resolveAvatarSrc(u.avatar)" alt="" />
                  <span v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</span>
                </span>
                <span v-if="groupMembersStackExtra > 0" class="group-avatar-stack-more">
                  +{{ groupMembersStackExtra }}
                </span>
              </div>
            </div>
            <button type="button" class="group-members-toggle" @click="openGroupMembersPanel">
              查看成员
            </button>
          </div>
          <ul ref="groupListRef" class="list chat-list">
            <li v-for="m in groupMessages" :key="m.id" class="chat" :class="{ mine: m.senderId === meId }">
              <div class="group-chat-avatar" aria-hidden="true">
                <img
                  v-if="isAvatarImageUrl(m.senderId === meId ? meAvatar : m.senderAvatar)"
                  :src="resolveAvatarSrc(m.senderId === meId ? meAvatar : m.senderAvatar)"
                  alt=""
                />
                <span v-else>{{ avatarFallbackLetter(m.senderId === meId ? meNickname : m.senderNickname, m.senderUsername) }}</span>
              </div>
              <div class="group-chat-main">
                <div class="group-chat-meta">
                  <strong>{{ m.senderId === meId ? '我' : (m.senderNickname || m.senderUsername || `用户${m.senderId}`) }}</strong>
                  <span>{{ dayjs(m.createTime).fromNow() }}</span>
                </div>
                <div class="bubble">{{ m.content }}</div>
              </div>
            </li>
            <li v-if="!groupMessages.length" class="muted">暂无消息</li>
          </ul>
          <div class="line">
            <input v-model="groupInput" class="input" :disabled="sendingGroup" placeholder="输入群消息" @keyup.enter="sendGroupMessage" />
            <button class="btn" :disabled="sendingGroup" @click="sendGroupMessage">{{ sendingGroup ? '发送中…' : '发送' }}</button>
          </div>
        </main>
      </section>
    </template>

    <p v-if="activeTab === 'dm'" class="tips">提示：上方为已有消息会话；下方「尚未私信」为你已关注、可一键开聊的博主。对方未回复前，你最多发送 1 条私信。</p>
    <p v-else-if="activeTab === 'notification'" class="tips">提示：通知按时间展示，可在上方筛选类型。</p>
    <p v-else-if="activeTab === 'group'" class="tips">
      提示：群主可在群聊页邀请自己的粉丝入群；消息实时推送需 WebSocket 连接正常。
    </p>

    <div v-if="groupInviteOpen" class="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="group-invite-title" @click.self="closeGroupInvite">
      <div class="modal-card panel">
        <div class="modal-card-head">
          <h3 id="group-invite-title">邀请粉丝入群</h3>
          <button type="button" class="btn-text" aria-label="关闭" @click="closeGroupInvite">×</button>
        </div>
        <p class="muted small modal-desc">仅展示关注你、且尚未加入本群的粉丝，可多选后确认邀请。</p>
        <p v-if="groupInviteLoading" class="muted">加载中…</p>
        <ul v-else-if="groupInviteCandidates.length" class="invite-candidate-list">
          <li v-for="u in groupInviteCandidates" :key="u.id" class="invite-candidate-row">
            <label class="invite-candidate-label">
              <input
                type="checkbox"
                :checked="groupInviteSelectedIds.includes(Number(u.id))"
                @change="setGroupInviteSelected(u.id, $event.target.checked)"
              />
              <span class="invite-candidate-av" aria-hidden="true">
                <img v-if="isAvatarImageUrl(u.avatar)" :src="resolveAvatarSrc(u.avatar)" alt="" />
                <span v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</span>
              </span>
              <span class="invite-candidate-name">{{ u.nickname || u.username || '用户' }}</span>
            </label>
          </li>
        </ul>
        <p v-else class="muted">暂无可邀请的粉丝（关注你的用户可能已在群内）。</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-secondary" @click="closeGroupInvite">取消</button>
          <button type="button" class="btn" :disabled="groupInviteSubmitting || groupInviteLoading" @click="submitGroupInvite">
            {{ groupInviteSubmitting ? '邀请中…' : '确认邀请' }}
          </button>
        </div>
      </div>
    </div>

    <div
      v-if="groupMembersPanelOpen"
      class="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="group-members-title"
      @click.self="closeGroupMembersPanel"
    >
      <div class="modal-card panel group-members-modal">
        <div class="modal-card-head">
          <h3 id="group-members-title">群成员（{{ selectedGroupMemberCount }}）</h3>
          <button type="button" class="btn-text" aria-label="关闭" @click="closeGroupMembersPanel">×</button>
        </div>
        <div class="group-members-search-wrap">
          <input
            v-model.trim="groupMemberKeyword"
            class="input group-members-search"
            placeholder="搜索昵称 / 用户名 / ID"
          />
        </div>
        <ul v-if="filteredGroupMembers.length" class="group-members-full-list">
          <li v-for="u in filteredGroupMembers" :key="'member-full-' + u.id" class="group-members-full-item">
            <div class="group-members-full-left">
              <span class="group-member-av group-member-av-lg" aria-hidden="true">
                <img v-if="isAvatarImageUrl(u.avatar)" :src="resolveAvatarSrc(u.avatar)" alt="" />
                <span v-else>{{ avatarFallbackLetter(u.nickname, u.username) }}</span>
              </span>
              <div class="group-members-user-meta">
                <strong>{{ u.nickname || u.username || `用户${u.id}` }}</strong>
                <span>@{{ u.username || `user_${u.id}` }}</span>
              </div>
            </div>
            <div class="group-members-actions">
              <button type="button" class="btn-outline btn-sm" @click="openMemberDetail(u)">详情</button>
              <button
                v-if="Number(u.id) !== Number(meId)"
                type="button"
                class="btn-outline btn-sm"
                @click="dmMember(u)"
              >
                发消息
              </button>
              <button
                v-if="Number(u.id) !== Number(meId)"
                type="button"
                class="btn btn-sm"
                :disabled="memberActionLoadingMap[Number(u.id)]"
                @click="toggleFollowMember(u)"
              >
                {{
                  memberActionLoadingMap[Number(u.id)]
                    ? '处理中…'
                    : isFollowingUserId(u.id)
                      ? '已关注'
                      : '加好友'
                }}
              </button>
            </div>
          </li>
        </ul>
        <p v-else class="muted">没有匹配的群成员。</p>
      </div>
    </div>

    <div
      v-if="memberDetailOpen"
      class="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="member-detail-title"
      @click.self="closeMemberDetail"
    >
      <div class="modal-card panel member-detail-modal">
        <div class="modal-card-head">
          <h3 id="member-detail-title">成员详情</h3>
          <button type="button" class="btn-text" aria-label="关闭" @click="closeMemberDetail">×</button>
        </div>
        <p v-if="memberDetailLoading" class="muted">加载中…</p>
        <template v-else-if="memberDetailProfile?.user">
          <div class="member-detail-main">
            <span class="group-member-av member-detail-av" aria-hidden="true">
              <img v-if="isAvatarImageUrl(memberDetailProfile.user.avatar)" :src="resolveAvatarSrc(memberDetailProfile.user.avatar)" alt="" />
              <span v-else>{{ avatarFallbackLetter(memberDetailProfile.user.nickname, memberDetailProfile.user.username) }}</span>
            </span>
            <div class="member-detail-text">
              <h4>{{ memberDetailProfile.user.nickname || memberDetailProfile.user.username || `用户${memberDetailProfile.user.id}` }}</h4>
              <p>@{{ memberDetailProfile.user.username || `user_${memberDetailProfile.user.id}` }}</p>
            </div>
          </div>
          <div class="member-detail-stats">
            <span>{{ memberDetailProfile.stats?.posts ?? 0 }} 帖子</span>
            <span>{{ memberDetailProfile.stats?.following ?? 0 }} 关注</span>
            <span>{{ memberDetailProfile.stats?.followers ?? 0 }} 粉丝</span>
            <span>{{ memberDetailProfile.stats?.friends ?? 0 }} 好友</span>
          </div>
          <div v-if="!isMemberDetailSelf" class="member-detail-actions">
            <button type="button" class="btn-outline btn-sm" @click="dmMember(memberDetailProfile.user)">发消息</button>
            <button
              type="button"
              class="btn btn-sm"
              :disabled="memberActionLoadingMap[Number(memberDetailProfile.user.id)]"
              @click="toggleFollowMember(memberDetailProfile.user)"
            >
              {{
                memberActionLoadingMap[Number(memberDetailProfile.user.id)]
                  ? '处理中…'
                  : isFollowingUserId(memberDetailProfile.user.id)
                    ? '已关注'
                    : '加好友'
              }}
            </button>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.msg-page { max-width: 1180px; margin: 0 auto; padding: 0 1.25rem 4rem; }
.head { display:flex; justify-content:space-between; align-items:center; gap:1rem; margin-bottom:1rem; }
.head h1 { margin:0; font-size:1.8rem; }
.badges { display:flex; gap:.6rem; color:var(--muted); font-size:.85rem; flex-wrap: wrap; }
.badge-chip {
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: var(--surface, #fff);
  border-radius: 999px;
  padding: 0.25rem 0.65rem;
  font: inherit;
  font-size: 0.85rem;
  color: var(--muted);
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, color 0.15s;
}
.badge-chip:hover {
  color: var(--text);
  border-color: rgba(194, 8, 6, 0.25);
  background: rgba(194, 8, 6, 0.04);
}
.badge-chip.is-active {
  color: var(--accent);
  border-color: rgba(194, 8, 6, 0.35);
  background: rgba(194, 8, 6, 0.08);
  font-weight: 600;
}
.tabs { display:flex; gap:.5rem; margin-bottom:1rem; }
.tab { border:1px solid rgba(0,0,0,.08); background:#fff; border-radius:999px; padding:.45rem .95rem; cursor:pointer; }
.tab.active { border-color: rgba(194,8,6,.35); color:var(--accent); background:rgba(194,8,6,.06); }

/* Notifications */
.notification-panel {
  padding: 1.5rem;
}
.notify-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
  flex-wrap: wrap;
  gap: 1rem;
}
.notify-filters {
  display: flex;
  gap: 0.5rem;
  overflow-x: auto;
  padding-bottom: 4px;
}
.filter-btn {
  background: var(--surface-hover);
  border: 1px solid transparent;
  padding: 0.4rem 1rem;
  border-radius: 20px;
  font-size: 0.9rem;
  color: var(--muted);
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;
}
.filter-btn:hover {
  background: rgba(0, 0, 0, 0.05);
  color: var(--text);
}
.filter-btn.active {
  background: var(--accent);
  color: #fff;
  font-weight: 600;
}
.btn-outline {
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text);
  padding: 0.4rem 0.8rem;
  border-radius: 6px;
  font-size: 0.85rem;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-outline:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.notify-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
}
.notify-item {
  display: flex;
  gap: 1rem;
  padding: 1.25rem 0;
  border-bottom: 1px solid var(--border);
  position: relative;
  transition: background 0.2s;
  cursor: pointer;
}
.notify-item:focus-visible {
  outline: 2px solid rgba(194, 8, 6, 0.45);
  outline-offset: 2px;
}
.notify-item:last-child {
  border-bottom: none;
}
.notify-item.is-unread {
  background: rgba(194, 8, 6, 0.02);
}
.notify-item:hover {
  background: var(--surface-hover);
}

.notify-icon-wrap {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #fff;
}
.icon-like { background: #e91e63; }
.icon-comment { background: #00bcd4; }
.icon-follow { background: #4caf50; }
.icon-favorite { background: #7e57c2; }
.icon-system { background: #ff9800; }

.notify-content-wrap {
  flex: 1;
  min-width: 0;
}
.notify-title-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 0.25rem;
}
.notify-title {
  margin: 0;
  font-size: 1rem;
  color: var(--text);
  font-weight: 600;
}
.notify-time {
  font-size: 0.8rem;
  color: var(--muted);
}
.notify-content {
  margin: 0 0 0.5rem;
  font-size: 0.95rem;
  color: var(--text);
  line-height: 1.5;
}
.notify-link {
  font-size: 0.85rem;
  color: var(--accent);
  text-decoration: none;
  font-weight: 500;
}
.notify-link:hover {
  text-decoration: underline;
}
.unread-dot {
  width: 8px;
  height: 8px;
  background: var(--accent);
  border-radius: 50%;
  position: absolute;
  top: 1.5rem;
  right: 1rem;
  pointer-events: none;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 4rem 0;
  color: var(--muted);
}
.empty-icon {
  margin-bottom: 1rem;
  opacity: 0.3;
}

.panel { background:var(--surface); border:1px solid rgba(0,0,0,.06); border-radius:16px; padding:1rem; }
.state { text-align:center; padding:2rem; }
.err { color:#c62828; }
.muted { color:var(--muted); }
.small { font-size:.8rem; }
.split { display:grid; grid-template-columns: 330px 1fr; gap:1rem; align-items: stretch; }
.split > .right.dm-chat-panel { min-height: 0; }
.left h3, .right h3 { margin:0 0 .75rem; font-family:'DM Sans',sans-serif; font-weight:600; font-size:1.05rem; }
.line { display:flex; gap:.5rem; align-items:center; margin-bottom:.6rem; }
.input { flex:1; border:1px solid rgba(0,0,0,.1); border-radius:10px; padding:.55rem .75rem; font:inherit; }
.input:focus { outline:none; border-color: var(--accent); box-shadow:0 0 0 2px rgba(194,8,6,.1); }
.btn { border:none; border-radius:10px; background:var(--accent); color:#fff; font:inherit; padding:.55rem .9rem; cursor:pointer; }
.btn:hover { background:#a00605; }
.btn:disabled { opacity: 0.55; cursor: not-allowed; }
.btn-compact { padding: .4rem .75rem; font-size: .85rem; }
.btn-secondary { background: #fff; color: var(--text); border: 1px solid rgba(0,0,0,.12); }
.btn-secondary:hover { background: #f7f7f8; }
.btn-text { border: none; background: transparent; font-size: 1.35rem; line-height: 1; color: var(--muted); cursor: pointer; padding: 0 .25rem; }
.btn-text:hover { color: var(--text); }
.group-panel-head { display: flex; align-items: center; justify-content: space-between; gap: .75rem; margin-bottom: .35rem; flex-wrap: wrap; }
.group-panel-head h3 { margin: 0; }
.group-count { font-size: .85rem; font-weight: 500; color: var(--muted); }
.group-owner-hint { margin: 0 0 .65rem; }
.group-chat-panel { min-height: 420px; display: flex; flex-direction: column; }
.group-chat-panel .chat-list { flex: 1; min-height: 200px; }
.group-list-title { display: flex; align-items: baseline; gap: .4rem; }
.group-members-inline {
  margin-bottom: .45rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: .6rem;
  padding: .3rem 0 .45rem;
}
.group-members-inline-main { display: flex; align-items: center; gap: .55rem; min-width: 0; }
.group-members-inline-label { font-size: .78rem; color: var(--muted); }
.group-avatar-stack { display: flex; align-items: center; justify-content: flex-end; min-width: 92px; }
.group-avatar-stack-item {
  width: 24px; height: 24px; border-radius: 50%;
  overflow: hidden; margin-left: -7px;
  border: 2px solid #fff; background: rgba(194,8,6,.09);
  display: flex; align-items: center; justify-content: center;
  font-size: .58rem; font-weight: 700; color: var(--accent);
  box-shadow: 0 1px 6px rgba(0,0,0,.08);
}
.group-avatar-stack-item:first-child { margin-left: 0; }
.group-avatar-stack-item img { width: 100%; height: 100%; object-fit: cover; display: block; }
.group-avatar-stack-more {
  margin-left: .28rem;
  font-size: .7rem;
  color: var(--muted);
  font-weight: 600;
  border: 1px dashed rgba(0,0,0,.2);
  border-radius: 999px;
  padding: .04rem .32rem;
  background: rgba(255,255,255,.82);
}
.group-members-toggle {
  border: 1px solid rgba(0,0,0,.12);
  background: #fff;
  color: var(--muted);
  border-radius: 999px;
  padding: .2rem .62rem;
  font: inherit;
  font-size: .76rem;
  cursor: pointer;
}
.group-members-toggle:hover { color: var(--text); border-color: rgba(194,8,6,.25); }
.group-member-av { width: 26px; height: 26px; border-radius: 50%; overflow: hidden; background: rgba(194,8,6,.1); display: flex; align-items: center; justify-content: center; font-size: .62rem; font-weight: 700; color: var(--accent); }
.group-member-av img { width: 100%; height: 100%; object-fit: cover; display: block; }
.group-member-av-lg { width: 36px; height: 36px; font-size: .74rem; }
.group-members-modal { max-width: 760px; }
.group-members-search-wrap { margin-bottom: .7rem; }
.group-members-search { margin-bottom: 0; }
.group-members-full-list {
  list-style: none;
  margin: 0;
  padding: 0;
  overflow: auto;
  max-height: min(58vh, 460px);
  border: 1px solid rgba(0,0,0,.06);
  border-radius: 12px;
}
.group-members-full-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: .75rem;
  padding: .55rem .65rem;
  border-bottom: 1px solid rgba(0,0,0,.05);
}
.group-members-full-item:last-child { border-bottom: none; }
.group-members-full-left { display: flex; align-items: center; gap: .55rem; min-width: 0; }
.group-members-user-meta { display: flex; flex-direction: column; min-width: 0; }
.group-members-user-meta strong {
  font-size: .9rem;
  color: var(--text);
  max-width: 220px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.group-members-user-meta span { font-size: .75rem; color: var(--muted); }
.group-members-actions { display: flex; align-items: center; gap: .45rem; flex-wrap: wrap; justify-content: flex-end; }
.btn-sm { padding: .35rem .62rem; font-size: .78rem; }
.btn-outline.btn-sm { border-radius: 8px; }
.member-detail-modal { max-width: 520px; }
.member-detail-main { display: flex; align-items: center; gap: .7rem; margin-bottom: .7rem; }
.member-detail-av { width: 52px; height: 52px; font-size: .95rem; }
.member-detail-text h4 { margin: 0; font-size: 1.05rem; color: var(--text); }
.member-detail-text p { margin: .22rem 0 0; color: var(--muted); font-size: .82rem; }
.member-detail-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: .45rem .6rem;
  margin: 0 0 .85rem;
}
.member-detail-stats span {
  border: 1px solid rgba(0,0,0,.08);
  border-radius: 10px;
  padding: .42rem .55rem;
  font-size: .82rem;
  color: var(--text);
  background: rgba(0,0,0,.015);
}
.member-detail-actions { display: flex; justify-content: flex-end; gap: .45rem; }
.modal-backdrop { position: fixed; inset: 0; z-index: 80; background: rgba(0,0,0,.4); display: flex; align-items: center; justify-content: center; padding: 1rem; }
.modal-card { max-width: 420px; width: 100%; max-height: min(85vh, 560px); display: flex; flex-direction: column; padding: 1.1rem 1.15rem 1rem; }
.modal-card-head { display: flex; align-items: flex-start; justify-content: space-between; gap: .5rem; margin-bottom: .35rem; }
.modal-card-head h3 { margin: 0; font-size: 1.05rem; font-family: 'DM Sans', sans-serif; font-weight: 600; }
.modal-desc { margin: 0 0 .75rem; }
.invite-candidate-list { list-style: none; margin: 0 0 1rem; padding: 0; overflow: auto; max-height: min(42vh, 320px); border: 1px solid rgba(0,0,0,.06); border-radius: 12px; }
.invite-candidate-row { border-bottom: 1px solid rgba(0,0,0,.05); }
.invite-candidate-row:last-child { border-bottom: none; }
.invite-candidate-label { display: flex; align-items: center; gap: .65rem; padding: .55rem .65rem; cursor: pointer; font: inherit; }
.invite-candidate-label:hover { background: rgba(194,8,6,.04); }
.invite-candidate-av { width: 36px; height: 36px; border-radius: 50%; overflow: hidden; flex-shrink: 0; background: rgba(194,8,6,.1); display: flex; align-items: center; justify-content: center; font-size: .72rem; font-weight: 700; color: var(--accent); }
.invite-candidate-av img { width: 100%; height: 100%; object-fit: cover; display: block; }
.invite-candidate-name { font-weight: 500; color: var(--text); }
.modal-actions { display: flex; justify-content: flex-end; gap: .5rem; margin-top: auto; padding-top: .5rem; }
.list { list-style:none; margin:0; padding:0; }
.item { padding:.65rem .75rem; border-bottom:1px solid rgba(0,0,0,.05); }
.item:last-child { border-bottom:none; }
.clickable { cursor:pointer; }
.item.active { background: rgba(194,8,6,.06); border-radius:10px; }
.row-between { display:flex; justify-content:space-between; gap:.5rem; align-items:flex-start; }
.session-head { display:flex; flex-wrap:wrap; align-items:center; gap:.35rem .5rem; min-width:0; }
.tag-blogger { flex-shrink:0; font-size:.68rem; font-weight:600; color:var(--accent); border:1px solid rgba(194,8,6,.35); border-radius:999px; padding:.08rem .45rem; background:rgba(194,8,6,.06); }
.tag-blogger--lg { font-size:.72rem; padding:.12rem .5rem; }
.dm-chat-panel { display:flex; flex-direction:column; min-height:520px; padding:0; overflow:hidden; }
.dm-header { display:flex; align-items:center; gap:.75rem; padding:1rem 1rem .85rem; border-bottom:1px solid rgba(0,0,0,.06); flex-shrink:0; }
.dm-header-avatar { width:48px; height:48px; border-radius:50%; overflow:hidden; flex-shrink:0; background:rgba(194,8,6,.1); display:flex; align-items:center; justify-content:center; font-weight:700; font-size:1.05rem; color:var(--accent); }
.dm-header-avatar-fallback { line-height:1; }
.dm-header-text { flex:1; min-width:0; }
.dm-chat-title { display:flex; flex-wrap:wrap; align-items:center; gap:.5rem .65rem; margin:0; font-family:'DM Sans',sans-serif; font-weight:600; font-size:1.05rem; }
.dm-chat-title-main { min-width:0; }
.dm-chat-scroll { flex:1; min-height:260px; overflow:auto; padding:1rem 1rem 1.5rem; background:linear-gradient(180deg, rgba(0,0,0,.025) 0%, transparent 56px); }
.dm-chat-list { margin:0; padding:0; list-style:none; }
.chat-row { display:flex; align-items:flex-end; gap:.5rem; margin:.6rem 0; max-width:100%; }
.chat-row.mine { flex-direction:row-reverse; }
.chat-avatar { width:34px; height:34px; border-radius:50%; overflow:hidden; flex-shrink:0; background:rgba(194,8,6,.1); display:flex; align-items:center; justify-content:center; font-size:.7rem; font-weight:700; color:var(--accent); }
.dm-header-avatar img,
.chat-avatar img,
.session-av img,
.ph-av img { width:100%; height:100%; object-fit:cover; display:block; }
.bubble { max-width:min(72%, 420px); background:#f5f5f7; border-radius:12px; padding:.55rem .75rem; line-height:1.45; word-break:break-word; }
.chat-row.mine .bubble { background:rgba(194,8,6,.12); }
.dm-chat-placeholder { list-style:none; margin:0; padding:1.25rem .5rem 2rem; display:block; }
.dm-chat-placeholder-inner { max-width:20rem; margin:0 auto; text-align:center; padding:1.75rem 1.25rem 2rem; border-radius:16px; border:1px dashed rgba(0,0,0,.1); background:rgba(255,255,255,.85); box-shadow:0 8px 28px rgba(0,0,0,.04); }
.dm-chat-placeholder-avatars { display:flex; justify-content:center; align-items:center; margin-bottom:1rem; }
.ph-av { width:46px; height:46px; border-radius:50%; overflow:hidden; border:2px solid #fff; box-shadow:0 2px 14px rgba(0,0,0,.08); display:flex; align-items:center; justify-content:center; font-weight:700; font-size:.88rem; color:var(--accent); background:rgba(194,8,6,.1); }
.ph-av--me { margin-left:-14px; }
.dm-chat-placeholder-title { margin:0 0 .4rem; font-weight:600; color:var(--text); font-size:1rem; }
.dm-chat-placeholder-desc { margin:0; font-size:.86rem; color:var(--muted); line-height:1.5; }
.dm-chat-footer { flex-shrink:0; padding:1rem 1rem 1.35rem; border-top:1px solid rgba(0,0,0,.06); background:var(--surface); margin-top:auto; }
.dm-chat-rule { margin:0 0 .75rem; }
.dm-composer { margin-bottom:0; }
.session-item-inner { display:flex; gap:.65rem; align-items:flex-start; }
.session-av { width:40px; height:40px; border-radius:50%; overflow:hidden; flex-shrink:0; background:rgba(194,8,6,.1); display:flex; align-items:center; justify-content:center; font-size:.8rem; font-weight:700; color:var(--accent); }
.session-item-body { flex:1; min-width:0; }
.pill { font-size:.75rem; color:#fff; background:var(--accent); border-radius:999px; padding:.1rem .45rem; }
/* 群聊右栏消息列表 */
.chat-list { max-height:460px; overflow:auto; padding:.25rem 0; }
.chat { display:flex; margin:.5rem 0; align-items: flex-start; gap: .5rem; }
.chat.mine { flex-direction: row-reverse; }
.chat.mine .bubble { background:rgba(194,8,6,.12); }
.group-chat-avatar { width: 32px; height: 32px; border-radius: 50%; overflow: hidden; flex-shrink: 0; background: rgba(194,8,6,.1); display: flex; align-items: center; justify-content: center; font-size: .65rem; font-weight: 700; color: var(--accent); }
.group-chat-avatar img { width: 100%; height: 100%; object-fit: cover; display: block; }
.group-chat-main { max-width: min(78%, 520px); display: flex; flex-direction: column; gap: .2rem; }
.group-chat-meta { display: flex; align-items: center; gap: .45rem; font-size: .74rem; color: var(--muted); }
.group-chat-meta strong { color: var(--text); font-size: .8rem; }
.tips { margin-top:.8rem; font-size:.85rem; color:var(--muted); }
.tips a { color:var(--accent); }
.empty-note { padding: .8rem .2rem; text-align: center; }
.session-divider { padding: .5rem .75rem 0; border-bottom: none; cursor: default; }
.session-divider-text { display: block; font-size: .72rem; font-weight: 600; color: var(--muted); letter-spacing: .02em; }
.item-followee.active { background: rgba(194,8,6,.06); border-radius: 10px; }
.dm-empty {
  min-height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
}
.dm-empty-card {
  width: min(92%, 460px);
  text-align: center;
  border: 1px solid rgba(0,0,0,.08);
  border-radius: 16px;
  padding: 1.15rem 1.2rem 1.25rem;
  background: linear-gradient(180deg, rgba(194,8,6,.035), rgba(255,255,255,.96));
}
.dm-empty-eyebrow {
  margin: 0 0 .45rem;
  font-size: .75rem;
  color: var(--muted);
  letter-spacing: .04em;
}
.dm-empty-title {
  margin: 0 0 .5rem;
  font-family:'DM Sans',sans-serif;
  font-weight: 600;
  font-size: 1.06rem;
  color: var(--text);
}
.dm-empty-desc {
  margin: 0;
  font-size: .9rem;
  color: var(--muted);
  line-height: 1.6;
}
@media (max-width: 900px) {
  .split { grid-template-columns: 1fr; }
  .head { flex-wrap: wrap; }
}
</style>
