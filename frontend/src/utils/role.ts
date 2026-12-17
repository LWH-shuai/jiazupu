/**
 * 家族内角色工具（模块级权限用）
 * 角色等级：member(1) < household_admin(2) < family_admin(3)
 */
const ROLE_LEVEL: Record<string, number> = {
  member: 1,
  household_admin: 2,
  family_admin: 3,
}

export function hasRole(role: string | null | undefined, required: string): boolean {
  if (!role) return false
  return (ROLE_LEVEL[role] || 0) >= (ROLE_LEVEL[required] || 99)
}

export function isAdmin(role: string | null | undefined): boolean {
  return hasRole(role, 'household_admin')
}

/** 角色中文名 */
export function roleLabel(role: string | null | undefined): string {
  switch (role) {
    case 'family_admin':
      return '家族管理员'
    case 'household_admin':
      return '家庭管理员'
    case 'member':
      return '家族成员'
    default:
      return '-'
  }
}

/** 婚姻类型中文名 */
export function marriageTypeLabel(type: number): string {
  switch (type) {
    case 1:
      return '正室'
    case 2:
      return '续弦'
    case 3:
      return '侧室'
    case 4:
      return '入赘'
    default:
      return '其他'
  }
}
