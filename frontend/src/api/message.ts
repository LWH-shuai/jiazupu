import { del, get, post } from './request'
import type { PageResult } from './family'

export interface MessageVO {
  id: string
  userId: string
  nickname: string | null
  avatarUrl: string | null
  content: string
  createdAt: string
  mine: boolean | null
}

export const getMessages = (familyId: string, pageNo = 1, pageSize = 20) =>
  get<PageResult<MessageVO>>(`/v1/families/${familyId}/messages`, { pageNo, pageSize })

export const addMessage = (familyId: string, content: string) =>
  post<MessageVO>(`/v1/families/${familyId}/messages`, { content })

export const deleteMessage = (familyId: string, messageId: string) =>
  del<void>(`/v1/families/${familyId}/messages/${messageId}`)
