import { defineStore } from 'pinia'
import { getCurrentUser } from '@/api/auth'

const TOKEN_KEY = 'seckill.auth.token'
const USER_KEY = 'seckill.auth.user'

function loadUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: loadUser(),
    checking: false,
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.role === 'ADMIN',
  },
  actions: {
    setSession(session) {
      this.token = session.token
      this.user = session.user
      localStorage.setItem(TOKEN_KEY, session.token)
      localStorage.setItem(USER_KEY, JSON.stringify(session.user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    },
    async refreshUser() {
      if (!this.token || this.checking) return
      this.checking = true
      try {
        this.user = await getCurrentUser()
        localStorage.setItem(USER_KEY, JSON.stringify(this.user))
      } catch {
        this.logout()
      } finally {
        this.checking = false
      }
    },
  },
})

