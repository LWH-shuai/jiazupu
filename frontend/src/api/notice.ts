import { del, get, post, put } from './request'
import type { PageResult } from './family'

export interface NoticeVO {
  id: string
  title: string
  content: string | null
  isTop: number
  publisherName: string | null
  createdAt: string
}

export const getNotices = (familyId: string, pageNo = 1, pageSize = 10) =>
  get<PageResult<NoticeVO>>(`/v1/families/${familyId}/notices`, { pageNo, pageSize })

export const createNotice = (familyId: string, data: { title: string; content?: string; isTop?: number }) =>
  post<NoticeVO>(`/v1/families/${familyId}/notices`, data)

export const updateNotice = (familyId: string, noticeId: string, data: object) =>
  put<void>(`/v1/families/${familyId}/notices/${noticeId}`, data)

export const deleteNotice = (familyId: string, noticeId: string) =>
  del<void>(`/v1/families/${familyId}/notices/${noticeId}`)
