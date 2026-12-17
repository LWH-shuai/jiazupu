import type { Directive } from 'vue'
import { useFamilyStore } from '@/stores/family'
import { hasRole } from '@/utils/role'

/**
 * 模块级权限指令：
 * <el-button v-permission="'family_admin'">仅家族管理员可见</el-button>
 * 注意：前端仅为体验优化，后端切面是最终安全兜底
 */
export const permission: Directive = {
  mounted(el, binding) {
    const required = binding.value as string
    const familyStore = useFamilyStore()
    if (!hasRole(familyStore.myRole?.role, required)) {
      el.parentNode?.removeChild(el)
    }
  },
}
