import { defineStore } from 'pinia'
import { getFamilyDetail, getMyRole, type FamilyVO, type MyRoleVO } from '@/api/family'

/**
 * 当前家族上下文：进入家族页时加载详情与我的角色，供模块级权限控制
 */
export const useFamilyStore = defineStore('family', {
  state: () => ({
    familyId: null as string | null,
    detail: null as FamilyVO | null,
    myRole: null as MyRoleVO | null,
  }),

  getters: {
    role: (state) => state.myRole?.role ?? null,
    isFamilyAdmin: (state) => state.myRole?.role === 'family_admin',
    isHouseholdAdmin: (state) => state.myRole?.role === 'household_admin',
    canEditGenealogy: (state) =>
      state.myRole?.role === 'family_admin' || state.myRole?.role === 'household_admin',
  },

  actions: {
    async load(familyId: string) {
      this.familyId = familyId
      const [detailRes, roleRes] = await Promise.all([getFamilyDetail(familyId), getMyRole(familyId)])
      this.detail = detailRes.data
      this.myRole = roleRes.data
    },

    reset() {
      this.familyId = null
      this.detail = null
      this.myRole = null
    },
  },
})
