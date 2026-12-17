import { defineStore } from 'pinia'
import { getMe, type LoginResult, type UserInfo } from '@/api/auth'

const TOKEN_KEY = 'fh_token'
const USER_KEY = 'fh_user'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: (() => {
      try {
        const u = JSON.parse(localStorage.getItem(USER_KEY) || 'null') as UserInfo | null
        // 兼容旧缓存：主键已从自增数字升级为雪花字符串 id，统一归一化
        return u && u.id != null ? { ...u, id: String(u.id) } : u
      } catch {
        return null
      }
    })(),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
  },

  actions: {
    setLogin(result: LoginResult) {
      this.token = result.token
      this.user = {
        id: result.userId,
        phone: result.phone,
        nickname: result.nickname,
        avatarUrl: result.avatarUrl,
        gender: 0,
      }
      localStorage.setItem(TOKEN_KEY, result.token)
      localStorage.setItem(USER_KEY, JSON.stringify(this.user))
    },

    clear() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    },

    async fetchMe() {
      const res = await getMe()
      this.user = res.data
      localStorage.setItem(USER_KEY, JSON.stringify(this.user))
    },
  },
})
