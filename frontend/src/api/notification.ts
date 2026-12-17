import { get, put } from './request'
import type { PageResult } from './family'

export interface NotificationVO {
  id: string
  /** 关联家族ID（系统级通知为 null） */
  familyId: string | null
  type: string
  title: string | null
  content: string | null
  targetType: string | null
  targetId: string | null
  isRead: number
  createdAt: string
}

export const getMyNotifications = (pageNo = 1, pageSize = 20, familyId?: string | null) =>
  get<PageResult<NotificationVO>>('/v1/me/notifications', {
    pageNo,
    pageSize,
    familyId: familyId || undefined
  })

export const getUnreadCount = (familyId?: string | null) =>
  get<number>('/v1/me/notifications/unread-count', { familyId: familyId || undefined })

export const markNotificationRead = (notificationId: string) =>
  put<void>(`/v1/me/notifications/${notificationId}/read`)

export const markAllNotificationsRead = () => put<void>('/v1/me/notifications/read-all')
