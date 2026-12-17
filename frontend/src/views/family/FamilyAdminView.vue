<template>
  <div class="admin-page">
    <!-- 模块级权限：按当前家族角色渲染（普通成员无管理模块入口，直接访问显示提示） -->
    <template v-if="familyStore.isFamilyAdmin || familyStore.isHouseholdAdmin">
      <!-- 移动端：下拉选择模块（避免横向滑动 tabs） -->
      <el-select v-model="activeTab" class="tab-select" placeholder="选择管理模块">
        <el-option v-for="t in visibleTabs" :key="t.name" :label="tabLabel(t)" :value="t.name" />
      </el-select>

      <!-- 桌面端：tabs 头（内容统一由下方 module-body 渲染） -->
      <el-tabs v-model="activeTab" class="tab-bar">
        <el-tab-pane v-for="t in visibleTabs" :key="t.name" :label="tabLabel(t)" :name="t.name" />
      </el-tabs>

      <!-- 当前模块内容：异步组件按需加载，进入对应模块才拉取代码与数据 -->
      <div class="module-body">
        <!-- key 拼上 familyId：切换家族时强制重建模块组件，避免残留上一家族的数据 -->
        <component :is="activeComp" :key="`${familyId}-${activeTab}`" :family-id="familyId" />
      </div>
    </template>
    <el-empty v-else description="你没有该家族的管理权限" />
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useFamilyStore } from '@/stores/family'
import { getPendingCount } from '@/api/family'

/** 管理模块配置 */
interface AdminTab {
  name: string
  label: string
  /** 仅家族管理员可见（分户管理员只能看成员管理） */
  adminOnly: boolean
  comp: Component
}

const tabsConfig: AdminTab[] = [
  {
    name: 'review',
    label: '入族审核',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/JoinRequestManage.vue')),
  },
  {
    name: 'timeline-review',
    label: '时间轴审核',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/TimelineReview.vue')),
  },
  {
    name: 'museum-review',
    label: '博物馆审核',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/MuseumReview.vue')),
  },
  {
    name: 'proposals',
    label: '修改提案',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/ProposalReview.vue')),
  },
  {
    name: 'households',
    label: '分户管理',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/HouseholdManage.vue')),
  },
  {
    name: 'notices',
    label: '公告管理',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/NoticeManage.vue')),
  },
  {
    name: 'members',
    label: '成员管理',
    adminOnly: false,
    comp: defineAsyncComponent(() => import('./admin/MemberManage.vue')),
  },
  {
    name: 'generation',
    label: '字辈设置',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/GenerationChars.vue')),
  },
  {
    name: 'settings',
    label: '家族设置',
    adminOnly: true,
    comp: defineAsyncComponent(() => import('./admin/FamilySettings.vue')),
  },
]

const route = useRoute()
const router = useRouter()
const familyStore = useFamilyStore()

const familyId = computed(() => route.params.familyId as string)

/** 按角色过滤可见模块 */
const visibleTabs = computed(() => tabsConfig.filter((t) => !t.adminOnly || familyStore.isFamilyAdmin))

/** 各模块待审核数量：与家族首页管理入口角标同源（getPendingCount） */
const pendingCount = ref({ joinRequests: 0, timelineEvents: 0, museumItems: 0, proposals: 0 })
async function loadPendingCount() {
  if (!familyStore.canEditGenealogy) return
  try {
    const res = await getPendingCount(familyId.value)
    pendingCount.value = res.data
  } catch {
    /* 数量加载失败不阻断页面，角标隐藏即可 */
  }
}
onMounted(loadPendingCount)

/** 审核类页签名映射到待审数量字段 */
const pendingByTab: Record<string, keyof typeof pendingCount.value> = {
  review: 'joinRequests',
  'timeline-review': 'timelineEvents',
  'museum-review': 'museumItems',
  proposals: 'proposals',
}
/** 页签显示文案：有待审内容时在名称后追加数量 */
function tabLabel(t: AdminTab) {
  const key = pendingByTab[t.name]
  const n = key ? pendingCount.value[key] : 0
  return n > 0 ? `${t.label} (${n})` : t.label
}

const activeNames = computed(() => visibleTabs.value.map((t) => t.name))

/** tab 状态与 URL 同步（?tab=xxx），刷新/分享直达对应模块 */
const activeTab = computed<string>({
  get() {
    const q = route.query.tab
    const name = Array.isArray(q) ? q[0] : q
    return name && activeNames.value.includes(name) ? name : (activeNames.value[0] ?? 'review')
  },
  set(val) {
    router.replace({ query: { ...route.query, tab: val } })
  },
})

const activeComp = computed(() => visibleTabs.value.find((t) => t.name === activeTab.value)?.comp)
</script>

<style scoped>
.admin-page {
  padding-bottom: 24px;
}

/* 移动端下拉（桌面隐藏） */
.tab-select {
  display: none;
}

.admin-page :deep(.el-tabs__item) {
  font-family: var(--font-kai);
  letter-spacing: 1px;
  color: var(--text-body);
}

.admin-page :deep(.el-tabs__item.is-active) {
  color: var(--gold-500);
}

.admin-page :deep(.el-tabs__active-bar) {
  background: var(--gold-grad);
}

/* tabs 仅作头部导航，内容区不使用 */
.admin-page :deep(.el-tabs__content) {
  display: none;
}

/* 移动端：tabs 头替换为下拉框 */
@media (max-width: 768px) {
  .tab-select {
    display: block;
    width: 100%;
    margin-bottom: 8px;
  }

  .admin-page :deep(.el-tabs__header) {
    display: none;
  }
}
</style>
