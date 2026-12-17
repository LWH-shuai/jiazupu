import { del, get, post, put } from './request'

export interface PersonVO {
  id: string
  householdId: string | null
  name: string
  alias: string | null
  gender: number
  fatherId: string | null
  motherId: string | null
  generation: number | null
  generationName: string | null
  birthDate: string | null
  deathDate: string | null
  sortYear: number | null
  isLiving: number
  originPlace: string | null
  biography: string | null
  /** 照片访问地址（签名 URL，展示用） */
  photoUrl: string | null
  /** 照片存储 key（编辑保存回传用） */
  photoKey: string | null
  avatarUrl: string | null
  boundUserId: string | null
  boundNickname: string | null
}

export interface MarriageVO {
  id: string
  husbandId: string
  wifeId: string
  marriageType: number
  marriageDateDesc: string | null
  divorceDateDesc: string | null
  note: string | null
}

export interface GenealogyVO {
  persons: PersonVO[]
  marriages: MarriageVO[]
}

export interface PersonSaveData {
  householdId?: string | null
  name: string
  alias?: string
  gender?: number
  fatherId?: string | null
  motherId?: string | null
  generation?: number | null
  generationName?: string
  birthDate?: string
  deathDate?: string
  sortYear?: number | null
  isLiving?: number
  originPlace?: string
  biography?: string
  photoUrl?: string
}

export const getGenealogyTree = (familyId: string, householdId?: string | null) =>
  get<GenealogyVO>(`/v1/families/${familyId}/genealogy`, { householdId: householdId ?? undefined })

export const addPerson = (familyId: string, data: PersonSaveData) =>
  post<PersonVO>(`/v1/families/${familyId}/persons`, data)

export const updatePerson = (familyId: string, personId: string, data: PersonSaveData) =>
  put<PersonVO>(`/v1/families/${familyId}/persons/${personId}`, data)

export const deletePerson = (familyId: string, personId: string) =>
  del<void>(`/v1/families/${familyId}/persons/${personId}`)

export const addMarriage = (
  familyId: string,
  data: {
    husbandId: string
    wifeId: string
    marriageType?: number
    marriageDateDesc?: string
    divorceDateDesc?: string
    note?: string
  }
) => post<MarriageVO>(`/v1/families/${familyId}/marriages`, data)

export const deleteMarriage = (familyId: string, marriageId: string) =>
  del<void>(`/v1/families/${familyId}/marriages/${marriageId}`)

/** 离婚：从族谱移除夫妻一方 */
export const divorceMarriage = (familyId: string, marriageId: string, data: { removePersonId: string }) =>
  post<void>(`/v1/families/${familyId}/marriages/${marriageId}/divorce`, data)

/** 人物合并：把 sourcePersonId（重复档案）并入 targetPersonId，被并者进回收站 */
export const mergePerson = (familyId: string, sourcePersonId: string, targetPersonId: string) =>
  post<void>(`/v1/families/${familyId}/persons/${sourcePersonId}/merge`, { targetPersonId })

/** 回收站：已删除人物列表 */
export const getRecycleBin = (familyId: string) =>
  get<PersonVO[]>(`/v1/families/${familyId}/persons/recycle-bin`)

/** 回收站恢复人物 */
export const restorePerson = (familyId: string, personId: string) =>
  put<void>(`/v1/families/${familyId}/persons/${personId}/restore`)
