import { del, get, post, put } from './request'
import type { PageResult } from './family'

export interface MuseumMediaVO {
  id: string
  accessUrl: string
  /** 选集标题（空则前端用藏品标题+序号兜底） */
  title: string | null
  fileType: string
  fileSize: string | null
}

export interface MuseumItemVO {
  id: string
  householdId: string | null
  householdName: string | null
  type: string
  title: string
  description: string | null
  sortYear: number | null
  tags: string | null
  status: string
  submitterName: string | null
  viewCount: number
  reviewComment: string | null
  createdAt: string
  coverUrl: string | null
  media: MuseumMediaVO[]
}

export const getMuseumItems = (familyId: string, params?: {
  type?: string
  householdId?: string | null
  year?: number | null
  pageNo?: number
  pageSize?: number
}) => get<PageResult<MuseumItemVO>>(`/v1/families/${familyId}/museum`, params)

export const getMuseumPending = (familyId: string, pageNo = 1, pageSize = 20, status = 'PENDING') =>
  get<PageResult<MuseumItemVO>>(`/v1/families/${familyId}/museum/pending`, { pageNo, pageSize, status })

export const getMuseumItemDetail = (familyId: string, itemId: string) =>
  get<MuseumItemVO>(`/v1/families/${familyId}/museum-items/${itemId}`)

export const submitMuseumItem = (
  familyId: string,
  data: {
    householdId?: string | null
    type: string
    title: string
    description?: string
    sortYear?: number | null
    tags?: string
    /** 媒体文件列表（每项可带选集标题） */
    media: { storageKey: string; title?: string }[]
    coverKey?: string | null
  }
) => post<MuseumItemVO>(`/v1/families/${familyId}/museum`, data)

export const reviewMuseumItem = (familyId: string, itemId: string, action: string, comment?: string) =>
  post<void>(`/v1/families/${familyId}/museum-items/${itemId}/review`, { action, comment })

export const deleteMuseumItem = (familyId: string, itemId: string) =>
  del<void>(`/v1/families/${familyId}/museum-items/${itemId}`)
