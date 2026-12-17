<template>
  <div v-if="familyStore.detail" class="family-layout">
    <!-- 家族头部 -->
    <header class="family-header">
      <div class="page-container header-inner">
        <div class="header-left">
          <el-button text @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>&nbsp;返回
          </el-button>
          <span class="family-name">{{ familyStore.detail.name }}</span>
          <el-tag v-if="familyStore.myRole" size="small" type="warning" class="role-tag">
            {{ roleLabel(familyStore.myRole.role) }}
          </el-tag>
        </div>
        <nav class="family-nav">
          <router-link :to="`/family/${familyId}`" exact-active-class="active" class="nav-item">主页</router-link>
          <router-link :to="`/family/${familyId}/tree`" active-class="active" class="nav-item">族谱</router-link>
          <router-link
            v-if="isAdmin(familyStore.myRole?.role)"
            :to="`/family/${familyId}/admin`"
            active-class="active"
            class="nav-item"
          >
            管理
          </router-link>
        </nav>
      </div>
    </header>

    <main class="family-main page-container" :class="{ 'no-container': isTreePage }">
      <router-view />
    </main>

    <!-- AI 助手悬浮球（所有成员可用） -->
    <AiFloatingBall />

    <!-- 移动端底部 TabBar -->
    <nav class="tabbar">
      <router-link :to="`/family/${familyId}`" exact-active-class="tab-active" class="tab-item">
        <el-icon><HomeFilled /></el-icon><span>主页</span>
      </router-link>
      <router-link :to="`/family/${familyId}/tree`" active-class="tab-active" class="tab-item">
        <el-icon><Share /></el-icon><span>族谱</span>
      </router-link>
      <router-link
        v-if="isAdmin(familyStore.myRole?.role)"
        :to="`/family/${familyId}/admin`"
        active-class="tab-active"
        class="tab-item"
      >
        <el-icon><Setting /></el-icon><span>管理</span>
      </router-link>
    </nav>
  </div>
  <div v-else class="loading-wrap">
    <el-skeleton :rows="5" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, HomeFilled, Setting, Share } from '@element-plus/icons-vue'
import AiFloatingBall from '@/components/AiFloatingBall.vue'
import { useFamilyStore } from '@/stores/family'
import { isAdmin, roleLabel } from '@/utils/role'

const route = useRoute()
const router = useRouter()
const familyStore = useFamilyStore()

const familyId = computed(() => route.params.familyId as string)

/** 族谱树页全宽展示（突破 1200px 容器） */
const isTreePage = computed(() => route.name === 'family-tree')

/** 返回上一页；无历史记录（直接输入网址/刷新进入）时回家族列表 */
function handleBack() {
  if (window.history.state?.back) {
    router.back()
  } else {
    router.push('/families')
  }
}

onMounted(() => {
  familyStore.load(familyId.value)
})

// 路由内切换家族（同一布局复用）
watch(familyId, (id) => {
  familyStore.load(id)
})
</script>

<style scoped>
.family-layout {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  padding-bottom: 60px;
}

.family-header {
  background: var(--ink-nav);
  border-bottom: 1px solid rgba(212, 169, 94, 0.22);
  position: sticky;
  top: 60px;
  z-index: 90;
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-left :deep(.el-button.is-text) {
  color: #d8c49a;
}

.header-left :deep(.el-button.is-text:hover) {
  color: #f0dfb8;
}

.family-name {
  font-family: var(--font-kai);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
  color: #f0dfb8;
}

.family-nav {
  display: flex;
  gap: 4px;
}

.nav-item {
  padding: 6px 16px;
  border-radius: 999px;
  color: #d8c49a;
  font-size: 15px;
  transition: color 0.2s ease;
}

.nav-item:hover {
  color: #f0dfb8;
}

.nav-item.active {
  color: #3a2a18;
  background: var(--gold-grad);
  font-weight: 600;
}

.family-main {
  flex: 1;
  padding-top: 16px;
}

/* 树页：全宽 + 无顶部内边距（左右留 20px 间隔）。
   必须覆盖 page-container 的 margin: 0 auto —— 父级是 flex column，
   auto margin 会吸收交叉轴剩余空间，使容器收缩到工具栏宽度（管理员有
   「添加族人」按钮时较宽，普通成员登录后画布被压缩得非常小） */
.family-main.no-container {
  max-width: none;
  margin: 0;
  padding: 16px 20px 0;
}

.loading-wrap {
  max-width: 1200px;
  margin: 40px auto;
  padding: 0 16px;
}

/* 移动端底部 TabBar */
.tabbar {
  display: none;
}

@media (max-width: 768px) {
  .family-header {
    top: 54px;
  }

  .family-nav {
    display: none;
  }

  .family-layout {
    padding-bottom: 56px;
  }

  .tabbar {
    display: flex;
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    background: var(--ink-nav);
    border-top: 1px solid rgba(212, 169, 94, 0.22);
    z-index: 100;
  }

  .tab-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
    padding: 8px 0;
    font-size: 12px;
    color: #a2907a;
  }

  .tab-item.tab-active {
    color: #ecd39e;
  }
}
</style>
