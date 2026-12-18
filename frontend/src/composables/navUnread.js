import { ref } from 'vue'
import { http } from '../api/http'

/** 顶栏「消息」红点：与消息中心 summary 一致（通知 + 私信 + 群） */
export const navTotalUnread = ref(0)

function toNonNegInt(v) {
  const n = Math.floor(Number(v))
  return Number.isFinite(n) && n > 0 ? n : 0
}

export function applyMessageSummaryToNavUnread(data) {
  if (!data || typeof data !== 'object') {
    navTotalUnread.value = 0
    return
  }
  navTotalUnread.value = toNonNegInt(data.notificationUnread) + toNonNegInt(data.dmUnread) + toNonNegInt(data.groupUnread)
}

export async function refreshNavUnread() {
  try {
    const { data } = await http.get('/message/summary')
    if (data.code === 200) {
      applyMessageSummaryToNavUnread(data.data)
    }
  } catch {
    // ignore
  }
}
