import { get, post, put } from './request'

export interface FamilyHistoryVO {
  id: string
  familyId: string
  title: string
  content: string
  version: number
  updatedByName: string | null
  updatedAt: string
}

export const getFamilyHistory = (familyId: string) => get<FamilyHistoryVO>(`/v1/families/${familyId}/history`)

/** 家族管理员直接编辑（立即生效） */
export const updateFamilyHistoryDirect = (familyId: string, data: { title: string; content: string }) =>
  put<FamilyHistoryVO>(`/v1/families/${familyId}/history`, data)

/** 成员提交编辑提案（审核通过后生效） */
export const submitFamilyHistoryEdit = (familyId: string, data: { title: string; content: string }) =>
  post<void>(`/v1/families/${familyId}/history/edits`, data)

/** AI 优化家族史（仅家族管理员；返回优化后文本，不落库） */
export const polishFamilyHistory = (familyId: string, data: { title: string; content: string }) =>
  post<string>(`/v1/families/${familyId}/history/ai-polish`, data)
