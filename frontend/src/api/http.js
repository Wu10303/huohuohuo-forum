import axios from 'axios'
import { clearSession } from '../composables/auth'
import { API_BASE_URL } from '../config/runtime'

const TOKEN_KEY = 'huoh_token'

export const http = axios.create({
  baseURL: API_BASE_URL,
  timeout: 20000,
})

http.interceptors.request.use((config) => {
  const t = localStorage.getItem(TOKEN_KEY)
  if (t) {
    config.headers.Authorization = `Bearer ${t}`
  }
  return config
})

http.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      clearSession()
      const path = window.location.pathname
      if (!path.startsWith('/login') && !path.startsWith('/register')) {
        const q = path !== '/' ? `?redirect=${encodeURIComponent(path + window.location.search)}` : ''
        window.location.assign(`/login${q}`)
      }
    }
    return Promise.reject(err)
  },
)
