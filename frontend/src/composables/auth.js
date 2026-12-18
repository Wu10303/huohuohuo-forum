import { ref, computed } from 'vue'

const TOKEN_KEY = 'huoh_token'
const USER_KEY = 'huoh_user'

const token = ref(localStorage.getItem(TOKEN_KEY) || '')

function parseStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

const user = ref(parseStoredUser())
let listenersBound = false

function emitAuthChanged() {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('auth:changed'))
  }
}

function syncFromStorage() {
  token.value = localStorage.getItem(TOKEN_KEY) || ''
  user.value = parseStoredUser()
}

function bindGlobalListeners() {
  if (listenersBound || typeof window === 'undefined') return
  listenersBound = true
  window.addEventListener('storage', (e) => {
    if (e.key === TOKEN_KEY || e.key === USER_KEY) {
      syncFromStorage()
    }
  })
  window.addEventListener('auth:changed', () => {
    syncFromStorage()
  })
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  syncFromStorage()
  emitAuthChanged()
}

export async function refreshCurrentUser(http) {
  if (!token.value) return
  try {
    const { data } = await http.get('/user/me')
    if (data.code === 200 && data.data) {
      localStorage.setItem(USER_KEY, JSON.stringify(data.data))
      syncFromStorage()
      emitAuthChanged()
    }
  } catch (e) {
    // ignore
  }
}

export function useAuth() {
  bindGlobalListeners()
  const isLoggedIn = computed(() => Boolean(token.value))

  function setSession(t, u) {
    if (t) localStorage.setItem(TOKEN_KEY, t)
    else localStorage.removeItem(TOKEN_KEY)
    if (u) localStorage.setItem(USER_KEY, JSON.stringify(u))
    else localStorage.removeItem(USER_KEY)
    syncFromStorage()
    emitAuthChanged()
  }

  function logout() {
    clearSession()
  }

  return { token, user, isLoggedIn, setSession, logout, refreshCurrentUser }
}
