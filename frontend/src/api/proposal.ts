import { get, post } from './request'
import type { PageResult } from './family'

export interface ProposalVO {
  id: string
  targetType: string
  targetId: string
  targetTitle: string | null
  action: string
  userId: string
  userNickname: string | null
  status: string
  reviewComment: string | null
  createdAt: string
  /** 提案修改后的完整字段快照（JSON 文本，仅 UPDATE 提案有值） */
  proposedData: string | null
  /** 目标内容当前线上快照（JSON 文本，用于审核对比；目标已删除则为空对象） */
  currentData: string | null
}

export const getProposals = (familyId: string, status?: string, pageNo = 1, pageSize = 20) =>
  get<PageResult<ProposalVO>>(`/v1/families/${familyId}/proposals`, { status, pageNo, pageSize })

export const reviewProposal = (familyId: string, proposalId: string, action: string, comment?: string) =>
  post<void>(`/v1/families/${familyId}/proposals/${proposalId}/review`, { action, comment })
