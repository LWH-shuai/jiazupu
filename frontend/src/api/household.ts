import { del, get, post, put } from './request'
import type { HouseholdVO } from './family'

export const getHouseholds = (familyId: string) => get<HouseholdVO[]>(`/v1/families/${familyId}/households`)

export const createHousehold = (familyId: string, data: object) =>
  post<HouseholdVO>(`/v1/families/${familyId}/households`, data)

export const updateHousehold = (householdId: string, data: object) =>
  put<void>(`/v1/households/${householdId}`, data)

export const deleteHousehold = (householdId: string) => del<void>(`/v1/households/${householdId}`)

export const appointAdmin = (familyId: string, userId: string, householdId: string | null) =>
  post<void>(`/v1/families/${familyId}/admins`, { userId, householdId })
