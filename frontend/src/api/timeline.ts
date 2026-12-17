import { del, get, post, put } from './request'
import type { PageResult } from './family'

export interface TimelineEventVO {
  id: string
  householdId: string | null
  householdName: string | null
  title: string
  content: string | null
  eventDateDesc: string | null
  endDateDesc: string | null
  sortYear: number | null
  category: string | null
  tags: string | null
  coverUrl: string | null
  coverKey: string | null
  status: string
  submitterName: string | null
  reviewComment: string | null
  createdAt: string
}

export interface TimelineEventSaveData {
  householdId?: string | null
  title: string
  content?: string
  eventDateDesc?: string
  endDateDesc?: string
  sortYear?: number | null
  category?: string
  tags?: string
  coverKey?: string | null
}

export const getTimeline = (familyId: string, params?: {
  householdId?: string | null
  year?: number | null
  pageNo?: number
  pageSize?: number
}) => get<PageResult<TimelineEventVO>>(`/v1/families/${familyId}/timeline`, params)

/** 年份锚点导航：已通过事件的年份去重列表（降序） */
export const getTimelineYears = (familyId: string) =>
  get<number[]>(`/v1/families/${familyId}/timeline/years`)

export const getTimelinePending = (familyId: string, pageNo = 1, pageSize = 20, status = 'PENDING') =>
  get<PageResult<TimelineEventVO>>(`/v1/families/${familyId}/timeline/pending`, { pageNo, pageSize, status })

export const submitTimelineEvent = (familyId: string, data: TimelineEventSaveData) =>
  post<TimelineEventVO>(`/v1/families/${familyId}/timeline`, data)

export const reviewTimelineEvent = (familyId: string, eventId: string, action: string, comment?: string) =>
  post<void>(`/v1/families/${familyId}/timeline/${eventId}/review`, { action, comment })

export const updateTimelineEvent = (familyId: string, eventId: string, data: TimelineEventSaveData) =>
  put<TimelineEventVO | null>(`/v1/families/${familyId}/timeline/${eventId}`, data)

export const deleteTimelineEvent = (familyId: string, eventId: string) =>
  del<void>(`/v1/families/${familyId}/timeline/${eventId}`)
