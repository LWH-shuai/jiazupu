import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useFamilyStore } from '@/stores/family'
import { isAdmin } from '@/utils/role'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/MainLayout.vue'),
      children: [
        { path: '', name: 'home', component: () => import('@/views/HomeView.vue') },
        {
          path: 'families',
          name: 'families',
          component: () => import('@/views/FamiliesView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'join',
          name: 'join',
          component: () => import('@/views/JoinView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'me',
          name: 'me',
          component: () => import('@/views/MeView.vue'),
          meta: { requiresAuth: true },
        },
        {
          // 个人信息已并入个人中心，旧地址兜底跳转
          path: 'person',
          redirect: '/me',
        },
        {
          path: 'family/:familyId',
          component: () => import('@/views/family/FamilyLayout.vue'),
          meta: { requiresAuth: true },
          children: [
            { path: '', name: 'family-home', component: () => import('@/views/family/FamilyHome.vue') },
            { path: 'tree', name: 'family-tree', component: () => import('@/views/family/FamilyTree.vue') },
            { path: 'timeline', name: 'family-timeline', component: () => import('@/views/family/TimelineView.vue') },
            { path: 'history', name: 'family-history', component: () => import('@/views/family/FamilyHistoryView.vue') },
            { path: 'museum', name: 'family-museum', component: () => import('@/views/family/MuseumView.vue') },
            { path: 'messages', name: 'family-messages', component: () => import('@/views/family/MessagesView.vue') },
            { path: 'contacts', name: 'family-contacts', component: () => import('@/views/family/ContactsView.vue') },
            { path: 'admin', name: 'family-admin', component: () => import('@/views/family/FamilyAdminView.vue') },
          ],
        },
      ],
    },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue') },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue') },
  ],
})

// 路由守卫：登录态校验 + 管理页角色拦截（家族内其他权限仍由页面内模块级控制）
router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if ((to.path === '/login' || to.path === '/register') && authStore.isLoggedIn) {
    return { path: '/' }
  }
  // 管理页路由级守卫：普通成员 URL 直达 /admin 时拦截回家族主页
  if (to.name === 'family-admin') {
    const familyStore = useFamilyStore()
    const familyId = to.params.familyId as string
    if (familyStore.familyId !== familyId || !familyStore.myRole) {
      try {
        await familyStore.load(familyId)
      } catch {
        // 非该家族成员等场景：角色加载失败直接回家族列表
        return { path: '/families' }
      }
    }
    if (!isAdmin(familyStore.myRole?.role)) {
      ElMessage.warning('暂无管理权限')
      return { path: `/family/${familyId}` }
    }
  }
})

export default router
