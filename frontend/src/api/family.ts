import request, { del, get, post, put, type Result } from './request'

export interface FamilyVO {
  id: string
  name: string
  surname: string | null
  originPlace: string | null
  intro: string | null
  generationChars: string | null
  generationBase: number | null
  coverUrl: string | null
  memberCount: number
  personCount: number
  householdCount: number
  createdAt: string
  myRole: string
  inviteCode: string | null
}

export interface FamilySimpleVO {
  id: string
  name: string
  surname: string | null
  coverUrl: string | null
  memberCount: number
  personCount: number
  householdCount: number
  myRole: string
  householdName: string | null
  intro: string | null
}

export interface HouseholdVO {
  id: string
  familyId: string
  name: string
  ancestorId: string | null
  ancestorName: string | null
  intro: string | null
  sortOrder: number
  memberCount: number
}

export interface FamilyInviteVO {
  familyId: string
  familyName: string
  surname: string | null
  intro: string | null
  households: HouseholdVO[]
}

export interface MyRoleVO {
  role: string
  householdId: string | null
  householdName: string | null
}

export interface FamilyMemberVO {
  userId: string
  nickname: string | null
  avatarUrl: string | null
  phone: string | null
  role: string
  householdId: string | null
  householdName: string | null
  personId: string | null
  personName: string | null
  generation: number | null
  joinType: number
  joinedAt: string
}

export interface JoinRequestVO {
  id: string
  userId: string
  nickname: string | null
  avatarUrl: string | null
  phone: string | null
  householdId: string | null
  householdName: string | null
  personId: string | null
  personName: string | null
  generation: number | null
  realName: string | null
  reason: string | null
  status: string
  reviewComment: string | null
  createdAt: string
}

export interface PageResult<T> {
  list: T[]
  total: number
  pageNo: number
  pageSize: number
}

export const createFamily = (data: {
  name: string
  surname?: string
  originPlace?: string
  intro?: string
  coverUrl?: string
}) => post<FamilyVO>('/v1/families', data)

export const getMyFamilies = () => get<FamilySimpleVO[]>('/v1/families/mine')

export const getFamilyByInviteCode = (inviteCode: string) =>
  get<FamilyInviteVO>(`/v1/families/invite/${encodeURIComponent(inviteCode)}`)

export const getFamilyDetail = (familyId: string) => get<FamilyVO>(`/v1/families/${familyId}`)

export const updateFamily = (familyId: string, data: object) => put<void>(`/v1/families/${familyId}`, data)

/** 更新辈分字配置（家族管理员），后端归一化为逗号分隔；空串表示清空；base 为列表第 1 条对应的基准世代 */
export const updateGenerationChars = (familyId: string, generationChars: string, generationBase?: number | null) =>
  put<void>(`/v1/families/${familyId}/generation-chars`, { generationChars, generationBase: generationBase ?? null })

/** 上传/更换家族封面（家族管理员），返回封面访问地址 */
export async function uploadFamilyCover(familyId: string, file: File): Promise<string> {
  const formData = new FormData()
  formData.append('file', file)
  const res = await request.post(`/v1/families/${familyId}/cover`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return res.data as string
}

export const resetInviteCode = (familyId: string) => post<string>(`/v1/families/${familyId}/invite-code/reset`)

export const getMyRole = (familyId: string) => get<MyRoleVO>(`/v1/families/${familyId}/my-role`)

export const getFamilyMembers = (familyId: string, pageNo = 1, pageSize = 20) =>
  get<PageResult<FamilyMemberVO>>(`/v1/families/${familyId}/members`, { pageNo, pageSize })

export const applyJoin = (
  familyId: string,
  data: {
    inviteCode: string
    householdId?: string | null
    personId?: string | null
    generation?: number | null
    realName?: string
    reason?: string
  }
) => post<void>(`/v1/families/${familyId}/join`, data)

export const getJoinRequests = (familyId: string, status?: string, pageNo = 1, pageSize = 20) =>
  get<PageResult<JoinRequestVO>>(`/v1/families/${familyId}/join-requests`, { status, pageNo, pageSize })

export const reviewJoinRequest = (familyId: string, requestId: string, action: string, comment?: string) =>
  post<void>(`/v1/families/${familyId}/join-requests/${requestId}/review`, { action, comment })

/** 各模块待审核数量统计（家族管理入口角标用） */
export interface PendingCountVO {
  joinRequests: number
  timelineEvents: number
  museumItems: number
  proposals: number
}

export const getPendingCount = (familyId: string) =>
  get<PendingCountVO>(`/v1/families/${familyId}/admin/pending-count`)

export const bindPerson = (familyId: string, personId: string, generation?: number | null) =>
  put<void>(`/v1/families/${familyId}/my-binding`, { personId, generation })

export interface MyBindingVO {
  personId: string
  personName: string
  generation: number | null
  gender: number | null
}

/** 我绑定的谱系人物（未绑定时 data 为 null） */
export const getMyBinding = (familyId: string) => get<MyBindingVO | null>(`/v1/families/${familyId}/my-binding`)

/** 解除谱系人物绑定 */
export const unbindMyBinding = (familyId: string) => del<void>(`/v1/families/${familyId}/my-binding`)

export const removeMember = (familyId: string, userId: string) => del<void>(`/v1/families/${familyId}/members/${userId}`)

/** 转让家族管理员（现任管理员操作，转让后自己降为普通成员） */
export const transferAdmin = (familyId: string, targetUserId: string) =>
  post<void>(`/v1/families/${familyId}/transfer-admin`, { targetUserId })

/** 解散家族（家族管理员），删除全部家族数据与 COS 文件 */
export const dissolveFamily = (familyId: string) => del<void>(`/v1/families/${familyId}`)

export { type Result }
