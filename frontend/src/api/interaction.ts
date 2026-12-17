import { del, get, post } from './request'

export type InteractionTargetType = 'timeline_event' | 'museum_item'

export interface CommentVO {
  id: string
  targetType: string
  targetId: string
  userId: string
  /** 回复目标评论ID（根评论为 null） */
  parentId: string | null
  /** 根评论ID（根评论为 null） */
  rootId: string | null
  nickname: string | null
  avatarUrl: string | null
  content: string
  createdAt: string
  /** 楼中楼回复总数（仅根评论） */
  replyCount?: number | null
  /** 楼中楼回复预览前 2 条（仅根评论） */
  replies?: CommentVO[] | null
}

export interface LikeState {
  liked: boolean
  count: number
}

export interface LikeBatchItem {
  targetId: string
  liked: boolean
  count: number
}

/** 评论列表（根评论 + 楼中楼回复预览） */
export const listComments = (familyId: string, targetType: InteractionTargetType, targetId: string) =>
  get<CommentVO[]>(`/v1/families/${familyId}/comments`, { targetType, targetId })

/** 楼中楼回复列表（某根评论下的全部回复） */
export const listReplies = (familyId: string, rootCommentId: string) =>
  get<CommentVO[]>(`/v1/families/${familyId}/comments/${rootCommentId}/replies`)

/** 发布评论（parentId 可空 = 发根评论） */
export const addComment = (
  familyId: string,
  data: { targetType: InteractionTargetType; targetId: string; content: string; parentId?: string }
) => post<CommentVO>(`/v1/families/${familyId}/comments`, data)

/** 删除评论（本人或家族管理员；删根评论连同整层回复） */
export const deleteComment = (familyId: string, commentId: string) =>
  del<void>(`/v1/families/${familyId}/comments/${commentId}`)

/** 点赞/取消点赞（切换），返回最新状态 */
export const toggleLike = (familyId: string, targetType: InteractionTargetType, targetId: string) =>
  post<LikeState>(`/v1/families/${familyId}/likes/toggle`, { targetType, targetId })

/** 批量点赞状态（列表页徽标，targetIds 逗号分隔） */
export const batchLikeState = (familyId: string, targetType: InteractionTargetType, targetIds: string[]) =>
  get<LikeBatchItem[]>(`/v1/families/${familyId}/likes/batch`, {
    targetType,
    targetIds: targetIds.join(',')
  })
