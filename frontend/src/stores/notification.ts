import { defineStore } from 'pinia'
import { getUnreadCount } from '@/api/notification'

/**
 * 通知未读数（全局共享）
 * 顶栏铃铛红点与个人中心「全部已读/单条已读」实时同步
 */
export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadCount: 0,
  }),
  actions: {
    async refresh() {
      const res = await getUnreadCount()
      this.unreadCount = res.data
    },
    async refreshSilently() {
      try {
        await this.refresh()
      } catch {
        // 静默失败，不打断页面
      }
    },
    decrease(n = 1) {
      this.unreadCount = Math.max(0, this.unreadCount - n)
    },
    clearAll() {
      this.unreadCount = 0
    },
  },
})
